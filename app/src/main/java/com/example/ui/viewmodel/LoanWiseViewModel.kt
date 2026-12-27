package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AssessmentEntity
import com.example.data.AssessmentRepository
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import com.example.ml.ApplicantInput
import com.example.ml.EmploymentType
import com.example.ml.FeatureContribution
import com.example.ml.MlPipelineEngine
import com.example.ml.ModelType
import com.example.ml.PipelineSnapshot
import com.example.ml.PredictionResult
import com.example.ml.PropertyOwnership
import com.example.ml.RiskBand
import com.example.ml.TrainingConfig
import com.example.util.CsvExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ApplicantFormState(
    val applicantLabel: String = "",
    val annualIncome: String = "78000",
    val requestedLoanAmount: String = "22000",
    val loanTermMonths: String = "48",
    val creditHistoryScore: String = "710",
    val existingMonthlyDebt: String = "650",
    val employmentType: EmploymentType = EmploymentType.SALARIED,
    val propertyOwnership: PropertyOwnership = PropertyOwnership.MORTGAGE,
    val selectedModel: ModelType = ModelType.LOGISTIC_REGRESSION,
    val errors: Map<String, String> = emptyMap(),
    val isSubmitting: Boolean = false
)

data class ActiveAssessmentDetail(
    val recordId: Long?,
    val createdAtMillis: Long,
    val input: ApplicantInput,
    val prediction: PredictionResult
)

sealed interface PipelineUiState {
    data object Training : PipelineUiState
    data class Ready(val snapshot: PipelineSnapshot) : PipelineUiState
    data class Error(val message: String) : PipelineUiState
}

enum class DemoPreset(
    val label: String,
    val annualIncome: String,
    val requestedLoanAmount: String,
    val loanTermMonths: String,
    val creditScore: String,
    val monthlyDebt: String,
    val employment: EmploymentType,
    val property: PropertyOwnership
) {
    LOW_RISK(
        label = "Prime Salaried (Fictional)",
        annualIncome = "112000",
        requestedLoanAmount = "18000",
        loanTermMonths = "36",
        creditScore = "775",
        monthlyDebt = "480",
        employment = EmploymentType.SALARIED,
        property = PropertyOwnership.OWNED
    ),
    MODERATE(
        label = "Self-Employed (Fictional)",
        annualIncome = "68000",
        requestedLoanAmount = "28000",
        loanTermMonths = "60",
        creditScore = "655",
        monthlyDebt = "920",
        employment = EmploymentType.SELF_EMPLOYED,
        property = PropertyOwnership.MORTGAGE
    ),
    ELEVATED(
        label = "High Leverage (Fictional)",
        annualIncome = "42000",
        requestedLoanAmount = "34000",
        loanTermMonths = "72",
        creditScore = "545",
        monthlyDebt = "1350",
        employment = EmploymentType.CONTRACT,
        property = PropertyOwnership.RENT
    )
}

