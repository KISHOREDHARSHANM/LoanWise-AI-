package com.example.ml

import kotlin.math.abs
import kotlin.math.exp

/**
 * Genuine L2-regularized Logistic Regression trained with batch gradient descent
 * on standardized features. Computes exact per-feature log-odds contributions for explainability.
 */
class LogisticRegressionModel(
    private val learningRate: Double = 0.08,
    private val epochs: Int = 350,
    private val l2Penalty: Double = 0.15
) {
    private var weights: DoubleArray = DoubleArray(DataPreprocessor.FEATURE_NAMES.size)
    private var bias: Double = 0.0

    fun fit(xTrain: Array<DoubleArray>, yTrain: IntArray) {
        val n = xTrain.size.coerceAtLeast(1)
        val cols = xTrain[0].size
        weights = DoubleArray(cols) { 0.0 }
        bias = 0.0

        val gradW = DoubleArray(cols)
        for (epoch in 0 until epochs) {
            for (j in 0 until cols) gradW[j] = 0.0
            var gradB = 0.0

            for (i in 0 until n) {
                var z = bias
                val row = xTrain[i]
                for (j in 0 until cols) {
                    z += weights[j] * row[j]
                }
                val pred = sigmoid(z)
                val err = pred - yTrain[i].toDouble()
                for (j in 0 until cols) {
                    gradW[j] += err * row[j]
                }
                gradB += err
            }

            // Gentle cosine-like step decay for crisp convergence
            val lr = learningRate / (1.0 + epoch * 0.002)
            for (j in 0 until cols) {
                val regTerm = (l2Penalty * weights[j]) / n
                weights[j] -= lr * ((gradW[j] / n) + regTerm)
            }
            bias -= lr * (gradB / n)
        }
    }

    fun predictProbability(xScaled: DoubleArray): Double {
        var z = bias
        for (j in weights.indices) {
            z += weights[j] * xScaled[j]
        }
        return sigmoid(z)
    }

    fun predictProbabilities(xBatch: Array<DoubleArray>): DoubleArray =
        DoubleArray(xBatch.size) { predictProbability(xBatch[it]) }

    /**
     * Exact linear log-odds contributions: weight_j * x_scaled_j.
     * Positive pushes the probability toward elevated simulated risk.
     */
    fun featureContributions(xScaled: DoubleArray, rawLabels: List<String>): List<FeatureContribution> {
        return weights.indices.map { j ->
            val contrib = weights[j] * xScaled[j]
            FeatureContribution(
                featureName = DataPreprocessor.FEATURE_NAMES[j],
                contribution = contrib,
                inputValueLabel = rawLabels.getOrElse(j) { "" },
                directionLabel = when {
                    contrib > 0.08 -> "Increases risk score"
                    contrib < -0.08 -> "Lowers risk score"
                    else -> "Minimal effect"
                }
            )
        }.sortedByDescending { abs(it.contribution) }
    }

    fun featureImportances(): List<FeatureMetric> {
        val totalAbs = weights.sumOf { abs(it) }.coerceAtLeast(1e-8)
        return weights.indices.map { j ->
            val norm = abs(weights[j]) / totalAbs
            val sign = if (weights[j] >= 0) "+" else ""
            FeatureMetric(
                featureName = DataPreprocessor.FEATURE_NAMES[j],
                value = norm,
                displayDetail = "β = $sign${"%.3f".format(weights[j])}"
            )
        }.sortedByDescending { it.value }
    }

    private fun sigmoid(z: Double): Double {
        val clamped = z.coerceIn(-35.0, 35.0)
        return 1.0 / (1.0 + exp(-clamped))
    }
}
