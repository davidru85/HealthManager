package com.ruizurraca.healthmanager.feature.insights.export

import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.feature.insights.AiReportFigures
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject

enum class ReportFormat(
    val extension: String,
    val mimeType: String,
) {
    PDF("pdf", "application/pdf"),
    MARKDOWN("md", "text/markdown"),
}

/** Where the files go is the app's business: it owns the directory and the provider that shares it. */
interface ReportFiles {
    /** Replaces any earlier report file and returns the new one's content URI. */
    suspend fun write(
        document: ReportDocument,
        format: ReportFormat,
        date: LocalDate,
    ): String
}

/** A report file ready for the system share sheet. */
data class SharedReport(
    val uri: String,
    val format: ReportFormat,
)

class ReportExporter
    @Inject
    constructor(
        private val words: ReportWords,
        private val files: ReportFiles,
        private val locale: LocaleProvider,
        private val deviceZone: @JvmSuppressWildcards () -> ZoneId,
    ) {
        suspend fun export(
            report: AiReport,
            figures: AiReportFigures,
            format: ReportFormat,
        ): SharedReport {
            val date = LocalDate.ofInstant(report.createdAt, deviceZone())
            val shown = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale.locale()).format(date)
            val document = reportDocument(report, figures, words, shown)
            return SharedReport(files.write(document, format, date), format)
        }
    }
