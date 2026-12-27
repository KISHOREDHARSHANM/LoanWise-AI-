package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AssessmentRepository
import com.example.data.LoanWiseDatabase
import com.example.ml.ApplicantInput
import com.example.ml.EmploymentType
import com.example.ml.MlPipelineEngine
import com.example.ml.ModelType
import com.example.ml.PropertyOwnership
import com.example.util.CsvExporter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LoanWiseRobolectricTest {

    private lateinit var db: LoanWiseDatabase
    private lateinit var repository: AssessmentRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LoanWiseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AssessmentRepository(db.assessmentDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches LoanWise AI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("LoanWise AI", context.getString(R.string.app_name))
    }

    @Test
    fun `sqlite repository persists queries and deletes assessments accurately`() = runTest {
        val engine = MlPipelineEngine()
        engine.trainAndEvaluate()

        val input = ApplicantInput(
            applicantLabel = "Sample, \"Quoted\" Applicant",
            annualIncome = 85_000.0,
            requestedLoanAmount = 20_000.0,
            loanTermMonths = 48,
            creditHistoryScore = 720.0,
            existingMonthlyDebt = 600.0,
            employmentType = EmploymentType.SALARIED,
            propertyOwnership = PropertyOwnership.MORTGAGE
        )
        val prediction = engine.predict(input, ModelType.LOGISTIC_REGRESSION)
        val saved = repository.savePrediction(input, prediction)

        val allAfterInsert = repository.allAssessments.first()
        assertEquals(1, allAfterInsert.size)
        assertEquals(saved.id, allAfterInsert.first().id)
        assertEquals(prediction.riskScore, allAfterInsert.first().riskScore)

        val csv = CsvExporter.buildAssessmentsCsv(allAfterInsert)
        assertTrue(csv.contains("assessment_id,timestamp_iso,applicant_label"))
        assertTrue("Expected RFC-4180 escaped label", csv.contains("\"Sample, \"\"Quoted\"\" Applicant\""))
        assertTrue(csv.contains("Educational synthetic model output"))

        repository.deleteById(saved.id)
        assertTrue(repository.allAssessments.first().isEmpty())
    }

    @Test
    fun `synthetic dataset csv export includes missing blank cells and header`() {
        val engine = MlPipelineEngine()
        val snapshot = engine.trainAndEvaluate()
        val csv = CsvExporter.buildSyntheticDatasetCsv(snapshot.rawRecords)
        val lines = csv.trim().lines()
        assertEquals(snapshot.rawRecords.size + 1, lines.size)
        assertTrue(lines.first().startsWith("record_id,annual_income_usd"))
    }
}
