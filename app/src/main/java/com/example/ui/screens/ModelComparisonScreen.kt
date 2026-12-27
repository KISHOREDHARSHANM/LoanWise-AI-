package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ml.ModelEvaluation
import com.example.ui.components.ConfusionMatrixGrid
import com.example.ui.components.FintechCard
import com.example.ui.components.GroupedMetricBarChart
import com.example.ui.components.RocCurveChart
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoanWiseTokens
import com.example.ui.viewmodel.PipelineUiState
import com.example.util.Formatters
import kotlin.math.roundToInt

@Composable
fun ModelComparisonScreen(
    pipelineState: PipelineUiState,
    isRetraining: Boolean,
    onRetrain: (datasetSize: Int, testSplit: Double, dtDepth: Int, lrL2: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when (pipelineState) {
            is PipelineUiState.Training -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is PipelineUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(pipelineState.message, color = MaterialTheme.colorScheme.error)
                }
            }

            is PipelineUiState.Ready -> {
                val snapshot = pipelineState.snapshot
                val lr = snapshot.logisticEvaluation
                val dt = snapshot.decisionTreeEvaluation
                val fc = LoanWiseTokens.fintechColors

                var datasetSize by remember(snapshot.config.datasetSize) { mutableIntStateOf(snapshot.config.datasetSize) }
                var testSplit by remember(snapshot.config.testSplitRatio) { mutableDoubleStateOf(snapshot.config.testSplitRatio) }
                var dtDepth by remember(snapshot.config.dtMaxDepth) { mutableIntStateOf(snapshot.config.dtMaxDepth) }
                var lrPenalty by remember(snapshot.config.lrL2Penalty) { mutableDoubleStateOf(snapshot.config.lrL2Penalty) }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 880.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Model Comparison", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "Live evaluation computed on ${snapshot.datasetSummary.testRecords} held-out test records (${Formatters.dateTime(snapshot.trainedTimestampMillis)}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Performance Metrics Table", style = MaterialTheme.typography.titleMedium)
                                ComparisonRow("Metric", "LogReg", "DecTree", isHeader = true)
                                HorizontalDivider()
                                ComparisonRow("Accuracy", Formatters.percent(lr.accuracy, 1), Formatters.percent(dt.accuracy, 1))
                                ComparisonRow("Precision", Formatters.percent(lr.precision, 1), Formatters.percent(dt.precision, 1))
                                ComparisonRow("Recall", Formatters.percent(lr.recall, 1), Formatters.percent(dt.recall, 1))
                                ComparisonRow("F1-Score", Formatters.metric(lr.f1Score, 3), Formatters.metric(dt.f1Score, 3))
                                ComparisonRow("ROC-AUC", Formatters.metric(lr.rocAuc, 3), Formatters.metric(dt.rocAuc, 3))
                                ComparisonRow("Train Time", "${lr.trainingDurationMs} ms", "${dt.trainingDurationMs} ms")
                            }
                        }
                    }

                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Visual Metric Comparison", style = MaterialTheme.typography.titleMedium)
                                GroupedMetricBarChart(logistic = lr, decisionTree = dt)
                            }
                        }
                    }

                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ROC Curve (Receiver Operating Characteristic)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Higher curves approaching the top-left corner indicate stronger class separation on the synthetic test split.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                RocCurveChart(
                                    logisticCurve = lr.rocCurve,
                                    logisticAuc = lr.rocAuc,
                                    treeCurve = dt.rocCurve,
                                    treeAuc = dt.rocAuc
                                )
                            }
                        }
                    }

                    item {
                        ConfusionMatrixCard(lr, fc.seriesLogReg)
                    }

                    item {
                        ConfusionMatrixCard(dt, fc.seriesDecTree)
                    }

                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Outlined.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text("Retrain with Custom Hyperparameters", style = MaterialTheme.typography.titleMedium)
                                }

                                SliderParameter(
                                    label = "Synthetic Dataset Size",
                                    valueLabel = "$datasetSize records",
                                    value = datasetSize.toFloat(),
                                    range = 250f..1200f,
                                    onChange = { datasetSize = ((it / 50f).roundToInt() * 50).coerceIn(250, 1200) }
                                )

                                SliderParameter(
                                    label = "Test Split Ratio",
                                    valueLabel = Formatters.percent(testSplit, 0),
                                    value = testSplit.toFloat(),
                                    range = 0.15f..0.35f,
                                    onChange = { testSplit = ((it * 20f).roundToInt() / 20.0).coerceIn(0.15, 0.35) }
                                )

                                SliderParameter(
                                    label = "Decision Tree Max Depth",
                                    valueLabel = "$dtDepth levels",
                                    value = dtDepth.toFloat(),
                                    range = 2f..8f,
                                    onChange = { dtDepth = it.roundToInt().coerceIn(2, 8) }
                                )

                                SliderParameter(
                                    label = "Logistic Regression L2 Penalty",
                                    valueLabel = "%.2f".format(lrPenalty),
                                    value = lrPenalty.toFloat(),
                                    range = 0.01f..1.50f,
                                    onChange = { lrPenalty = ((it * 20f).roundToInt() / 20.0).coerceIn(0.01, 1.50) }
                                )

                                Button(
                                    onClick = { onRetrain(datasetSize, testSplit, dtDepth, lrPenalty) },
                                    enabled = !isRetraining,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("models_retrain_button")
                                ) {
                                    if (isRetraining) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Retraining Classifiers...")
                                    } else {
                                        Text("Retrain & Re-evaluate Both Models")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfusionMatrixCard(eval: ModelEvaluation, accent: androidx.compose.ui.graphics.Color) {
    FintechCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${eval.modelType.displayName} — Confusion Matrix", style = MaterialTheme.typography.titleMedium)
            Text(
                text = eval.hyperparameterSummary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ConfusionMatrixGrid(matrix = eval.confusionMatrix, accentColor = accent)
        }
    }
}

@Composable
private fun ComparisonRow(
    label: String,
    valA: String,
    valB: String,
    isHeader: Boolean = false
) {
    val style = if (isHeader) {
        MaterialTheme.typography.labelLarge
    } else {
        MaterialTheme.typography.bodyMedium
    }
    val mono = if (isHeader) style else style.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = style, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1.3f))
        Text(valA, style = mono, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
        Text(valB, style = mono, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SliderParameter(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
