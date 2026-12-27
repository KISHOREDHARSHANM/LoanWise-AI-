package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AssessmentEntity
import com.example.ui.components.EducationalBanner
import com.example.ui.components.FintechCard
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.PipelineUiState
import com.example.util.CsvExporter
import com.example.util.Formatters

@Composable
fun ReportsScreen(
    assessments: List<AssessmentEntity>,
    pipelineState: PipelineUiState,
    buildAssessmentsCsv: () -> String,
    buildDatasetCsv: () -> String,
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var pendingCsvContent by remember { mutableStateOf("") }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null && pendingCsvContent.isNotEmpty()) {
            CsvExporter.writeToUri(context, uri, pendingCsvContent)
                .onSuccess { onNotify("CSV report saved successfully.") }
                .onFailure { onNotify("Could not save CSV: ${it.message}") }
        }
    }

    val assessmentCsvPreview = remember(assessments) {
        buildAssessmentsCsv().lines().take(6).joinToString("\n")
    }
    val datasetRecordCount = (pipelineState as? PipelineUiState.Ready)?.snapshot?.rawRecords?.size ?: 0
    val datasetCsvPreview = remember(pipelineState) {
        buildDatasetCsv().lines().take(6).joinToString("\n")
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Reports & CSV Export", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Export RFC-4180 CSV reports using Android's zero-permission file picker or share sheet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                EducationalBanner(
                    text = "Includes Educational Disclaimers",
                    detail = "Every exported assessment row explicitly flags synthetic model outputs so reports cannot be mistaken for real lending decisions."
                )
            }

            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Assessment History Report", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${assessments.size} saved SQLite rows · 19 analytical columns",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        MetricKeyValueRow("Records Ready", "${assessments.size}")
                        MetricKeyValueRow("Format", "UTF-8 CSV (RFC 4180)", monoValue = false)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val csv = buildAssessmentsCsv()
                                    pendingCsvContent = csv
                                    val name = "loanwise_assessments_${Formatters.fileTimestamp(System.currentTimeMillis())}.csv"
                                    createDocumentLauncher.launch(name)
                                },
                                enabled = assessments.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_assessments_save_button")
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save CSV")
                            }
                            OutlinedButton(
                                onClick = {
                                    val csv = buildAssessmentsCsv()
                                    val name = "loanwise_assessments_${Formatters.fileTimestamp(System.currentTimeMillis())}.csv"
                                    CsvExporter.shareCsv(context, name, csv, "LoanWise AI Assessment Report")
                                        .onFailure { onNotify("Share failed: ${it.message}") }
                                },
                                enabled = assessments.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_assessments_share_button")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share")
                            }
                        }

                        if (assessments.isNotEmpty()) {
                            CsvPreviewBox(preview = assessmentCsvPreview)
                        } else {
                            Text(
                                text = "Run at least one assessment to enable history CSV export.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Dataset, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Synthetic Demonstration Dataset", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "$datasetRecordCount raw synthetic rows (including blank cells for imputation)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val csv = buildDatasetCsv()
                                    pendingCsvContent = csv
                                    val name = "loanwise_synthetic_dataset_${Formatters.fileTimestamp(System.currentTimeMillis())}.csv"
                                    createDocumentLauncher.launch(name)
                                },
                                enabled = datasetRecordCount > 0,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_dataset_save_button")
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save CSV")
                            }
                            OutlinedButton(
                                onClick = {
                                    val csv = buildDatasetCsv()
                                    val name = "loanwise_synthetic_dataset_${Formatters.fileTimestamp(System.currentTimeMillis())}.csv"
                                    CsvExporter.shareCsv(context, name, csv, "LoanWise AI Synthetic Dataset")
                                        .onFailure { onNotify("Share failed: ${it.message}") }
                                },
                                enabled = datasetRecordCount > 0,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_dataset_share_button")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share")
                            }
                        }

                        if (datasetCsvPreview.isNotBlank()) {
                            CsvPreviewBox(preview = datasetCsvPreview)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CsvPreviewBox(preview: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Preview (first 6 lines)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Text(
                text = preview,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
