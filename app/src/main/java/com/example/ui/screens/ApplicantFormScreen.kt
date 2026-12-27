package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CreditScore
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ml.EmploymentType
import com.example.ml.PropertyOwnership
import com.example.ui.components.EducationalBanner
import com.example.ui.components.FintechCard
import com.example.ui.components.ModelPillSelector
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.ApplicantFormState
import com.example.ui.viewmodel.DemoPreset
import com.example.util.Formatters
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplicantFormScreen(
    state: ApplicantFormState,
    onLabelChange: (String) -> Unit,
    onIncomeChange: (String) -> Unit,
    onLoanAmountChange: (String) -> Unit,
    onLoanTermChange: (String) -> Unit,
    onCreditScoreChange: (String) -> Unit,
    onMonthlyDebtChange: (String) -> Unit,
    onEmploymentChange: (EmploymentType) -> Unit,
    onPropertyChange: (PropertyOwnership) -> Unit,
    onModelChange: (com.example.ml.ModelType) -> Unit,
    onApplyPreset: (DemoPreset) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Derived live financial ratios preview
    val liveRatios = remember(state.annualIncome, state.requestedLoanAmount, state.loanTermMonths, state.existingMonthlyDebt) {
        val inc = state.annualIncome.toDoubleOrNull()
        val loan = state.requestedLoanAmount.toDoubleOrNull()
        val term = state.loanTermMonths.toIntOrNull()
        val debt = state.existingMonthlyDebt.toDoubleOrNull() ?: 0.0
        if (inc != null && inc > 0 && loan != null && loan > 0 && term != null && term >= 1) {
            val r = 0.075 / 12.0
            val factor = (1.0 + r).pow(term.toDouble())
            val estPay = loan * (r * factor) / (factor - 1.0)
            val dti = (debt + estPay) / (inc / 12.0)
            val lti = loan / inc
            Triple(estPay, dti, lti)
        } else null
    }

    var empExpanded by remember { mutableStateOf(false) }
    var propExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Applicant Information",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Enter fictional applicant details to run real on-device ML risk analysis.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                EducationalBanner(
                    text = "Use Fictional Data Only",
                    detail = "Do not enter real personal or sensitive banking information."
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick Fictional Presets",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DemoPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = state.applicantLabel == preset.label,
                                onClick = { onApplyPreset(preset) },
                                label = { Text(preset.label.replace(" (Fictional)", "")) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("preset_chip_${preset.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Classifier Selection", style = MaterialTheme.typography.titleMedium)
                        ModelPillSelector(selected = state.selectedModel, onSelect = onModelChange)
                        Text(
                            text = state.selectedModel.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                FintechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Financial & Credit Profile", style = MaterialTheme.typography.titleMedium)

                        OutlinedTextField(
                            value = state.applicantLabel,
                            onValueChange = onLabelChange,
                            label = { Text("Profile Reference Label (Optional)") },
                            supportingText = { Text("Fictional name or scenario label for saved history.") },
                            leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_applicant_label")
                        )

                        OutlinedTextField(
                            value = state.annualIncome,
                            onValueChange = onIncomeChange,
                            label = { Text("Annual Income (USD) *") },
                            supportingText = {
                                Text(state.errors["annualIncome"] ?: "Gross yearly income before taxes (\$5,000 – \$2,000,000).")
                            },
                            isError = state.errors.containsKey("annualIncome"),
                            leadingIcon = { Icon(Icons.Outlined.Payments, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_annual_income")
                        )

                        OutlinedTextField(
                            value = state.requestedLoanAmount,
                            onValueChange = onLoanAmountChange,
                            label = { Text("Requested Loan Amount (USD) *") },
                            supportingText = {
                                Text(state.errors["requestedLoanAmount"] ?: "Principal amount requested (\$500 – \$500,000).")
                            },
                            isError = state.errors.containsKey("requestedLoanAmount"),
                            leadingIcon = { Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_loan_amount")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.loanTermMonths,
                                onValueChange = onLoanTermChange,
                                label = { Text("Term (Months) *") },
                                supportingText = {
                                    Text(state.errors["loanTermMonths"] ?: "6–360 mo")
                                },
                                isError = state.errors.containsKey("loanTermMonths"),
                                leadingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_loan_term")
                            )

                            OutlinedTextField(
                                value = state.creditHistoryScore,
                                onValueChange = onCreditScoreChange,
                                label = { Text("Credit Score *") },
                                supportingText = {
                                    Text(state.errors["creditHistoryScore"] ?: "300–850")
                                },
                                isError = state.errors.containsKey("creditHistoryScore"),
                                leadingIcon = { Icon(Icons.Outlined.CreditScore, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_credit_score")
                            )
                        }

                        OutlinedTextField(
                            value = state.existingMonthlyDebt,
                            onValueChange = onMonthlyDebtChange,
                            label = { Text("Existing Monthly Debt (USD) *") },
                            supportingText = {
                                Text(state.errors["existingMonthlyDebt"] ?: "Total monthly obligations (rent, cards, loans). Enter 0 if none.")
                            },
                            isError = state.errors.containsKey("existingMonthlyDebt"),
                            leadingIcon = { Icon(Icons.Outlined.Payments, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_monthly_debt")
                        )

                        // Employment Type Dropdown
                        ExposedDropdownMenuBox(
                            expanded = empExpanded,
                            onExpandedChange = { empExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = state.employmentType.displayName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Employment Type *") },
                                leadingIcon = { Icon(Icons.Outlined.WorkOutline, contentDescription = null) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = empExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("dropdown_employment_type")
                            )
                            ExposedDropdownMenu(
                                expanded = empExpanded,
                                onDismissRequest = { empExpanded = false }
                            ) {
                                EmploymentType.entries.forEach { emp ->
                                    DropdownMenuItem(
                                        text = { Text(emp.displayName) },
                                        onClick = {
                                            onEmploymentChange(emp)
                                            empExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Property Ownership Dropdown
                        ExposedDropdownMenuBox(
                            expanded = propExpanded,
                            onExpandedChange = { propExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = state.propertyOwnership.displayName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Property Ownership *") },
                                leadingIcon = { Icon(Icons.Outlined.HomeWork, contentDescription = null) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = propExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("dropdown_property_ownership")
                            )
                            ExposedDropdownMenu(
                                expanded = propExpanded,
                                onDismissRequest = { propExpanded = false }
                            ) {
                                PropertyOwnership.entries.forEach { prop ->
                                    DropdownMenuItem(
                                        text = { Text(prop.displayName) },
                                        onClick = {
                                            onPropertyChange(prop)
                                            propExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (liveRatios != null) {
                val (estPay, dti, lti) = liveRatios
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LiveRatioPill("Est. Payment", "${Formatters.currency(estPay)}/mo")
                            LiveRatioPill("Projected DTI", Formatters.percent(dti, 1))
                            LiveRatioPill("Loan / Income", "${"%.2f".format(lti)}x")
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
                        onClick = onClear,
                        shape = RoundedCornerShape(12.dp),
                        enabled = !state.isSubmitting,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("form_clear_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset")
                    }
                    Button(
                        onClick = onSubmit,
                        shape = RoundedCornerShape(12.dp),
                        enabled = !state.isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("form_submit_button")
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Running ML Inference...")
                        } else {
                            Text("Analyze Loan Risk")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveRatioPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
