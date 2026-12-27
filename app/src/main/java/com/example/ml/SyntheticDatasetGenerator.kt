package com.example.ml

import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Generates a clearly labelled synthetic demonstration dataset for educational ML analysis.
 * Uses realistic financial relationships (debt-to-income, loan-to-income, credit score,
 * employment stability, property ownership) with intentional missing cells (~2.5%) so the
 * preprocessing pipeline performs genuine statistical imputation.
 */
object SyntheticDatasetGenerator {

    fun generate(sampleCount: Int = 600, seed: Long = 42L): List<RawLoanRecord> {
        val random = Random(seed)
        val records = ArrayList<RawLoanRecord>(sampleCount)

        for (i in 1..sampleCount) {
            // Log-normal-like annual income spanning ~$24k to ~$210k
            val incomeBase = 32_000.0 * exp(nextGaussian(random) * 0.45 + 0.65)
            val annualIncome = incomeBase.coerceIn(22_000.0, 240_000.0)
                .let { (it / 500.0).roundToInt() * 500.0 }

            val employmentRoll = random.nextDouble()
            val employmentType = when {
                employmentRoll < 0.56 -> EmploymentType.SALARIED
                employmentRoll < 0.77 -> EmploymentType.SELF_EMPLOYED
                employmentRoll < 0.90 -> EmploymentType.CONTRACT
                else -> EmploymentType.UNEMPLOYED
            }

            val propertyRoll = random.nextDouble()
            val propertyOwnership = when {
                annualIncome > 95_000.0 && propertyRoll < 0.42 -> PropertyOwnership.MORTGAGE
                annualIncome > 110_000.0 && propertyRoll < 0.66 -> PropertyOwnership.OWNED
                propertyRoll < 0.24 -> PropertyOwnership.OWNED
                propertyRoll < 0.56 -> PropertyOwnership.MORTGAGE
                else -> PropertyOwnership.RENT
            }

            val termChoices = intArrayOf(12, 24, 36, 48, 60, 72, 84, 120)
            val loanTermMonths = termChoices[random.nextInt(termChoices.size)]

            val creditBase = 675.0 + nextGaussian(random) * 82.0 +
                if (employmentType == EmploymentType.SALARIED) 18.0 else 0.0 +
                    if (propertyOwnership == PropertyOwnership.OWNED) 22.0 else 0.0
            val creditScore = creditBase.coerceIn(340.0, 840.0).roundToInt().toDouble()

            val loanFactor = (0.10 + random.nextDouble() * 0.65).let {
                if (propertyOwnership == PropertyOwnership.MORTGAGE) it * 1.1 else it
            }
            val requestedLoan = (annualIncome * loanFactor)
                .coerceIn(3_000.0, 120_000.0)
                .let { (it / 250.0).roundToInt() * 250.0 }

            val monthlyIncome = annualIncome / 12.0
            val existingDebtRatio = (0.04 + random.nextDouble() * 0.36).let {
                if (propertyOwnership == PropertyOwnership.MORTGAGE) it + 0.06 else it
            }
            val existingMonthlyDebt = (monthlyIncome * existingDebtRatio)
                .coerceIn(0.0, 5_500.0)
                .let { (it / 25.0).roundToInt() * 25.0 }

            // Compute latent synthetic risk probability via known logistic data-generating process
            val monthlyRate = 0.075 / 12.0
            val factor = (1.0 + monthlyRate).pow(loanTermMonths.toDouble())
            val estPayment = requestedLoan * (monthlyRate * factor) / (factor - 1.0)
            val dti = ((existingMonthlyDebt + estPayment) / monthlyIncome).coerceIn(0.0, 2.5)
            val lti = (requestedLoan / annualIncome).coerceIn(0.0, 3.0)

            val employmentPenalty = when (employmentType) {
                EmploymentType.SALARIED -> -0.35
                EmploymentType.SELF_EMPLOYED -> 0.25
                EmploymentType.CONTRACT -> 0.55
                EmploymentType.UNEMPLOYED -> 1.45
            }

            val propertyPenalty = when (propertyOwnership) {
                PropertyOwnership.OWNED -> -0.45
                PropertyOwnership.MORTGAGE -> 0.05
                PropertyOwnership.RENT -> 0.35
            }

            val termPenalty = if (loanTermMonths >= 60) 0.35 else -0.10

            // Balanced latent log-odds centered around ~38–42% elevated-risk prevalence
            val logit = -0.35 +
                (670.0 - creditScore) / 58.0 +
                (dti - 0.36) * 4.2 +
                (lti - 0.35) * 1.9 +
                employmentPenalty +
                propertyPenalty +
                termPenalty +
                nextGaussian(random) * 0.55

            val prob = 1.0 / (1.0 + exp(-logit))
            val label = if (random.nextDouble() < prob) 1 else 0

            // Inject realistic sparse missingness (~2% to 4% per optional column) for preprocessing demo
            val missIncome = if (random.nextDouble() < 0.020) null else annualIncome
            val missLoan = if (random.nextDouble() < 0.015) null else requestedLoan
            val missTerm = if (random.nextDouble() < 0.018) null else loanTermMonths
            val missCredit = if (random.nextDouble() < 0.035) null else creditScore
            val missDebt = if (random.nextDouble() < 0.030) null else existingMonthlyDebt
            val missEmp = if (random.nextDouble() < 0.020) null else employmentType
            val missProp = if (random.nextDouble() < 0.018) null else propertyOwnership

            records.add(
                RawLoanRecord(
                    id = i,
                    annualIncome = missIncome,
                    requestedLoanAmount = missLoan,
                    loanTermMonths = missTerm,
                    creditHistoryScore = missCredit,
                    existingMonthlyDebt = missDebt,
                    employmentType = missEmp,
                    propertyOwnership = missProp,
                    targetDefaultRisk = label
                )
            )
        }

        return records
    }

    private fun nextGaussian(random: Random): Double {
        var u1 = random.nextDouble()
        if (u1 < 1e-12) u1 = 1e-12
        val u2 = random.nextDouble()
        return kotlin.math.sqrt(-2.0 * kotlin.math.ln(u1)) * kotlin.math.cos(2.0 * Math.PI * u2)
    }
}
