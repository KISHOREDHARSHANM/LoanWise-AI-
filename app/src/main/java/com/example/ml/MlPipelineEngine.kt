package com.example.ml

import com.example.util.Formatters
import kotlin.math.roundToInt

/**
 * Coordinates dataset generation, preprocessing, training, evaluation, and live inference
 * for both Logistic Regression and Decision Tree models.
 */
class MlPipelineEngine {

    private val preprocessor = DataPreprocessor()
    private var logRegModel = LogisticRegressionModel()
    private var decisionTreeModel = DecisionTreeModel()
    private var currentSnapshot: PipelineSnapshot? = null

    fun trainAndEvaluate(config: TrainingConfig = TrainingConfig()): PipelineSnapshot {
        val rawRecords = SyntheticDatasetGenerator.generate(
            sampleCount = config.datasetSize.coerceIn(200, 1500),
            seed = config.randomSeed
        )

        val split = preprocessor.fitTransformSplit(
            records = rawRecords,
            testSplitRatio = config.testSplitRatio,
            seed = config.randomSeed
        )

        // Train Logistic Regression on standardized features
        val lrStart = System.nanoTime()
        val lr = LogisticRegressionModel(
            learningRate = config.lrLearningRate,
            epochs = config.lrEpochs,
            l2Penalty = config.lrL2Penalty
        )
        lr.fit(split.trainScaled, split.trainLabels)
        val lrMs = ((System.nanoTime() - lrStart) / 1_000_000L).coerceAtLeast(1L)
        val lrProbs = lr.predictProbabilities(split.testScaled)
        val lrEval = evaluate(
            modelType = ModelType.LOGISTIC_REGRESSION,
            yTrue = split.testLabels,
            yProb = lrProbs,
            featureMetrics = lr.featureImportances(),
            durationMs = lrMs,
            trainCount = split.trainLabels.size,
            testCount = split.testLabels.size,
            hyperparamSummary = "L2=${"%.2f".format(config.lrL2Penalty)}, lr=${config.lrLearningRate}, ${config.lrEpochs} epochs"
        )

        // Train Decision Tree on unscaled (human-readable threshold) features
        val dtStart = System.nanoTime()
        val dt = DecisionTreeModel(
            maxDepth = config.dtMaxDepth.coerceIn(2, 9),
            minSamplesLeaf = config.dtMinSamplesLeaf.coerceIn(3, 25)
        )
        dt.fit(split.trainRaw, split.trainLabels)
        val dtMs = ((System.nanoTime() - dtStart) / 1_000_000L).coerceAtLeast(1L)
        val dtProbs = dt.predictProbabilities(split.testRaw)
        val dtEval = evaluate(
            modelType = ModelType.DECISION_TREE,
            yTrue = split.testLabels,
            yProb = dtProbs,
            featureMetrics = dt.featureImportances(),
            durationMs = dtMs,
            trainCount = split.trainLabels.size,
            testCount = split.testLabels.size,
            hyperparamSummary = "maxDepth=${config.dtMaxDepth}, minLeaf=${config.dtMinSamplesLeaf}, Gini criterion"
        )

        logRegModel = lr
        decisionTreeModel = dt

        val summary = buildDatasetSummary(rawRecords, split)
        val snapshot = PipelineSnapshot(
            config = config,
            datasetSummary = summary,
            logisticEvaluation = lrEval,
            decisionTreeEvaluation = dtEval,
            trainedTimestampMillis = System.currentTimeMillis(),
            rawRecords = rawRecords
        )
        currentSnapshot = snapshot
        return snapshot
    }

