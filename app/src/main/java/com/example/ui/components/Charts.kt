package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ml.ConfusionMatrix
import com.example.ml.FeatureMetric
import com.example.ml.HistogramBin
import com.example.ml.ModelEvaluation
import com.example.ml.RiskBand
import com.example.ml.RocPoint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoanWiseTokens
import kotlin.math.max

/**
 * Clean minimalist semicircular risk gauge arc displaying 0–100 illustrative score.
 */
@Composable
fun RiskGaugeArc(
    score: Int,
    riskBand: RiskBand,
    modifier: Modifier = Modifier
) {
    val fc = LoanWiseTokens.fintechColors
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = when (riskBand) {
        RiskBand.LOW -> fc.riskLow
        RiskBand.MODERATE -> fc.riskModerate
        RiskBand.ELEVATED -> fc.riskElevated
    }
    val sweepFraction = (score.coerceIn(0, 100) / 100f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(175.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(210.dp, 150.dp)
                .padding(top = 8.dp)
        ) {
            val strokeWidth = 18.dp.toPx()
            val arcDiameter = minOf(size.width, size.height * 1.6f) - strokeWidth
            val topLeft = Offset((size.width - arcDiameter) / 2f, strokeWidth / 2f + 4.dp.toPx())
            val arcSize = Size(arcDiameter, arcDiameter)

            drawArc(
                color = trackColor,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = 150f,
                sweepAngle = 240f * sweepFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(
            modifier = Modifier.padding(top = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$score",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Illustrative Score / 100",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Grouped bar chart comparing real Logistic Regression vs Decision Tree evaluation metrics.
 */
@Composable
fun GroupedMetricBarChart(
    logistic: ModelEvaluation,
    decisionTree: ModelEvaluation,
    modifier: Modifier = Modifier
) {
    val fc = LoanWiseTokens.fintechColors
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val metrics = listOf(
        Triple("Accuracy", logistic.accuracy, decisionTree.accuracy),
        Triple("Precision", logistic.precision, decisionTree.precision),
        Triple("Recall", logistic.recall, decisionTree.recall),
        Triple("F1", logistic.f1Score, decisionTree.f1Score),
        Triple("ROC-AUC", logistic.rocAuc, decisionTree.rocAuc)
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LegendDot("Logistic Regression", fc.seriesLogReg)
            LegendDot("Decision Tree", fc.seriesDecTree)
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            val h = size.height
            val w = size.width
            // Horizontal guide lines at 0.25, 0.50, 0.75, 1.0
            listOf(0.25f, 0.50f, 0.75f, 1.0f).forEach { level ->
                val y = h - (h * level)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (level < 1.0f) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null
                )
            }

            val groupWidth = w / metrics.size
            val barWidth = (groupWidth * 0.28f).coerceAtMost(24.dp.toPx())
            val gap = 4.dp.toPx()

            metrics.forEachIndexed { idx, (_, lrVal, dtVal) ->
                val centerX = idx * groupWidth + groupWidth / 2f
                val lrHeight = (lrVal.toFloat().coerceIn(0f, 1f)) * (h - 6.dp.toPx())
                val dtHeight = (dtVal.toFloat().coerceIn(0f, 1f)) * (h - 6.dp.toPx())

                drawRoundRect(
                    color = fc.seriesLogReg,
                    topLeft = Offset(centerX - barWidth - gap / 2f, h - lrHeight),
                    size = Size(barWidth, lrHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = fc.seriesDecTree,
                    topLeft = Offset(centerX + gap / 2f, h - dtHeight),
                    size = Size(barWidth, dtHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            metrics.forEach { (label, lrVal, dtVal) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${(lrVal * 100).toInt()} / ${(dtVal * 100).toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Dual-model ROC Curve visualization computed strictly from held-out test probabilities.
 */
@Composable
fun RocCurveChart(
    logisticCurve: List<RocPoint>,
    logisticAuc: Double,
    treeCurve: List<RocPoint>,
    treeAuc: Double,
    modifier: Modifier = Modifier
) {
    val fc = LoanWiseTokens.fintechColors
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LegendDot("LogReg (AUC ${"%.3f".format(logisticAuc)})", fc.seriesLogReg)
            LegendDot("DecTree (AUC ${"%.3f".format(treeAuc)})", fc.seriesDecTree)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            val pad = 8.dp.toPx()
            val w = size.width - pad * 2
            val h = size.height - pad * 2

            // Grid lines
            for (step in 0..4) {
                val frac = step / 4f
                val x = pad + frac * w
                val y = pad + frac * h
                drawLine(gridColor, Offset(x, pad), Offset(x, pad + h), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(pad, y), Offset(pad + w, y), strokeWidth = 1.dp.toPx())
            }

            // Random baseline diagonal
            drawLine(
                color = gridColor,
                start = Offset(pad, pad + h),
                end = Offset(pad + w, pad),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )

            fun drawSeries(points: List<RocPoint>, color: Color) {
                if (points.isEmpty()) return
                val path = Path()
                points.forEachIndexed { idx, pt ->
                    val x = pad + (pt.fpr.toFloat().coerceIn(0f, 1f)) * w
                    val y = pad + (1f - pt.tpr.toFloat().coerceIn(0f, 1f)) * h
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            drawSeries(treeCurve, fc.seriesDecTree)
            drawSeries(logisticCurve, fc.seriesLogReg)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("0.0 False Positive Rate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("1.0 FPR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Clean 2x2 Confusion Matrix grid.
 */
@Composable
fun ConfusionMatrixGrid(
    matrix: ConfusionMatrix,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val total = matrix.total.coerceAtLeast(1)
    val fc = LoanWiseTokens.fintechColors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Spacer(modifier = Modifier.width(68.dp))
            Text(
                text = "Pred: Lower",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Pred: Elevated",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Act: Lower",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(68.dp)
            )
            MatrixCell(
                title = "TN",
                count = matrix.trueNegative,
                pct = matrix.trueNegative * 100 / total,
                bgColor = accentColor.copy(alpha = 0.16f),
                textColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            MatrixCell(
                title = "FP",
                count = matrix.falsePositive,
                pct = matrix.falsePositive * 100 / total,
                bgColor = fc.riskElevatedBg,
                textColor = fc.riskElevated,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Act: Elev.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(68.dp)
            )
            MatrixCell(
                title = "FN",
                count = matrix.falseNegative,
                pct = matrix.falseNegative * 100 / total,
                bgColor = fc.riskModerateBg,
                textColor = fc.riskModerate,
                modifier = Modifier.weight(1f)
            )
            MatrixCell(
                title = "TP",
                count = matrix.truePositive,
                pct = matrix.truePositive * 100 / total,
                bgColor = accentColor.copy(alpha = 0.22f),
                textColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MatrixCell(
    title: String,
    count: Int,
    pct: Int,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(bgColor, RoundedCornerShape(10.dp))
            .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.8f))
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = textColor
        )
        Text("$pct%", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.8f))
    }
}

/**
 * Horizontal normalized feature importance / coefficient magnitude bars.
 */
@Composable
fun FeatureImportanceList(
    metrics: List<FeatureMetric>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val top = metrics.take(7)
    val maxVal = top.maxOfOrNull { it.value }?.coerceAtLeast(1e-6) ?: 1.0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        top.forEach { item ->
            val fraction = (item.value / maxVal).toFloat().coerceIn(0.03f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.featureName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = item.displayDetail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(8.dp)
                            .background(barColor, RoundedCornerShape(4.dp))
                    )
                }
            }
        }
    }
}

/**
 * Stacked bar distribution histogram showing simulated Lower vs Elevated risk across bins.
 */
@Composable
fun StackedDistributionChart(
    bins: List<HistogramBin>,
    modifier: Modifier = Modifier
) {
    val fc = LoanWiseTokens.fintechColors
    val maxTotal = max(1, bins.maxOfOrNull { it.lowRiskCount + it.elevatedRiskCount } ?: 1)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot("Lower Risk", fc.riskLow)
            LegendDot("Elevated Risk", fc.riskElevated)
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            bins.forEach { bin ->
                val lowFrac = bin.lowRiskCount.toFloat() / maxTotal
                val highFrac = bin.elevatedRiskCount.toFloat() / maxTotal
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = "${bin.lowRiskCount + bin.elevatedRiskCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(100.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (highFrac > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((highFrac * 96f).dp.coerceAtLeast(3.dp))
                                    .background(fc.riskElevated, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                            )
                        }
                        if (lowFrac > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((lowFrac * 96f).dp.coerceAtLeast(3.dp))
                                    .background(
                                        fc.riskLow,
                                        if (highFrac == 0f) RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp) else RoundedCornerShape(0.dp)
                                    )
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            bins.forEach { bin ->
                Text(
                    text = bin.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

/**
 * Trend line chart plotting saved SQLite assessment risk scores over time.
 */
@Composable
fun ScoreTrendLineChart(
    scores: List<Int>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
    ) {
        val pad = 10.dp.toPx()
        val w = size.width - pad * 2
        val h = size.height - pad * 2

        listOf(0f, 0.35f, 0.65f, 1f).forEach { lvl ->
            val y = pad + (1f - lvl) * h
            drawLine(
                color = gridColor,
                start = Offset(pad, y),
                end = Offset(pad + w, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )
        }

        if (scores.size == 1) {
            val y = pad + (1f - scores[0] / 100f) * h
            drawCircle(color = lineColor, radius = 6.dp.toPx(), center = Offset(pad + w / 2f, y))
            return@Canvas
        }

        val stepX = w / (scores.size - 1).coerceAtLeast(1)
        val path = Path()
        scores.forEachIndexed { idx, score ->
            val x = pad + idx * stepX
            val y = pad + (1f - score.coerceIn(0, 100) / 100f) * h
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
        scores.forEachIndexed { idx, score ->
            val x = pad + idx * stepX
            val y = pad + (1f - score.coerceIn(0, 100) / 100f) * h
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(x, y))
        }
    }
}
