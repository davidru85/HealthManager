package com.ruizurraca.healthmanager.export

import android.content.Context
import androidx.core.content.FileProvider
import com.ruizurraca.healthmanager.core.data.di.IoDispatcher
import com.ruizurraca.healthmanager.feature.insights.export.MarkdownReport
import com.ruizurraca.healthmanager.feature.insights.export.PdfReport
import com.ruizurraca.healthmanager.feature.insights.export.ReportDocument
import com.ruizurraca.healthmanager.feature.insights.export.ReportFiles
import com.ruizurraca.healthmanager.feature.insights.export.ReportFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** The one folder the `FileProvider` serves, holding at most the last exported report. */
@Singleton
class FileReportFiles
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) : ReportFiles {
        private val directory get() = File(context.cacheDir, "reports")

        override suspend fun write(
            document: ReportDocument,
            format: ReportFormat,
            date: LocalDate,
        ): String =
            withContext(io) {
                delete()
                directory.mkdirs()
                val file = File(directory, "health-report-$date.${format.extension}")
                when (format) {
                    ReportFormat.MARKDOWN -> file.writeText(MarkdownReport.write(document))
                    ReportFormat.PDF -> file.outputStream().use { PdfReport.write(document, it) }
                }
                FileProvider.getUriForFile(context, "${context.packageName}.reports", file).toString()
            }

        /** For the deletion of local data: an exported file holds health data too. */
        suspend fun clear() = withContext(io) { delete() }

        private fun delete() {
            directory.listFiles()?.forEach { it.delete() }
        }
    }