    fun predict(input: ApplicantInput, modelType: ModelType): PredictionResult {
        if (currentSnapshot == null) {
            trainAndEvaluate()
        }

        val rawFeatures = preprocessor.transformApplicantRaw(input)
        val scaledFeatures = preprocessor.standardize(rawFeatures)

        val lrProb = logRegModel.predictProbability(scaledFeatures)
        val dtProb = decisionTreeModel.predictProbability(rawFeatures)

        val primaryProb = when (modelType) {
            ModelType.LOGISTIC_REGRESSION -> lrProb
            ModelType.DECISION_TREE -> dtProb
        }.coerceIn(0.01, 0.99)

        val altType = when (modelType) {
            ModelType.LOGISTIC_REGRESSION -> ModelType.DECISION_TREE
            ModelType.DECISION_TREE -> ModelType.LOGISTIC_REGRESSION
        }
        val altProb = when (altType) {
            ModelType.LOGISTIC_REGRESSION -> lrProb
            ModelType.DECISION_TREE -> dtProb
        }.coerceIn(0.01, 0.99)

        val score = (primaryProb * 100.0).roundToInt().coerceIn(1, 99)
        val band = RiskBand.fromProbability(primaryProb)

        val rawValueLabels = listOf(
            Formatters.currencyCompact(input.annualIncome),
            Formatters.currencyCompact(input.requestedLoanAmount),
            "${input.loanTermMonths} months",
            "${input.creditHistoryScore.roundToInt()}",
            Formatters.currencyCompact(input.existingMonthlyDebt),
            "${"%.1f".format(input.debtToIncomeRatio * 100)}%",
            "${"%.1f".format(input.loanToIncomeRatio * 100)}%",
            if (input.employmentType == EmploymentType.SELF_EMPLOYED) "Yes" else "No",
            if (input.employmentType == EmploymentType.CONTRACT) "Yes" else "No",
            if (input.employmentType == EmploymentType.UNEMPLOYED) "Yes" else "No",
            if (input.propertyOwnership == PropertyOwnership.MORTGAGE) "Yes" else "No",
            if (input.propertyOwnership == PropertyOwnership.RENT) "Yes" else "No"
        )

        val lrContributions = logRegModel.featureContributions(scaledFeatures, rawValueLabels).take(6)
        val decisionPath = decisionTreeModel.traceDecisionPath(rawFeatures)

        val explanation = buildExplanation(modelType, band, score, input, lrContributions, dtProb, lrProb)

        val limitations = listOf(
            "Trained exclusively on a synthetic demonstration dataset generated mathematically for educational illustration.",
            "Does not account for verified income documents, payment delinquencies, collateral appraisals, macroeconomic trends, or local lending regulations.",
            "Outputs represent relative simulated risk scores and must never be treated as a real loan approval, rejection, or credit underwriting decision.",
            "No fairness auditing, disparate impact testing, or regulatory compliance certification has been performed on this model."
        )

        return PredictionResult(
            modelType = modelType,
            riskProbability = primaryProb,
            riskScore = score,
            riskBand = band,
            debtToIncomeRatio = input.debtToIncomeRatio,
            loanToIncomeRatio = input.loanToIncomeRatio,
            estimatedMonthlyPayment = input.estimatedMonthlyPayment,
            contributions = lrContributions,
            decisionPath = decisionPath,
            explanationSummary = explanation,
            limitations = limitations,
            alternateModelProbability = altProb,
            alternateModelType = altType
        )
    }

    private fun buildExplanation(
        modelType: ModelType,
        band: RiskBand,
        score: Int,
        input: ApplicantInput,
        topContributions: List<FeatureContribution>,
        dtProb: Double,
        lrProb: Double
    ): String {
        val topUp = topContributions.firstOrNull { it.contribution > 0.05 }
        val topDown = topContributions.firstOrNull { it.contribution < -0.05 }
        val modelDesc = if (modelType == ModelType.LOGISTIC_REGRESSION) {
            "Logistic Regression estimated a $score/100 illustrative risk index from the weighted linear combination of standardized financial ratios."
        } else {
            "The Decision Tree routed this profile through learned Gini-impurity thresholds to reach a $score/100 illustrative risk index."
        }

        val drivers = buildString {
            if (topUp != null) append(" Upward pressure came mainly from ${topUp.featureName} (${topUp.inputValueLabel}).")
            if (topDown != null) append(" Risk was offset by ${topDown.featureName} (${topDown.inputValueLabel}).")
        }

        val dtiPct = "%.1f".format(input.debtToIncomeRatio * 100)
        val agreement = if (kotlin.math.abs(dtProb - lrProb) < 0.15) {
            "Both classifiers broadly agree within 15 percentage points on this profile."
        } else {
            "The two classifiers diverge slightly (${(lrProb * 100).roundToInt()} vs ${(dtProb * 100).roundToInt()}), illustrating how linear and tree-based boundaries behave differently."
        }

        return "$modelDesc Estimated total debt-to-income stands at $dtiPct%.$drivers $agreement (${band.label}.)"
    }

    private fun evaluate(
        modelType: ModelType,
        yTrue: IntArray,
        yProb: DoubleArray,
        featureMetrics: List<FeatureMetric>,
        durationMs: Long,
        trainCount: Int,
        testCount: Int,
        hyperparamSummary: String
    ): ModelEvaluation {
        var tp = 0
        var fp = 0
        var tn = 0
        var fn = 0

        for (i in yTrue.indices) {
            val pred = if (yProb[i] >= 0.5) 1 else 0
            val actual = yTrue[i]
            when {
                pred == 1 && actual == 1 -> tp++
                pred == 1 && actual == 0 -> fp++
                pred == 0 && actual == 0 -> tn++
                else -> fn++
            }
        }

        val total = (tp + fp + tn + fn).coerceAtLeast(1)
        val accuracy = (tp + tn).toDouble() / total
        val precision = if (tp + fp == 0) 0.0 else tp.toDouble() / (tp + fp)
        val recall = if (tp + fn == 0) 0.0 else tp.toDouble() / (tp + fn)
        val f1 = if (precision + recall == 0.0) 0.0 else 2.0 * precision * recall / (precision + recall)

        val rocPoints = buildRocCurve(yTrue, yProb)
        val rocAuc = computeAuc(rocPoints)

        return ModelEvaluation(
            modelType = modelType,
            accuracy = accuracy,
            precision = precision,
            recall = recall,
            f1Score = f1,
            rocAuc = rocAuc,
            confusionMatrix = ConfusionMatrix(tp, fp, tn, fn),
            rocCurve = rocPoints,
            featureMetrics = featureMetrics,
            trainingDurationMs = durationMs,
            trainSampleCount = trainCount,
            testSampleCount = testCount,
            hyperparameterSummary = hyperparamSummary
        )
    }

