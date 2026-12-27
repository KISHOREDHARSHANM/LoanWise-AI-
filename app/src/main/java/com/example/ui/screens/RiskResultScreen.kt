package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ml.ModelType
import com.example.ui.components.EducationalBanner
import com.example.ui.components.EmptyHistoryCard
import com.example.ui.components.FintechCard
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.components.ModelPillSelector
import com.example.ui.components.RiskBandBadge
import com.example.ui.components.RiskGaugeArc
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoanWiseTokens
import com.example.ui.viewmodel.ActiveAssessmentDetail
import com.example.util.Formatters
import kotlin.math.abs

@Composable
fun RiskResultScreen(
    detail: ActiveAssessmentDetail?,
    onSwitchModel: (ModelType) -> Unit,
    onNewAssessment: () -> Unit,
    onOpenReports: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyHistoryCard(
                    title = "No Analysis Selected",
                    description = "Submit a fictional applicant profile or select a saved record from History to inspect its model explanation.",
                    buttonLabel = "Start Assessment",
                    onButtonClick = onNewAssessment
                )
            }
            return@Box
        }

        val pred = detail.prediction
        val input = detail.input
        val fc = LoanWiseTokens.fintechColors

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                EducationalBanner(
                    text = "Educational Model Output — Not a Lending Decision",
                    detail = stringResource(R.string.educational_disclaimer)
                )
            }

            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = input.applicantLabel,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Assessed ${Formatters.dateTime(detail.createdAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        RiskGaugeArc(score = pred.riskScore, riskBand = pred.riskBand)

                        RiskBandBadge(riskBand = pred.riskBand)

                        Text(
                            text = pred.riskBand.guidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        Text(
                            text = "Inspect Alternate Classifier Live",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ModelPillSelector(selected = pred.modelType, onSelect = onSwitchModel)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CompareArrows,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${pred.alternateModelType.displayName} estimated ${Formatters.percent(pred.alternateModelProbability, 1)} (${(pred.alternateModelProbability * 100).toInt()}/100) on this exact profile.",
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Explanation of Model Output", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = pred.explanationSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        MetricKeyValueRow("Selected Model", pred.modelType.displayName, monoValue = false)
                        MetricKeyValueRow("Simulated Probability", Formatters.percent(pred.riskProbability, 1))
                        MetricKeyValueRow("Estimated Monthly Payment", "${Formatters.currencyPrecise(pred.estimatedMonthlyPayment)}/mo")
                        MetricKeyValueRow("Debt-to-Income Ratio (DTI)", Formatters.percent(pred.debtToIncomeRatio, 1))
                        MetricKeyValueRow("Loan-to-Income Ratio (LTI)", "${"%.2f".format(pred.loanToIncomeRatio)}x")
                    }
                }
            }

            if (pred.contributions.isNotEmpty()) {
                item {
                    FintechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Key Factor Contributions (Log-Odds)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Positive values push the illustrative score upward; negative values offset risk.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val maxAbs = pred.contributions.maxOfOrNull { abs(it.contribution) }?.coerceAtLeast(0.05) ?: 1.0
                            pred.contributions.forEach { factor ->
                                val barColor = if (factor.contribution >= 0) fc.riskElevated else fc.riskLow
                                val frac = (abs(factor.contribution) / maxAbs).toFloat().coerceIn(0.04f, 1f)
                                val sign = if (factor.contribution >= 0) "+" else ""
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${factor.featureName} (${factor.inputValueLabel})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "$sign${"%.2f".format(factor.contribution)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = barColor
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac)
                                                .height(7.dp)
                                                .background(barColor, RoundedCornerShape(4.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (pred.decisionPath.isNotEmpty()) {
                item {
                    FintechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Decision Tree Rule Path",
                                style = MaterialTheme.typography.titleMedium
                            )
                            pred.decisionPath.forEach { step ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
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
                        Text("Applicant Inputs Summary", style = MaterialTheme.typography.titleMedium)
                        MetricKeyValueRow("Annual Income", Formatters.currency(input.annualIncome))
                        MetricKeyValueRow("Requested Loan", Formatters.currency(input.requestedLoanAmount))
                        MetricKeyValueRow("Loan Term", "${input.loanTermMonths} months")
                        MetricKeyValueRow("Credit History Score", "${input.creditHistoryScore.toInt()}")
                        MetricKeyValueRow("Existing Monthly Debt", Formatters.currency(input.existingMonthlyDebt))
                        MetricKeyValueRow("Employment Type", input.employmentType.displayName, monoValue = false)
                        MetricKeyValueRow("Property Ownership", input.propertyOwnership.displayName, monoValue = false)
                    }
                }
            }

            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = fc.riskModerate,
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Model Limitations & Responsible Use", style = MaterialTheme.typography.titleMedium)
                        }
                        pred.limitations.forEach { limit ->
                            Text(
                                text = "• $limit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenReports,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("result_export_csv_button")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                    Button(
                        onClick = onNewAssessment,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("result_new_assessment_button")
                    ) {
                        Text("Analyze Another Profile")
                    }
                }
            }
        }
    }
}
