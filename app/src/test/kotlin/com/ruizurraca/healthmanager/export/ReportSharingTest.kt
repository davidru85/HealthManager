package com.ruizurraca.healthmanager.export

import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotEqualTo
import com.ruizurraca.healthmanager.feature.insights.export.ReportBlock
import com.ruizurraca.healthmanager.feature.insights.export.ReportDocument
import com.ruizurraca.healthmanager.feature.insights.export.ReportFormat
import com.ruizurraca.healthmanager.feature.insights.export.SharedReport
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import kotlin.test.assertFailsWith

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ReportSharingTest {
    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val authority = "${context.packageName}.reports"
    private val document = ReportDocument(listOf(ReportBlock.Title("Report")))
    private val reports = File(context.cacheDir, "reports")

    /** One test: `FileProvider` keeps the first folder it saw, and Robolectric gives each test its own. */
    @Test
    fun `given exports then one file is served from the reports folder alone, until the data is deleted`() =
        runTest {
            val files = FileReportFiles(context, StandardTestDispatcher(testScheduler))
            files.write(document, ReportFormat.MARKDOWN, LocalDate.of(2026, 12, 31))

            val uri = Uri.parse(files.write(document, ReportFormat.MARKDOWN, LocalDate.of(2027, 1, 1)))

            assertThat(uri.authority).isEqualTo(authority)
            assertThat(reports.list().orEmpty().toList()).containsExactly("health-report-2027-01-01.md")
            assertThat(File(reports, "health-report-2027-01-01.md").readText()).isEqualTo("# Report\n")
            listOf(File(context.cacheDir, "other.txt"), File(context.filesDir, "database")).forEach {
                assertFailsWith<IllegalArgumentException> { FileProvider.getUriForFile(context, authority, it) }
            }

            files.clear()

            assertThat(reports.list().orEmpty().toList()).isEmpty()
        }

    @Test
    fun `given a shared report then the intent carries its type, file and read grant`() {
        ReportFormat.entries.forEach { format ->
            val intent = reportShareIntent(SharedReport("content://$authority/reports/a.${format.extension}", format))

            assertThat(intent.action).isEqualTo(Intent.ACTION_SEND)
            assertThat(intent.type).isEqualTo(format.mimeType)
            assertThat(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
                .isEqualTo(intent.clipData?.getItemAt(0)?.uri)
            assertThat(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION).isNotEqualTo(0)
        }
    }

    @Test
    fun `given the provider then it is private`() {
        assertThat(context.packageManager.resolveContentProvider(authority, 0)!!.exported).isFalse()
    }
}