    private fun buildRocCurve(yTrue: IntArray, yProb: DoubleArray): List<RocPoint> {
        val totalPos = yTrue.count { it == 1 }.coerceAtLeast(1)
        val totalNeg = yTrue.count { it == 0 }.coerceAtLeast(1)

        val thresholds = (0..40).map { it / 40.0 }.reversed()
        val points = thresholds.map { th ->
            var tp = 0
            var fp = 0
            for (i in yTrue.indices) {
                if (yProb[i] >= th) {
                    if (yTrue[i] == 1) tp++ else fp++
                }
            }
            RocPoint(
                fpr = fp.toDouble() / totalNeg,
                tpr = tp.toDouble() / totalPos,
                threshold = th
            )
        }

        // Ensure endpoints (0,0) and (1,1) are present and sorted by FPR ascending
        val full = buildList {
            add(RocPoint(0.0, 0.0, 1.0))
            addAll(points)
            add(RocPoint(1.0, 1.0, 0.0))
        }.sortedWith(compareBy<RocPoint> { it.fpr }.thenBy { it.tpr })

        return full
    }

    private fun computeAuc(rocPoints: List<RocPoint>): Double {
        var area = 0.0
        for (i in 1 until rocPoints.size) {
            val dx = rocPoints[i].fpr - rocPoints[i - 1].fpr
            val avgY = (rocPoints[i].tpr + rocPoints[i - 1].tpr) / 2.0
            area += dx * avgY
        }
        return area.coerceIn(0.0, 1.0)
    }

    private fun buildDatasetSummary(
        rawRecords: List<RawLoanRecord>,
        split: DataPreprocessor.SplitData
    ): DatasetSummary {
        val imputed = rawRecords.map { preprocessor.imputeRecord(it) }
        val total = imputed.size.coerceAtLeast(1)
        val posCount = imputed.count { it.targetDefaultRisk == 1 }
        val posRate = posCount.toDouble() / total

        val meanIncome = imputed.mapNotNull { it.annualIncome }.average()
        val meanLoan = imputed.mapNotNull { it.requestedLoanAmount }.average()
        val meanCredit = imputed.mapNotNull { it.creditHistoryScore }.average()

        val creditBuckets = listOf(
            300.0..549.9 to "300–549",
            550.0..619.9 to "550–619",
            620.0..679.9 to "620–679",
            680.0..739.9 to "680–739",
            740.0..850.0 to "740–850"
        )
        val creditDist = creditBuckets.map { (range, label) ->
            val inRange = imputed.filter { (it.creditHistoryScore ?: 675.0) in range }
            HistogramBin(
                label = label,
                lowRiskCount = inRange.count { it.targetDefaultRisk == 0 },
                elevatedRiskCount = inRange.count { it.targetDefaultRisk == 1 }
            )
        }

        val ltiBuckets = listOf(
            0.0..0.199 to "<0.2x",
            0.2..0.349 to "0.2–0.35x",
            0.35..0.499 to "0.35–0.5x",
            0.5..0.699 to "0.5–0.7x",
            0.7..20.0 to "0.7x+"
        )
        val ltiDist = ltiBuckets.map { (range, label) ->
            val inRange = imputed.filter {
                val inc = (it.annualIncome ?: 1.0).coerceAtLeast(1.0)
                val loan = it.requestedLoanAmount ?: 0.0
                (loan / inc) in range
            }
            HistogramBin(
                label = label,
                lowRiskCount = inRange.count { it.targetDefaultRisk == 0 },
                elevatedRiskCount = inRange.count { it.targetDefaultRisk == 1 }
            )
        }

        val empMap = imputed.mapNotNull { it.employmentType }.groupingBy { it }.eachCount()
        val propMap = imputed.mapNotNull { it.propertyOwnership }.groupingBy { it }.eachCount()

        return DatasetSummary(
            totalRecords = rawRecords.size,
            trainRecords = split.trainLabels.size,
            testRecords = split.testLabels.size,
            positiveRate = posRate,
            negativeRate = 1.0 - posRate,
            missingValueStats = split.missingStats,
            totalMissingCells = split.missingStats.sumOf { it.missingCount },
            meanAnnualIncome = meanIncome,
            meanLoanAmount = meanLoan,
            meanCreditScore = meanCredit,
            creditScoreDistribution = creditDist,
            loanToIncomeDistribution = ltiDist,
            employmentBreakdown = empMap,
            propertyBreakdown = propMap
        )
    }
}
