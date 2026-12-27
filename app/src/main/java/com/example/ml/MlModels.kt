package com.example.ml

enum class EmploymentType(val displayName: String, val code: Int) {
    SALARIED("Salaried (Full-Time)", 0),
    SELF_EMPLOYED("Self-Employed", 1),
    CONTRACT("Contract / Freelance", 2),
    UNEMPLOYED("Unemployed / Student", 3);

    companion object {
        fun fromNameOrDefault(value: String?): EmploymentType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) }
                ?: SALARIED
    }
}

enum class PropertyOwnership(val displayName: String, val code: Int) {
    OWNED("Owned Outright", 0),
    MORTGAGE("Mortgaged", 1),
    RENT("Renting", 2);

    companion object {
        fun fromNameOrDefault(value: String?): PropertyOwnership =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) }
                ?: RENT
    }
}

enum class ModelType(val displayName: String, val shortName: String, val description: String) {
    LOGISTIC_REGRESSION(
        displayName = "Logistic Regression",
        shortName = "LogReg",
        description = "Linear probabilistic classifier trained via L2-regularized gradient descent on standardized features."
    ),
    DECISION_TREE(
        displayName = "Decision Tree Classifier",
        shortName = "DecTree",
        description = "Interpretable CART-style binary tree optimizing Gini impurity reduction with bounded depth."
    );

    companion object {
        fun fromNameOrDefault(value: String?): ModelType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LOGISTIC_REGRESSION
    }
}

enum class RiskBand(val label: String, val guidance: String) {
    LOW(
        label = "Lower Illustrative Risk",
        guidance = "In the synthetic dataset, profiles with similar ratios historically showed lower simulated default frequency."
    ),
    MODERATE(
        label = "Moderate Illustrative Risk",
        guidance = "In the synthetic dataset, profiles with similar attributes exhibited mixed simulated outcomes near the decision boundary."
    ),
    ELEVATED(
        label = "Elevated Illustrative Risk",
        guidance = "In the synthetic dataset, profiles with similar leverage or credit signals more frequently corresponded to simulated stress events."
    );

    companion object {
        fun fromProbability(probability: Double): RiskBand = when {
            probability < 0.35 -> LOW
            probability < 0.65 -> MODERATE
            else -> ELEVATED
        }
    }
}

/**
 * Raw applicant profile supporting nullable attributes in the synthetic dataset
 * to demonstrate genuine missing value imputation during preprocessing.
 */
data class RawLoanRecord(
    val id: Int,
    val annualIncome: Double?,
    val requestedLoanAmount: Double?,
    val loanTermMonths: Int?,
    val creditHistoryScore: Double?, // 300 to 850 scale
    val existingMonthlyDebt: Double?,
    val employmentType: EmploymentType?,
    val propertyOwnership: PropertyOwnership?,
    val targetDefaultRisk: Int // 1 = Elevated synthetic risk event, 0 = Lower synthetic risk event
)

data class ApplicantInput(
    val applicantLabel: String,
    val annualIncome: Double,
    val requestedLoanAmount: Double,
    val loanTermMonths: Int,
    val creditHistoryScore: Double,
    val existingMonthlyDebt: Double,
    val employmentType: EmploymentType,
    val propertyOwnership: PropertyOwnership
) {
    val estimatedMonthlyPayment: Double
        get() {
            // Simple illustrative amortization at a fixed 7.5% nominal APR solely for DTI ratio calculation
            val monthlyRate = 0.075 / 12.0
            val n = loanTermMonths.coerceAtLeast(1)
            val factor = Math.pow(1.0 + monthlyRate, n.toDouble())
            return if (factor - 1.0 == 0.0) requestedLoanAmount / n
            else requestedLoanAmount * (monthlyRate * factor) / (factor - 1.0)
        }

    val debtToIncomeRatio: Double
        get() {
            val monthlyIncome = (annualIncome / 12.0).coerceAtLeast(1.0)
            return ((existingMonthlyDebt + estimatedMonthlyPayment) / monthlyIncome).coerceIn(0.0, 5.0)
        }

    val loanToIncomeRatio: Double
        get() = (requestedLoanAmount / annualIncome.coerceAtLeast(1.0)).coerceIn(0.0, 20.0)
}

