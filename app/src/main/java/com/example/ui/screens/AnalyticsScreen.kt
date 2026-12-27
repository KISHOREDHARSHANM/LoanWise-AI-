package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditScore
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AssessmentEntity
import com.example.ui.components.FeatureImportanceList
import com.example.ui.components.FintechCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.components.ScoreTrendLineChart
import com.example.ui.components.StackedDistributionChart
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoanWiseTokens
import com.example.ui.viewmodel.PipelineUiState
import com.example.util.Formatters

@Composable
fun AnalyticsScreen(
    pipelineState: PipelineUiState,
    assessments: List<AssessmentEntity>,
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
                val summary = snapshot.datasetSummary
                val fc = LoanWiseTokens.fintechColors

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 880.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Analytics & Visualisation", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "Exploratory profile computed directly from the synthetic dataset and your SQLite assessment history.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMetricCard(
                                    label = "Mean Income",
                                    value = Formatters.currencyCompact(summary.meanAnnualIncome),
                                    sublabel = "Imputed dataset mean",
                                    icon = Icons.Outlined.Payments,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMetricCard(
                                    label = "Mean Loan",
                                    value = Formatters.currencyCompact(summary.meanLoanAmount),
                                    sublabel = "Principal requested",
                                    icon = Icons.Outlined.AccountBalance,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMetricCard(
                                    label = "Avg Credit Score",
                                    value = "${summary.meanCreditScore.toInt()}",
                                    sublabel = "300–850 synthetic scale",
                                    icon = Icons.Outlined.CreditScore,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMetricCard(
                                    label = "Elevated Class",
                                    value = Formatters.percent(summary.positiveRate, 1),
                                    sublabel = "${summary.trainRecords} train / ${summary.testRecords} test",
                                    icon = Icons.Outlined.Dataset,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Credit Score Distribution", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Simulated outcome frequency across credit score brackets.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StackedDistributionChart(bins = summary.creditScoreDistribution)
                            }
                        }
                    }

                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Loan-to-Income Ratio Distribution", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Higher requested principal relative to income correlates with higher simulated risk.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StackedDistributionChart(bins = summary.loanToIncomeDistribution)
                            }
                        }
                    }

                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Logistic Regression Weights (Top Features)", style = MaterialTheme.typography.titleMedium)
                                FeatureImportanceList(
                                    metrics = snapshot.logisticEvaluation.featureMetrics,
                                    barColor = fc.seriesLogReg
                                )
                            }
                        }
                    }

                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Decision Tree Feature Importance (Gini)", style = MaterialTheme.typography.titleMedium)
                                FeatureImportanceList(
                                    metrics = snapshot.decisionTreeEvaluation.featureMetrics,
                                    barColor = fc.seriesDecTree
                                )
                            }
                        }
                    }

                    if (assessments.isNotEmpty()) {
                        item {
                            val chronoScores = assessments.sortedBy { it.createdAtMillis }.map { it.riskScore }
                            val avgScore = chronoScores.average()
                            FintechCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Saved Assessment Score Trend", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "Avg ${"%.1f".format(avgScore)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Text(
                                        text = "Chronological illustrative risk index across ${chronoScores.size} persisted SQLite records.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    ScoreTrendLineChart(scores = chronoScores)
                                }
                            }
                        }
                    }

                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Missing Value Imputation Audit", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${summary.totalMissingCells} synthetic missing cells imputed automatically before splitting and scaling.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                summary.missingValueStats.forEach { stat ->
                                    MetricKeyValueRow(
                                        label = "${stat.columnName} (${stat.strategy})",
                                        value = "${stat.missingCount} → ${stat.imputedValueLabel}"
                                    )
                                }
                            }
                        }
                    }

                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Employment & Property Composition", style = MaterialTheme.typography.titleMedium)
                                summary.employmentBreakdown.entries.sortedByDescending { it.value }.forEach { (emp, count) ->
                                    MetricKeyValueRow(
                                        label = emp.displayName,
                                        value = "$count (${Formatters.percent(count.toDouble() / summary.totalRecords, 1)})"
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                summary.propertyBreakdown.entries.sortedByDescending { it.value }.forEach { (prop, count) ->
                                    MetricKeyValueRow(
                                        label = prop.displayName,
                                        value = "$count (${Formatters.percent(count.toDouble() / summary.totalRecords, 1)})"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
