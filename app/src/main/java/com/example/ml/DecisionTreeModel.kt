package com.example.ml

import com.example.util.Formatters

/**
 * Genuine CART-style binary Decision Tree Classifier optimizing Gini impurity reduction.
 * Supports bounded max depth, minimum leaf samples, probability estimation,
 * Gini feature importance calculation, and human-readable decision path tracing.
 */
class DecisionTreeModel(
    private val maxDepth: Int = 5,
    private val minSamplesLeaf: Int = 8
) {
    private sealed class Node {
        data class Leaf(
            val positiveProbability: Double,
            val sampleCount: Int,
            val positiveCount: Int
        ) : Node()

        data class Split(
            val featureIndex: Int,
            val threshold: Double,
            val left: Node,
            val right: Node,
            val sampleCount: Int,
            val impurityGain: Double
        ) : Node()
    }

    private var root: Node = Node.Leaf(0.5, 0, 0)
    private var totalImpurityWeight = DoubleArray(DataPreprocessor.FEATURE_NAMES.size)

    fun fit(xTrain: Array<DoubleArray>, yTrain: IntArray) {
        totalImpurityWeight = DoubleArray(xTrain[0].size)
        val indices = xTrain.indices.toList()
        root = buildTree(xTrain, yTrain, indices, depth = 0)
    }

    fun predictProbability(xRaw: DoubleArray): Double {
        var node = root
        while (node is Node.Split) {
            node = if (xRaw[node.featureIndex] <= node.threshold) node.left else node.right
        }
        return (node as Node.Leaf).positiveProbability
    }

    fun predictProbabilities(xBatch: Array<DoubleArray>): DoubleArray =
        DoubleArray(xBatch.size) { predictProbability(xBatch[it]) }

    fun traceDecisionPath(xRaw: DoubleArray): List<String> {
        val steps = ArrayList<String>()
        var node = root
        var stepNum = 1
        while (node is Node.Split) {
            val feature = DataPreprocessor.FEATURE_NAMES[node.featureIndex]
            val value = formatFeatureValue(node.featureIndex, xRaw[node.featureIndex])
            val threshold = formatFeatureValue(node.featureIndex, node.threshold)
            val goLeft = xRaw[node.featureIndex] <= node.threshold
            val op = if (goLeft) "≤" else ">"
            steps.add("Step $stepNum: $feature ($value) $op $threshold")
            node = if (goLeft) node.left else node.right
            stepNum++
        }
        val leaf = node as Node.Leaf
        steps.add(
            "Leaf node: ${leaf.positiveCount}/${leaf.sampleCount} simulated elevated-risk records (${"%.1f".format(leaf.positiveProbability * 100)}%)"
        )
        return steps
    }

    fun featureImportances(): List<FeatureMetric> {
        val sum = totalImpurityWeight.sum().coerceAtLeast(1e-9)
        return totalImpurityWeight.indices.map { j ->
            val share = totalImpurityWeight[j] / sum
            FeatureMetric(
                featureName = DataPreprocessor.FEATURE_NAMES[j],
                value = share,
                displayDetail = "${"%.1f".format(share * 100)}% Gini"
            )
        }.sortedByDescending { it.value }
    }

    private fun buildTree(
        x: Array<DoubleArray>,
        y: IntArray,
        indices: List<Int>,
        depth: Int
    ): Node {
        val n = indices.size
        var pos = 0
        for (idx in indices) pos += y[idx]
        val prob = if (n == 0) 0.5 else pos.toDouble() / n.toDouble()

        // Stopping criteria
        if (depth >= maxDepth || n < minSamplesLeaf * 2 || pos == 0 || pos == n) {
            return Node.Leaf(prob, n, pos)
        }

        val parentGini = gini(pos, n)
        var bestGain = 1e-6
        var bestFeature = -1
        var bestThreshold = 0.0
        var bestLeft = emptyList<Int>()
        var bestRight = emptyList<Int>()

        val numFeatures = x[0].size
        for (f in 0 until numFeatures) {
            val sortedVals = indices.map { x[it][f] }.distinct().sorted()
            if (sortedVals.size <= 1) continue

            // Candidate split thresholds (subsample quantiles for speed if many unique values)
            val candidates = if (sortedVals.size <= 24) {
                (0 until sortedVals.size - 1).map { (sortedVals[it] + sortedVals[it + 1]) / 2.0 }
            } else {
                (1..16).map { k ->
                    val posIdx = (k * (sortedVals.size - 1)) / 17
                    (sortedVals[posIdx] + sortedVals[(posIdx + 1).coerceAtMost(sortedVals.lastIndex)]) / 2.0
                }.distinct()
            }

            for (threshold in candidates) {
                var leftCount = 0
                var leftPos = 0
                for (idx in indices) {
                    if (x[idx][f] <= threshold) {
                        leftCount++
                        leftPos += y[idx]
                    }
                }
                val rightCount = n - leftCount
                if (leftCount < minSamplesLeaf || rightCount < minSamplesLeaf) continue

                val rightPos = pos - leftPos
                val weightedGini = (leftCount.toDouble() / n) * gini(leftPos, leftCount) +
                    (rightCount.toDouble() / n) * gini(rightPos, rightCount)
                val gain = parentGini - weightedGini

                if (gain > bestGain) {
                    bestGain = gain
                    bestFeature = f
                    bestThreshold = threshold
                }
            }
        }

        if (bestFeature == -1) {
            return Node.Leaf(prob, n, pos)
        }

        val leftList = ArrayList<Int>(n)
        val rightList = ArrayList<Int>(n)
        for (idx in indices) {
            if (x[idx][bestFeature] <= bestThreshold) leftList.add(idx) else rightList.add(idx)
        }
        bestLeft = leftList
        bestRight = rightList

        totalImpurityWeight[bestFeature] += bestGain * n

        return Node.Split(
            featureIndex = bestFeature,
            threshold = bestThreshold,
            left = buildTree(x, y, bestLeft, depth + 1),
            right = buildTree(x, y, bestRight, depth + 1),
            sampleCount = n,
            impurityGain = bestGain
        )
    }

    private fun gini(positive: Int, total: Int): Double {
        if (total == 0) return 0.0
        val p = positive.toDouble() / total.toDouble()
        return 2.0 * p * (1.0 - p)
    }

    private fun formatFeatureValue(featureIndex: Int, value: Double): String = when (featureIndex) {
        0, 1, 4 -> Formatters.currencyCompact(value)
        2 -> "${value.toInt()} mo"
        3 -> "${value.toInt()}"
        5, 6 -> "${"%.1f".format(value * 100)}%"
        else -> if (value >= 0.5) "Yes" else "No"
    }
}
