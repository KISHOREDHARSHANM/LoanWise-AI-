package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.AssessmentEntity
import com.example.ml.RawLoanRecord
import java.io.File
import java.util.Locale

/**
 * Generates RFC-4180 compliant CSV strings and supports zero-permission export
 * via Android Storage Access Framework (CreateDocument) and FileProvider share sheets.
 */
object CsvExporter {

    fun buildAssessmentsCsv(records: List<AssessmentEntity>): String {
        val sb = StringBuilder()
        sb.appendLine(
            "assessment_id,timestamp_iso,applicant_label,model_used,risk_score_0_100,risk_probability,risk_band," +
                "annual_income_usd,requested_loan_usd,loan_term_months,credit_history_score,existing_monthly_debt_usd," +
                "debt_to_income_ratio,loan_to_income_ratio,employment_type,property_ownership,alternate_model,alternate_probability,educational_disclaimer"
        )
        for (r in records) {
            val row = listOf(
                r.id.toString(),
                escape(Formatters.dateTime(r.createdAtMillis)),
                escape(r.applicantLabel),
                escape(r.modelType),
                r.riskScore.toString(),
                "%.4f".format(Locale.US, r.riskProbability),
                escape(r.riskBand),
                "%.2f".format(Locale.US, r.annualIncome),
                "%.2f".format(Locale.US, r.requestedLoanAmount),
                r.loanTermMonths.toString(),
                "%.0f".format(Locale.US, r.creditHistoryScore),
                "%.2f".format(Locale.US, r.existingMonthlyDebt),
                "%.4f".format(Locale.US, r.debtToIncomeRatio),
                "%.4f".format(Locale.US, r.loanToIncomeRatio),
                escape(r.employmentType),
                escape(r.propertyOwnership),
                escape(r.alternateModelType),
                "%.4f".format(Locale.US, r.alternateProbability),
                escape("Educational synthetic model output - not a real lending decision")
            )
            sb.appendLine(row.joinToString(","))
        }
        return sb.toString()
    }

    fun buildSyntheticDatasetCsv(records: List<RawLoanRecord>): String {
        val sb = StringBuilder()
        sb.appendLine(
            "record_id,annual_income_usd,requested_loan_usd,loan_term_months,credit_history_score," +
                "existing_monthly_debt_usd,employment_type,property_ownership,synthetic_risk_label"
        )
        for (r in records) {
            val row = listOf(
                r.id.toString(),
                r.annualIncome?.let { "%.2f".format(Locale.US, it) } ?: "",
                r.requestedLoanAmount?.let { "%.2f".format(Locale.US, it) } ?: "",
                r.loanTermMonths?.toString() ?: "",
                r.creditHistoryScore?.let { "%.0f".format(Locale.US, it) } ?: "",
                r.existingMonthlyDebt?.let { "%.2f".format(Locale.US, it) } ?: "",
                escape(r.employmentType?.displayName ?: ""),
                escape(r.propertyOwnership?.displayName ?: ""),
                r.targetDefaultRisk.toString()
            )
            sb.appendLine(row.joinToString(","))
        }
        return sb.toString()
    }

    fun writeToUri(context: Context, uri: Uri, csvContent: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(csvContent.toByteArray(Charsets.UTF_8))
            stream.flush()
        } ?: error("Unable to open output stream for selected file location.")
    }

    fun shareCsv(context: Context, fileName: String, csvContent: String, subject: String): Result<Unit> = runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, fileName)
        file.writeText(csvContent, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share CSV Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun escape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
