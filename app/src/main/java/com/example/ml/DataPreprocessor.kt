package com.example.ml

import com.example.util.Formatters
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Full preprocessing pipeline analogous to scikit-learn's ColumnTransformer + SimpleImputer
 * + StandardScaler + train_test_split(stratify=y).
 */
class DataPreprocessor {

    companion object {
        val FEATURE_NAMES = listOf(
            "Annual Income",
            "Requested Loan Amount",
            "Loan Term (Months)",
            "Credit History Score",
            "Existing Monthly Debt",
            "Debt-to-Income Ratio",
            "Loan-to-Income Ratio",
            "Self-Employed",
            "Contract / Freelance",
            "Unemployed / Student",
            "Property: Mortgaged",
            "Property: Renting"
        )
    }

    private var medianIncome = 65_000.0
    private var medianLoan = 22_000.0
    private var medianTerm = 48.0
    private var medianCredit = 675.0
    private var medianDebt = 1_000.0
    private var modeEmployment = EmploymentType.SALARIED
    private var modeProperty = PropertyOwnership.RENT

    var means = DoubleArray(FEATURE_NAMES.size) { 0.0 }
        private set
    var stds = DoubleArray(FEATURE_NAMES.size) { 1.0 }
        private set

    data class SplitData(
        val trainRaw: Array<DoubleArray>,
        val trainScaled: Array<DoubleArray>,
        val trainLabels: IntArray,
        val testRaw: Array<DoubleArray>,
        val testScaled: Array<DoubleArray>,
        val testLabels: IntArray,
        val missingStats: List<MissingValueStat>
    )

    fun fitTransformSplit(
        records: List<RawLoanRecord>,
        testSplitRatio: Double,
        seed: Long
    ): SplitData {
        // Compute missingness statistics on the full dataset for transparent reporting
        val missingStats = computeImputersAndStats(records)

        val rawMatrix = Array(records.size) { idx -> encodeRecord(records[idx]) }
        val labels = IntArray(records.size) { idx -> records[idx].targetDefaultRisk }

        // Stratified split so class prevalence matches across train and test sets
        val random = Random(seed)
        val posIndices = records.indices.filter { labels[it] == 1 }.shuffled(random)
        val negIndices = records.indices.filter { labels[it] == 0 }.shuffled(random)

        val clampedRatio = testSplitRatio.coerceIn(0.10, 0.40)
        val testPosCount = (posIndices.size * clampedRatio).toInt().coerceAtLeast(1)
        val testNegCount = (negIndices.size * clampedRatio).toInt().coerceAtLeast(1)

        val testIdx = (posIndices.take(testPosCount) + negIndices.take(testNegCount)).shuffled(random)
        val trainIdx = (posIndices.drop(testPosCount) + negIndices.drop(testNegCount)).shuffled(random)

        val trainRaw = Array(trainIdx.size) { rawMatrix[trainIdx[it]] }
        val trainLabels = IntArray(trainIdx.size) { labels[trainIdx[it]] }
        val testRaw = Array(testIdx.size) { rawMatrix[testIdx[it]] }
        val testLabels = IntArray(testIdx.size) { labels[testIdx[it]] }

        // Fit scaler ONLY on training split to prevent data leakage
        fitScaler(trainRaw)

        val trainScaled = Array(trainRaw.size) { standardize(trainRaw[it]) }
        val testScaled = Array(testRaw.size) { standardize(testRaw[it]) }

        return SplitData(
            trainRaw = trainRaw,
            trainScaled = trainScaled,
            trainLabels = trainLabels,
            testRaw = testRaw,
            testScaled = testScaled,
            testLabels = testLabels,
            missingStats = missingStats
        )
    }

    fun transformApplicantRaw(input: ApplicantInput): DoubleArray {
        val dti = input.debtToIncomeRatio
        val lti = input.loanToIncomeRatio
        return doubleArrayOf(
            input.annualIncome,
            input.requestedLoanAmount,
            input.loanTermMonths.toDouble(),
            input.creditHistoryScore,
            input.existingMonthlyDebt,
            dti,
            lti,
            if (input.employmentType == EmploymentType.SELF_EMPLOYED) 1.0 else 0.0,
            if (input.employmentType == EmploymentType.CONTRACT) 1.0 else 0.0,
            if (input.employmentType == EmploymentType.UNEMPLOYED) 1.0 else 0.0,
            if (input.propertyOwnership == PropertyOwnership.MORTGAGE) 1.0 else 0.0,
            if (input.propertyOwnership == PropertyOwnership.RENT) 1.0 else 0.0
        )
    }

    fun standardize(raw: DoubleArray): DoubleArray {
        val scaled = DoubleArray(raw.size)
        for (j in raw.indices) {
            scaled[j] = (raw[j] - means[j]) / stds[j]
        }
        return scaled
    }

