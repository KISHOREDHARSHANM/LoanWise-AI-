package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AssessmentEntity
import com.example.ml.ModelType
import com.example.ml.RiskBand
import com.example.ui.components.EmptyHistoryCard
import com.example.ui.components.FintechCard
import com.example.ui.components.RiskBandBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.Formatters

@Composable
fun HistoryScreen(
    assessments: List<AssessmentEntity>,
    onSelectAssessment: (AssessmentEntity) -> Unit,
    onDeleteAssessment: (Long) -> Unit,
    onClearAll: () -> Unit,
    onStartAssessment: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var modelFilter by remember { mutableStateOf<ModelType?>(null) }
    var bandFilter by remember { mutableStateOf<RiskBand?>(null) }
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filtered by remember(assessments, query, modelFilter, bandFilter) {
        derivedStateOf {
            assessments.filter { entity ->
                val matchesQuery = query.isBlank() ||
                    entity.applicantLabel.contains(query, ignoreCase = true) ||
                    entity.employmentType.contains(query, ignoreCase = true) ||
                    entity.propertyOwnership.contains(query, ignoreCase = true)
                val matchesModel = modelFilter == null || entity.modelType == modelFilter!!.name
                val matchesBand = bandFilter == null || RiskBand.fromProbability(entity.riskProbability) == bandFilter
                matchesQuery && matchesModel && matchesBand
            }
        }
    }

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Delete Assessment?") },
            text = { Text("This record will be permanently removed from the local SQLite database.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteId?.let(onDeleteAssessment)
                        pendingDeleteId = null
                    },
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text("Cancel") }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear All History?") },
            text = { Text("Remove all ${assessments.size} saved assessment records from local SQLite storage?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                        showClearDialog = false
                    },
                    modifier = Modifier.testTag("confirm_clear_all_button")
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Assessment History", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${assessments.size} persisted SQLite records",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (assessments.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("history_clear_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "Clear all history",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (assessments.isEmpty()) {
                item {
                    EmptyHistoryCard(
                        title = "No Saved Assessments Yet",
                        description = "Run a loan risk analysis with fictional applicant data. Every result persists locally in SQLite across app restarts.",
                        buttonLabel = "Run First Assessment",
                        onButtonClick = onStartAssessment
                    )
                }
            } else {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search profile label, employment, property...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = modelFilter == null,
                            onClick = { modelFilter = null },
                            label = { Text("All Models") },
                            modifier = Modifier.height(48.dp)
                        )
                        ModelType.entries.forEach { m ->
                            FilterChip(
                                selected = modelFilter == m,
                                onClick = { modelFilter = if (modelFilter == m) null else m },
                                label = { Text(m.shortName) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                        RiskBand.entries.forEach { b ->
                            FilterChip(
                                selected = bandFilter == b,
                                onClick = { bandFilter = if (bandFilter == b) null else b },
                                label = {
                                    Text(
                                        when (b) {
                                            RiskBand.LOW -> "Lower"
                                            RiskBand.MODERATE -> "Moderate"
                                            RiskBand.ELEVATED -> "Elevated"
                                        }
                                    )
                                },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        FintechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("No matching assessments", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Try clearing your search query or adjusting the active model/risk filters.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { entity ->
                        val model = ModelType.fromNameOrDefault(entity.modelType)
                        val band = RiskBand.fromProbability(entity.riskProbability)
                        FintechCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_card_${entity.id}"),
                            onClick = { onSelectAssessment(entity) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = entity.applicantLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        RiskBandBadge(riskBand = band, compact = true)
                                    }
                                    Text(
                                        text = "${model.displayName} · Score ${entity.riskScore}/100 · DTI ${Formatters.percent(entity.debtToIncomeRatio, 1)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Income ${Formatters.currencyCompact(entity.annualIncome)} · Loan ${Formatters.currencyCompact(entity.requestedLoanAmount)} · ${Formatters.dateTime(entity.createdAtMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeleteId = entity.id },
                                    modifier = Modifier.testTag("history_delete_${entity.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_record),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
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
