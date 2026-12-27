package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "assessments")
data class AssessmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val createdAtMillis: Long,
    val applicantLabel: String,
    val annualIncome: Double,
    val requestedLoanAmount: Double,
    val loanTermMonths: Int,
    val creditHistoryScore: Double,
    val existingMonthlyDebt: Double,
    val employmentType: String,
    val propertyOwnership: String,
    val modelType: String,
    val riskProbability: Double,
    val riskScore: Int,
    val riskBand: String,
    val debtToIncomeRatio: Double,
    val loanToIncomeRatio: Double,
    val estimatedMonthlyPayment: Double,
    val alternateModelType: String,
    val alternateProbability: Double,
    val explanationSummary: String,
    val topFactorsSerialized: String,
    val decisionPathSerialized: String
)