    fun imputeRecord(record: RawLoanRecord): RawLoanRecord {
        return record.copy(
            annualIncome = record.annualIncome ?: medianIncome,
            requestedLoanAmount = record.requestedLoanAmount ?: medianLoan,
            loanTermMonths = record.loanTermMonths ?: medianTerm.toInt(),
            creditHistoryScore = record.creditHistoryScore ?: medianCredit,
            existingMonthlyDebt = record.existingMonthlyDebt ?: medianDebt,
            employmentType = record.employmentType ?: modeEmployment,
            propertyOwnership = record.propertyOwnership ?: modeProperty
        )
    }

    private fun encodeRecord(record: RawLoanRecord): DoubleArray {
        val income = record.annualIncome ?: medianIncome
        val loan = record.requestedLoanAmount ?: medianLoan
        val term = (record.loanTermMonths ?: medianTerm.toInt()).coerceAtLeast(1)
        val credit = record.creditHistoryScore ?: medianCredit
        val debt = record.existingMonthlyDebt ?: medianDebt
        val emp = record.employmentType ?: modeEmployment
        val prop = record.propertyOwnership ?: modeProperty

        val monthlyRate = 0.075 / 12.0
        val factor = (1.0 + monthlyRate).pow(term.toDouble())
        val estPayment = loan * (monthlyRate * factor) / (factor - 1.0)
        val monthlyIncome = (income / 12.0).coerceAtLeast(1.0)
        val dti = ((debt + estPayment) / monthlyIncome).coerceIn(0.0, 5.0)
        val lti = (loan / income.coerceAtLeast(1.0)).coerceIn(0.0, 20.0)

        return doubleArrayOf(
            income,
            loan,
            term.toDouble(),
            credit,
            debt,
            dti,
            lti,
            if (emp == EmploymentType.SELF_EMPLOYED) 1.0 else 0.0,
            if (emp == EmploymentType.CONTRACT) 1.0 else 0.0,
            if (emp == EmploymentType.UNEMPLOYED) 1.0 else 0.0,
            if (prop == PropertyOwnership.MORTGAGE) 1.0 else 0.0,
            if (prop == PropertyOwnership.RENT) 1.0 else 0.0
        )
    }

    private fun computeImputersAndStats(records: List<RawLoanRecord>): List<MissingValueStat> {
        val incomes = records.mapNotNull { it.annualIncome }
        val loans = records.mapNotNull { it.requestedLoanAmount }
        val terms = records.mapNotNull { it.loanTermMonths?.toDouble() }
        val credits = records.mapNotNull { it.creditHistoryScore }
        val debts = records.mapNotNull { it.existingMonthlyDebt }
        val emps = records.mapNotNull { it.employmentType }
        val props = records.mapNotNull { it.propertyOwnership }

        medianIncome = median(incomes, 65_000.0)
        medianLoan = median(loans, 22_000.0)
        medianTerm = median(terms, 48.0)
        medianCredit = median(credits, 675.0)
        medianDebt = median(debts, 1_000.0)
        modeEmployment = emps.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: EmploymentType.SALARIED
        modeProperty = props.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: PropertyOwnership.RENT

        return listOf(
            MissingValueStat("Annual Income", records.size - incomes.size, "Median", Formatters.currency(medianIncome)),
            MissingValueStat("Loan Amount", records.size - loans.size, "Median", Formatters.currency(medianLoan)),
            MissingValueStat("Loan Term", records.size - terms.size, "Median", "${medianTerm.toInt()} mo"),
            MissingValueStat("Credit Score", records.size - credits.size, "Median", "${medianCredit.toInt()}"),
            MissingValueStat("Monthly Debt", records.size - debts.size, "Median", Formatters.currency(medianDebt)),
            MissingValueStat("Employment", records.size - emps.size, "Mode", modeEmployment.displayName),
            MissingValueStat("Property", records.size - props.size, "Mode", modeProperty.displayName)
        )
    }

    private fun fitScaler(trainRaw: Array<DoubleArray>) {
        val cols = FEATURE_NAMES.size
        val n = trainRaw.size.coerceAtLeast(1)
        val m = DoubleArray(cols)
        val s = DoubleArray(cols)

        for (j in 0 until cols) {
            var sum = 0.0
            for (row in trainRaw) sum += row[j]
            m[j] = sum / n
        }

        for (j in 0 until cols) {
            var varSum = 0.0
            for (row in trainRaw) {
                val d = row[j] - m[j]
                varSum += d * d
            }
            val std = sqrt(varSum / n)
            s[j] = if (std < 1e-8) 1.0 else std
        }

        means = m
        stds = s
    }

    private fun median(values: List<Double>, fallback: Double): Double {
        if (values.isEmpty()) return fallback
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) / 2.0 else sorted[mid]
    }
}
