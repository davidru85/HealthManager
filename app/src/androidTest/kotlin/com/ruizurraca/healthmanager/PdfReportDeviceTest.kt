package com.ruizurraca.healthmanager

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ruizurraca.healthmanager.export.FileReportFiles
import com.ruizurraca.healthmanager.feature.insights.export.PdfReport
import com.ruizurraca.healthmanager.feature.insights.export.ReportBlock
import com.ruizurraca.healthmanager.feature.insights.export.ReportDocument
import com.ruizurraca.healthmanager.feature.insights.export.ReportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** The PDF writer needs a device: the JVM has no `PdfDocument` (P19-34). The text is invented. */
@RunWith(AndroidJUnit4::class)
class PdfReportDeviceTest {
    private val directory = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir

    private val sentence =
        "Dormiste algo menos que de costumbre y te acostaste más tarde; ¡mañana puedes probar antes! "

    private val document =
        ReportDocument(
            listOf(
                ReportBlock.Title("Informe de salud"),
                ReportBlock.Heading("Una semana más tranquila"),
                ReportBlock.Paragraph(sentence.repeat(PARAGRAPH)),
                ReportBlock.Table(
                    listOf("Medida", "Valor", "Comparación"),
                    listOf(listOf("Dormido", "5 h 52 min", "1 h 3 min menos de lo habitual")),
                ),
            ) + List(DETAILS) { ReportBlock.Paragraph("$it. $sentence") },
        )

    @Test
    fun a_written_report_opens_with_the_pages_it_was_laid_out_in() {
        val file = File(directory, "report-test.pdf")
        file.outputStream().use { PdfReport.write(document, it) }

        PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer ->
            assertEquals(PdfReport.pageCount(document), renderer.pageCount)
            // The first page as a picture, to look at by hand.
            renderer.openPage(0).use { page ->
                val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                File(directory, "report-page.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }

    @Test
    fun the_exported_pdf_can_be_read_through_its_content_uri() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val files = FileReportFiles(context, Dispatchers.IO)

            val uri = files.write(document, ReportFormat.PDF, LocalDate.of(2027, 1, 1)).toUri()

            assertEquals("application/pdf", context.contentResolver.getType(uri))
            val start = context.contentResolver.openInputStream(uri)!!.use { it.readNBytes(PDF_MAGIC.length) }
            assertEquals(PDF_MAGIC, start.decodeToString())
            files.clear()
        }

    private companion object {
        const val PDF_MAGIC = "%PDF"
        const val PARAGRAPH = 6
        const val DETAILS = 60
    }
}
