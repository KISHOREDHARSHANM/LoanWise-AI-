package com.example.data

import com.example.ml.ApplicantInput
import com.example.ml.PredictionResult
import kotlinx.coroutines.flow.Flow

class AssessmentRepository(private val dao: AssessmentDao) {

    val allAssessments: Flow<List<AssessmentEntity>> = dao.observeAllAssessments()

    suspend fun savePrediction(
        input: ApplicantInput,
        prediction: PredictionResult
    ): AssessmentEntity {
        val topFactors = prediction.contributions.joinToString(separator = ";;") { c ->
            "${c.featureName}|${c.contribution}|${c.inputValueLabel}|${c.directionLabel}"
        }
        val decisionPath = prediction.decisionPath.joinToString(separator = ";;")

        val entity = AssessmentEntity(
            createdAtMillis = System.currentTimeMillis(),
            applicantLabel = input.applicantLabel.ifBlank { "Demo Profile" },
            annualIncome = input.annualIncome,
            requestedLoanAmount = input.requestedLoanAmount,
            loanTermMonths = input.loanTermMonths,
            creditHistoryScore = input.creditHistoryScore,
            existingMonthlyDebt = input.existingMonthlyDebt,
            employmentType = input.employmentType.name,
            propertyOwnership = input.propertyOwnership.name,
            modelType = prediction.modelType.name,
            riskProbability = prediction.riskProbability,
            riskScore = prediction.riskScore,
            riskBand = prediction.riskBand.name,
            debtToIncomeRatio = prediction.debtToIncomeRatio,
            loanToIncomeRatio = prediction.loanToIncomeRatio,
            estimatedMonthlyPayment = prediction.estimatedMonthlyPayment,
            alternateModelType = prediction.alternateModelType.name,
            alternateProbability = prediction.alternateModelProbability,
            explanationSummary = prediction.explanationSummary,
            topFactorsSerialized = topFactors,
            decisionPathSerialized = decisionPath
        )
        val generatedId = dao.insertAssessment(entity)
        return entity.copy(id = generatedId)
    }

    suspend fun getById(id: Long): AssessmentEntity? = dao.getAssessmentById(id)

    suspend fun deleteById(id: Long) = dao.deleteAssessmentById(id)

    suspend fun clearAll() = dao.deleteAllAssessments()
}
