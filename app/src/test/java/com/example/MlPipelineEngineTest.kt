package com.example

import com.example.ml.ApplicantInput
import com.example.ml.EmploymentType
import com.example.ml.MlPipelineEngine
import com.example.ml.ModelType
import com.example.ml.PropertyOwnership
import com.example.ml.TrainingConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MlPipelineEngineTest {

    @Test
    fun `pipeline trains both classifiers and produces valid held-out metrics`() {
        val engine = MlPipelineEngine()
        val snapshot = engine.trainAndEvaluate(TrainingConfig(datasetSize = 600, testSplitRatio = 0.20, randomSeed = 42L))

        assertEquals(600, snapshot.datasetSummary.totalRecords)
        assertTrue("Expected synthetic missing cells for imputation demo", snapshot.datasetSummary.totalMissingCells > 0)
        assertEquals(
            snapshot.datasetSummary.totalRecords,
            snapshot.datasetSummary.trainRecords + snapshot.datasetSummary.testRecords
        )

        val lr = snapshot.logisticEvaluation
        val dt = snapshot.decisionTreeEvaluation

        assertEquals(snapshot.datasetSummary.testRecords, lr.confusionMatrix.total)
        assertEquals(snapshot.datasetSummary.testRecords, dt.confusionMatrix.total)

        assertTrue("LogReg accuracy should be realistic (>0.65), got ${lr.accuracy}", lr.accuracy > 0.65)
        assertTrue("LogReg ROC-AUC should be strong (>0.75), got ${lr.rocAuc}", lr.rocAuc > 0.75)
        assertTrue("DecTree accuracy should be realistic (>0.60), got ${dt.accuracy}", dt.accuracy > 0.60)
        assertTrue("DecTree ROC-AUC should be strong (>0.68), got ${dt.rocAuc}", dt.rocAuc > 0.68)

        assertTrue(lr.rocCurve.size >= 10)
        assertTrue(dt.rocCurve.size >= 10)
        assertTrue(lr.featureMetrics.isNotEmpty())
        assertTrue(dt.featureMetrics.isNotEmpty())
    }

    @Test
    fun `lower risk prime profile scores below high leverage risky profile on both models`() {
        val engine = MlPipelineEngine()
        engine.trainAndEvaluate(TrainingConfig(datasetSize = 600, randomSeed = 42L))

        val prime = ApplicantInput(
            applicantLabel = "Prime Demo",
            annualIncome = 135_000.0,
            requestedLoanAmount = 16_000.0,
            loanTermMonths = 36,
            creditHistoryScore = 790.0,
            existingMonthlyDebt = 350.0,
            employmentType = EmploymentType.SALARIED,
            propertyOwnership = PropertyOwnership.OWNED
        )

        val elevated = ApplicantInput(
            applicantLabel = "Elevated Demo",
            annualIncome = 38_000.0,
            requestedLoanAmount = 34_000.0,
            loanTermMonths = 72,
            creditHistoryScore = 515.0,
            existingMonthlyDebt = 1_400.0,
            employmentType = EmploymentType.UNEMPLOYED,
            propertyOwnership = PropertyOwnership.RENT
        )

        val lrPrime = engine.predict(prime, ModelType.LOGISTIC_REGRESSION)
        val lrElev = engine.predict(elevated, ModelType.LOGISTIC_REGRESSION)
        assertTrue(
            "LogReg prime (${lrPrime.riskScore}) should be markedly lower than elevated (${lrElev.riskScore})",
            lrPrime.riskScore < lrElev.riskScore - 25
        )
        assertTrue(lrPrime.contributions.isNotEmpty())
        assertTrue(lrElev.decisionPath.isNotEmpty())

        val dtPrime = engine.predict(prime, ModelType.DECISION_TREE)
        val dtElev = engine.predict(elevated, ModelType.DECISION_TREE)
        assertTrue(
            "DecTree prime (${dtPrime.riskScore}) should be lower than elevated (${dtElev.riskScore})",
            dtPrime.riskScore < dtElev.riskScore
        )
    }

    @Test
    fun `retraining with different dataset size updates split counts`() {
        val engine = MlPipelineEngine()
        val small = engine.trainAndEvaluate(TrainingConfig(datasetSize = 300, testSplitRatio = 0.25, randomSeed = 99L))
        assertEquals(300, small.datasetSummary.totalRecords)
        assertTrue(small.datasetSummary.testRecords in 70..80)
    }
}