class LoanWiseViewModel(
    private val mlEngine: MlPipelineEngine,
    private val assessmentRepository: AssessmentRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _pipelineState = MutableStateFlow<PipelineUiState>(PipelineUiState.Training)
    val pipelineState: StateFlow<PipelineUiState> = _pipelineState.asStateFlow()

    private val _formState = MutableStateFlow(ApplicantFormState())
    val formState: StateFlow<ApplicantFormState> = _formState.asStateFlow()

    private val _activeAssessment = MutableStateFlow<ActiveAssessmentDetail?>(null)
    val activeAssessment: StateFlow<ActiveAssessmentDetail?> = _activeAssessment.asStateFlow()

    private val _isRetraining = MutableStateFlow(false)
    val isRetraining: StateFlow<Boolean> = _isRetraining.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val assessments: StateFlow<List<AssessmentEntity>> = assessmentRepository.allAssessments
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    init {
        viewModelScope.launch {
            val initialPrefs = preferencesRepository.preferences.first()
            _formState.update { it.copy(selectedModel = initialPrefs.defaultModel) }
            runTraining(initialPrefs.toTrainingConfig(), announce = false)
        }
    }

    fun retrainModels(
        datasetSize: Int,
        testSplitRatio: Double,
        dtMaxDepth: Int,
        lrL2Penalty: Double
    ) {
        viewModelScope.launch {
            _isRetraining.value = true
            preferencesRepository.updateTrainingConfig(
                datasetSize = datasetSize,
                testSplitRatio = testSplitRatio,
                dtMaxDepth = dtMaxDepth,
                lrL2Penalty = lrL2Penalty
            )
            runTraining(
                TrainingConfig(
                    datasetSize = datasetSize,
                    testSplitRatio = testSplitRatio,
                    dtMaxDepth = dtMaxDepth,
                    lrL2Penalty = lrL2Penalty
                ),
                announce = true
            )
            _isRetraining.value = false
        }
    }

    private suspend fun runTraining(config: TrainingConfig, announce: Boolean) {
        runCatching {
            withContext(Dispatchers.Default) {
                mlEngine.trainAndEvaluate(config)
            }
        }.onSuccess { snapshot ->
            _pipelineState.value = PipelineUiState.Ready(snapshot)
            if (announce) {
                _snackbarEvents.emit("Models retrained on ${snapshot.datasetSummary.totalRecords} synthetic records.")
            }
        }.onFailure { err ->
            _pipelineState.value = PipelineUiState.Error(err.message ?: "Model training failed.")
            if (announce) {
                _snackbarEvents.emit("Training error: ${err.message ?: "Unexpected failure"}")
            }
        }
    }

    fun updateApplicantLabel(v: String) = _formState.update {
        it.copy(applicantLabel = v, errors = it.errors - "applicantLabel")
    }

    fun updateAnnualIncome(v: String) = _formState.update {
        it.copy(annualIncome = v.filter { ch -> ch.isDigit() || ch == '.' }, errors = it.errors - "annualIncome")
    }

    fun updateLoanAmount(v: String) = _formState.update {
        it.copy(requestedLoanAmount = v.filter { ch -> ch.isDigit() || ch == '.' }, errors = it.errors - "requestedLoanAmount")
    }

    fun updateLoanTerm(v: String) = _formState.update {
        it.copy(loanTermMonths = v.filter { ch -> ch.isDigit() }, errors = it.errors - "loanTermMonths")
    }

    fun updateCreditScore(v: String) = _formState.update {
        it.copy(creditHistoryScore = v.filter { ch -> ch.isDigit() }, errors = it.errors - "creditHistoryScore")
    }

    fun updateMonthlyDebt(v: String) = _formState.update {
        it.copy(existingMonthlyDebt = v.filter { ch -> ch.isDigit() || ch == '.' }, errors = it.errors - "existingMonthlyDebt")
    }

    fun updateEmploymentType(v: EmploymentType) = _formState.update { it.copy(employmentType = v) }

    fun updatePropertyOwnership(v: PropertyOwnership) = _formState.update { it.copy(propertyOwnership = v) }

    fun updateSelectedModel(v: ModelType) = _formState.update { it.copy(selectedModel = v) }

    fun applyPreset(preset: DemoPreset) {
        _formState.update {
            it.copy(
                applicantLabel = preset.label,
                annualIncome = preset.annualIncome,
                requestedLoanAmount = preset.requestedLoanAmount,
                loanTermMonths = preset.loanTermMonths,
                creditHistoryScore = preset.creditScore,
                existingMonthlyDebt = preset.monthlyDebt,
                employmentType = preset.employment,
                propertyOwnership = preset.property,
                errors = emptyMap()
            )
        }
        _snackbarEvents.tryEmit("Loaded fictional preset: ${preset.label}")
    }

    fun clearForm() {
        _formState.update {
            ApplicantFormState(selectedModel = it.selectedModel)
        }
    }

    fun submitAssessment(onResultReady: () -> Unit) {
        val form = _formState.value
        val errors = validateForm(form)
        if (errors.isNotEmpty()) {
            _formState.update { it.copy(errors = errors) }
            _snackbarEvents.tryEmit("Please correct the highlighted applicant fields.")
            return
        }

        val input = ApplicantInput(
            applicantLabel = form.applicantLabel.trim().ifBlank { "Demo Profile ${System.currentTimeMillis() % 1000}" },
            annualIncome = form.annualIncome.toDouble(),
            requestedLoanAmount = form.requestedLoanAmount.toDouble(),
            loanTermMonths = form.loanTermMonths.toInt(),
            creditHistoryScore = form.creditHistoryScore.toDouble(),
            existingMonthlyDebt = form.existingMonthlyDebt.toDouble(),
            employmentType = form.employmentType,
            propertyOwnership = form.propertyOwnership
        )

        viewModelScope.launch {
            _formState.update { it.copy(isSubmitting = true) }
            runCatching {
                val prediction = withContext(Dispatchers.Default) {
                    mlEngine.predict(input, form.selectedModel)
                }
                val saved = assessmentRepository.savePrediction(input, prediction)
                ActiveAssessmentDetail(
                    recordId = saved.id,
                    createdAtMillis = saved.createdAtMillis,
                    input = input,
                    prediction = prediction
                )
            }.onSuccess { detail ->
                _activeAssessment.value = detail
                _formState.update { it.copy(isSubmitting = false) }
                _snackbarEvents.emit("Risk analysis saved to SQLite history.")
                onResultReady()
            }.onFailure { err ->
                _formState.update { it.copy(isSubmitting = false) }
                _snackbarEvents.emit("Analysis failed: ${err.message ?: "Unexpected error"}")
            }
        }
    }

    fun switchResultModel(targetModel: ModelType) {
        val current = _activeAssessment.value ?: return
        viewModelScope.launch {
            val prediction = withContext(Dispatchers.Default) {
                mlEngine.predict(current.input, targetModel)
            }
            _activeAssessment.value = current.copy(prediction = prediction)
        }
    }

    fun openSavedAssessment(entity: AssessmentEntity) {
        val emp = EmploymentType.fromNameOrDefault(entity.employmentType)
        val prop = PropertyOwnership.fromNameOrDefault(entity.propertyOwnership)
        val model = ModelType.fromNameOrDefault(entity.modelType)
        val altModel = ModelType.fromNameOrDefault(entity.alternateModelType)

        val contributions = entity.topFactorsSerialized
            .split(";;")
            .filter { it.isNotBlank() }
            .mapNotNull { chunk ->
                val parts = chunk.split("|")
                if (parts.size >= 4) {
                    FeatureContribution(
                        featureName = parts[0],
                        contribution = parts[1].toDoubleOrNull() ?: 0.0,
                        inputValueLabel = parts[2],
                        directionLabel = parts[3]
                    )
                } else null
            }

        val path = entity.decisionPathSerialized
            .split(";;")
            .filter { it.isNotBlank() }

        val input = ApplicantInput(
            applicantLabel = entity.applicantLabel,
            annualIncome = entity.annualIncome,
            requestedLoanAmount = entity.requestedLoanAmount,
            loanTermMonths = entity.loanTermMonths,
            creditHistoryScore = entity.creditHistoryScore,
            existingMonthlyDebt = entity.existingMonthlyDebt,
            employmentType = emp,
            propertyOwnership = prop
        )

        val prediction = PredictionResult(
            modelType = model,
            riskProbability = entity.riskProbability,
            riskScore = entity.riskScore,
            riskBand = RiskBand.fromProbability(entity.riskProbability),
            debtToIncomeRatio = entity.debtToIncomeRatio,
            loanToIncomeRatio = entity.loanToIncomeRatio,
            estimatedMonthlyPayment = entity.estimatedMonthlyPayment,
            contributions = contributions,
            decisionPath = path,
            explanationSummary = entity.explanationSummary,
            limitations = listOf(
                "Trained exclusively on a synthetic demonstration dataset generated mathematically for educational illustration.",
                "Does not account for verified income documents, payment delinquencies, collateral appraisals, macroeconomic trends, or local lending regulations.",
                "Outputs represent relative simulated risk scores and must never be treated as a real loan approval, rejection, or credit underwriting decision.",
                "No fairness auditing, disparate impact testing, or regulatory compliance certification has been performed on this model."
            ),
            alternateModelProbability = entity.alternateProbability,
            alternateModelType = altModel
        )

        _activeAssessment.value = ActiveAssessmentDetail(
            recordId = entity.id,
            createdAtMillis = entity.createdAtMillis,
            input = input,
            prediction = prediction
        )
    }

    fun deleteAssessment(id: Long) {
        viewModelScope.launch {
            assessmentRepository.deleteById(id)
            if (_activeAssessment.value?.recordId == id) {
                _activeAssessment.value = null
            }
            _snackbarEvents.emit("Assessment removed from local history.")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            assessmentRepository.clearAll()
            _activeAssessment.value = null
            _snackbarEvents.emit("All saved assessments cleared.")
        }
    }

    fun setDefaultModel(modelType: ModelType) {
        viewModelScope.launch {
            preferencesRepository.setDefaultModel(modelType)
            _formState.update { it.copy(selectedModel = modelType) }
            _snackbarEvents.emit("Default classifier set to ${modelType.displayName}.")
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDarkMode(enabled)
        }
    }

    fun resetSettingsAndRetrain() {
        viewModelScope.launch {
            preferencesRepository.resetDefaults()
            _formState.update { it.copy(selectedModel = ModelType.LOGISTIC_REGRESSION) }
            runTraining(TrainingConfig(), announce = true)
        }
    }

    fun notifyMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun buildAssessmentsCsv(): String = CsvExporter.buildAssessmentsCsv(assessments.value)

    fun buildDatasetCsv(): String {
        val state = _pipelineState.value
        return if (state is PipelineUiState.Ready) {
            CsvExporter.buildSyntheticDatasetCsv(state.snapshot.rawRecords)
        } else {
            ""
        }
    }

    private fun validateForm(form: ApplicantFormState): Map<String, String> {
        val errs = LinkedHashMap<String, String>()

        val income = form.annualIncome.toDoubleOrNull()
        when {
            form.annualIncome.isBlank() -> errs["annualIncome"] = "Annual income is required."
            income == null || income <= 0.0 -> errs["annualIncome"] = "Enter a valid positive income amount."
            income < 5_000.0 || income > 2_000_000.0 -> errs["annualIncome"] = "Enter an amount between \$5,000 and \$2,000,000."
        }

        val loan = form.requestedLoanAmount.toDoubleOrNull()
        when {
            form.requestedLoanAmount.isBlank() -> errs["requestedLoanAmount"] = "Requested loan amount is required."
            loan == null || loan <= 0.0 -> errs["requestedLoanAmount"] = "Enter a valid positive loan amount."
            loan < 500.0 || loan > 500_000.0 -> errs["requestedLoanAmount"] = "Enter an amount between \$500 and \$500,000."
        }

        val term = form.loanTermMonths.toIntOrNull()
        when {
            form.loanTermMonths.isBlank() -> errs["loanTermMonths"] = "Loan term is required."
            term == null || term < 6 || term > 360 -> errs["loanTermMonths"] = "Term must be between 6 and 360 months."
        }

        val credit = form.creditHistoryScore.toDoubleOrNull()
        when {
            form.creditHistoryScore.isBlank() -> errs["creditHistoryScore"] = "Credit history score is required."
            credit == null || credit < 300.0 || credit > 850.0 -> errs["creditHistoryScore"] = "Score must be between 300 and 850."
        }

        val debt = form.existingMonthlyDebt.toDoubleOrNull()
        when {
            form.existingMonthlyDebt.isBlank() -> errs["existingMonthlyDebt"] = "Existing monthly debt is required (enter 0 if none)."
            debt == null || debt < 0.0 || debt > 50_000.0 -> errs["existingMonthlyDebt"] = "Enter a value between \$0 and \$50,000."
        }

        return errs
    }

    class Factory(
        private val mlEngine: MlPipelineEngine,
        private val assessmentRepository: AssessmentRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoanWiseViewModel(mlEngine, assessmentRepository, preferencesRepository) as T
        }
    }
}