data class ConfusionMatrix(
    val truePositive: Int,
    val falsePositive: Int,
    val trueNegative: Int,
    val falseNegative: Int
) {
    val total: Int get() = truePositive + falsePositive + trueNegative + falseNegative
}

data class RocPoint(
    val fpr: Double,
    val tpr: Double,
    val threshold: Double
)

data class FeatureMetric(
    val featureName: String,
    val value: Double, // Absolute importance or signed coefficient
    val displayDetail: String
)

data class ModelEvaluation(
    val modelType: ModelType,
    val accuracy: Double,
    val precision: Double,
    val recall: Double,
    val f1Score: Double,
    val rocAuc: Double,
    val confusionMatrix: ConfusionMatrix,
    val rocCurve: List<RocPoint>,
    val featureMetrics: List<FeatureMetric>,
    val trainingDurationMs: Long,
    val trainSampleCount: Int,
    val testSampleCount: Int,
    val hyperparameterSummary: String
)

data class FeatureContribution(
    val featureName: String,
    val contribution: Double, // Positive increases risk score, negative decreases risk score
    val inputValueLabel: String,
    val directionLabel: String
)

data class PredictionResult(
    val modelType: ModelType,
    val riskProbability: Double, // 0.0 .. 1.0
    val riskScore: Int,          // 0 .. 100
    val riskBand: RiskBand,
    val debtToIncomeRatio: Double,
    val loanToIncomeRatio: Double,
    val estimatedMonthlyPayment: Double,
    val contributions: List<FeatureContribution>,
    val decisionPath: List<String>,
    val explanationSummary: String,
    val limitations: List<String>,
    val alternateModelProbability: Double,
    val alternateModelType: ModelType
)

data class MissingValueStat(
    val columnName: String,
    val missingCount: Int,
    val strategy: String,
    val imputedValueLabel: String
)

data class HistogramBin(
    val label: String,
    val lowRiskCount: Int,
    val elevatedRiskCount: Int
)

data class DatasetSummary(
    val totalRecords: Int,
    val trainRecords: Int,
    val testRecords: Int,
    val positiveRate: Double,
    val negativeRate: Double,
    val missingValueStats: List<MissingValueStat>,
    val totalMissingCells: Int,
    val meanAnnualIncome: Double,
    val meanLoanAmount: Double,
    val meanCreditScore: Double,
    val creditScoreDistribution: List<HistogramBin>,
    val loanToIncomeDistribution: List<HistogramBin>,
    val employmentBreakdown: Map<EmploymentType, Int>,
    val propertyBreakdown: Map<PropertyOwnership, Int>
)

data class TrainingConfig(
    val datasetSize: Int = 600,
    val testSplitRatio: Double = 0.20,
    val randomSeed: Long = 42L,
    val lrLearningRate: Double = 0.08,
    val lrEpochs: Int = 350,
    val lrL2Penalty: Double = 0.15,
    val dtMaxDepth: Int = 5,
    val dtMinSamplesLeaf: Int = 8
)

data class PipelineSnapshot(
    val config: TrainingConfig,
    val datasetSummary: DatasetSummary,
    val logisticEvaluation: ModelEvaluation,
    val decisionTreeEvaluation: ModelEvaluation,
    val trainedTimestampMillis: Long,
    val rawRecords: List<RawLoanRecord>
) {
    fun evaluationFor(modelType: ModelType): ModelEvaluation = when (modelType) {
        ModelType.LOGISTIC_REGRESSION -> logisticEvaluation
        ModelType.DECISION_TREE -> decisionTreeEvaluation
    }
}
