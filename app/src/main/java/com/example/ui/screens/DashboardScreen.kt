package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ModelTraining
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AssessmentEntity
import com.example.ml.ModelType
import com.example.ml.PipelineSnapshot
import com.example.ml.RiskBand
import com.example.ui.components.EducationalBanner
import com.example.ui.components.FintechCard
import com.example.ui.components.GroupedMetricBarChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.RiskBandBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoanWiseTokens
import com.example.ui.viewmodel.PipelineUiState
import com.example.util.Formatters

@Composable
fun DashboardScreen(
    pipelineState: PipelineUiState,
    assessments: List<AssessmentEntity>,
    onStartAssessment: () -> Unit,
    onOpenModels: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenReports: () -> Unit,
    onSelectAssessment: (AssessmentEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HeroOverviewBanner(
                    pipelineState = pipelineState,
                    onStartAssessment = onStartAssessment,
                    onOpenModels = onOpenModels
                )
            }

            item {
                EducationalBanner(
                    detail = "Demonstration models use synthetic data. Scores are illustrative and never represent real loan approval or rejection decisions."
                )
            }

            when (pipelineState) {
                is PipelineUiState.Training -> {
                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Column {
                                    Text("Training ML Classifiers", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Preparing synthetic records, imputing missing values, and evaluating Logistic Regression & Decision Tree...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                is PipelineUiState.Error -> {
                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Pipeline Initialization Error", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                                Text(pipelineState.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                is PipelineUiState.Ready -> {
                    val snapshot = pipelineState.snapshot
                    val bestEval = if (snapshot.logisticEvaluation.rocAuc >= snapshot.decisionTreeEvaluation.rocAuc) {
                        snapshot.logisticEvaluation
                    } else {
                        snapshot.decisionTreeEvaluation
                    }

                    item {
                        DashboardKpiGrid(
                            snapshot = snapshot,
                            bestModelName = bestEval.modelType.shortName,
                            bestAuc = bestEval.rocAuc,
                            bestAccuracy = bestEval.accuracy,
                            savedCount = assessments.size
                        )
                    }

                    item {
                        SectionHeader(
                            title = "Model Benchmark",
                            subtitle = "Held-out test evaluation (${snapshot.datasetSummary.testRecords} records)",
                            actionLabel = "Compare",
                            onAction = onOpenModels
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                GroupedMetricBarChart(
                                    logistic = snapshot.logisticEvaluation,
                                    decisionTree = snapshot.decisionTreeEvaluation
                                )
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Quick Actions", subtitle = "Explore every LoanWise AI module")
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                label = "Analytics",
                                icon = Icons.Outlined.Analytics,
                                onClick = onOpenAnalytics,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_quick_analytics")
                            )
                            QuickActionTile(
                                label = "Models",
                                icon = Icons.Outlined.ModelTraining,
                                onClick = onOpenModels,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_quick_models")
                            )
                            QuickActionTile(
                                label = "CSV Export",
                                icon = Icons.Outlined.Download,
                                onClick = onOpenReports,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_quick_reports")
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Recent Assessments",
                    subtitle = if (assessments.isEmpty()) "No local SQLite runs recorded yet" else "${assessments.size} saved locally on device",
                    actionLabel = if (assessments.isNotEmpty()) "View All" else null,
                    onAction = if (assessments.isNotEmpty()) onOpenHistory else null
                )
            }

            if (assessments.isEmpty()) {
                item {
                    FintechCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onStartAssessment
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Run Your First Demonstration", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Enter a fictional applicant profile to generate a real ML risk score and store it in SQLite.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(assessments.take(3), key = { it.id }) { entity ->
                    RecentAssessmentRow(
                        entity = entity,
                        onClick = { onSelectAssessment(entity) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroOverviewBanner(
    pipelineState: PipelineUiState,
    onStartAssessment: () -> Unit,
    onOpenModels: () -> Unit
) {
    val statusText = when (pipelineState) {
        is PipelineUiState.Ready -> "Trained · ${pipelineState.snapshot.datasetSummary.totalRecords} Synthetic Records"
        is PipelineUiState.Training -> "Training Models..."
        is PipelineUiState.Error -> "Needs Attention"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LoanWiseTokens.fintechColors.heroOverlay)
    ) {
        val previewPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_dashboard_hero_1798349085599)
        } else {
            null
        }
        AsyncImage(
            model = R.drawable.img_dashboard_hero_1798349085599,
            contentDescription = stringResource(R.string.cd_hero_banner),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xEB0B1F3A),
                        0.65f to Color(0xB80B1F3A),
                        1.0f to Color(0x450B1F3A)
                    )
                )
        )
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = Color(0x3314B8A6)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = Color(0xFF5EEAD4),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE6FFFA)
                    )
                }
            }
            Text(
                text = "LoanWise AI",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )
            Text(
                text = "Intelligent loan risk analysis powered by real Logistic Regression & Decision Tree inference on educational synthetic data.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD5E1F0),
                modifier = Modifier.fillMaxWidth(0.92f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onStartAssessment,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0D9488),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dashboard_start_assessment_button")
                ) {
                    Text("New Assessment", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
                OutlinedButton(
                    onClick = onOpenModels,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66FFFFFF)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dashboard_compare_models_button")
                ) {
                    Text("Compare Models", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiGrid(
    snapshot: PipelineSnapshot,
    bestModelName: String,
    bestAuc: Double,
    bestAccuracy: Double,
    savedCount: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiMetricCard(
                label = "Demo Records",
                value = "${snapshot.datasetSummary.totalRecords}",
                sublabel = "${snapshot.datasetSummary.totalMissingCells} imputed cells",
                icon = Icons.Outlined.Dataset,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                label = "Best ROC-AUC",
                value = Formatters.metric(bestAuc, 3),
                sublabel = "$bestModelName on test set",
                icon = Icons.Outlined.ModelTraining,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiMetricCard(
                label = "Top Accuracy",
                value = Formatters.percent(bestAccuracy, 1),
                sublabel = "Stratified ${Formatters.percent(snapshot.config.testSplitRatio, 0)} split",
                icon = Icons.Outlined.Analytics,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                label = "Saved Runs",
                value = "$savedCount",
                sublabel = "SQLite persistent log",
                icon = Icons.Outlined.Assessment,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FintechCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RecentAssessmentRow(
    entity: AssessmentEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val model = ModelType.fromNameOrDefault(entity.modelType)
    val band = RiskBand.fromProbability(entity.riskProbability)

    FintechCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("assessment_row_${entity.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${entity.riskScore}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = entity.applicantLabel,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${model.shortName} · ${Formatters.currencyCompact(entity.requestedLoanAmount)} · ${Formatters.dateShort(entity.createdAtMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            RiskBandBadge(riskBand = band, compact = true)
        }
    }
}
