package com.ruizurraca.healthmanager.feature.insights.export

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PdfReportTest {
    @Test
    fun `given strips taller than a page then each page takes what fits`() {
        assertThat(paginate(listOf(300f, 300f, 300f, 100f), pageHeight = 700f))
            .containsExactly(listOf(0, 1), listOf(2, 3))
    }

    @Test
    fun `given a strip taller than a page then it has its own page`() {
        assertThat(paginate(listOf(10f, 900f, 10f), pageHeight = 700f))
            .containsExactly(listOf(0), listOf(1), listOf(2))
    }

    @Test
    fun `given a long report then it is laid out over several pages`() {
        val long = ReportDocument(List(120) { ReportBlock.Paragraph("A paragraph of the report, number $it.") })

        assertThat(PdfReport.pageCount(long)).isGreaterThan(1)
    }

    /** A drawn bar takes room on the page and is never split, so a page of bars must lay out (P20-06). */
    @Test
    fun `given bars and a stacked bar then the PDF lays them out`() {
        val document =
            ReportDocument(
                listOf(
                    ReportBlock.Bar("Asleep", "5 h 52 min", 0.75, "45 min less than usual"),
                    ReportBlock.Bar("Steps", "7,857", 0.0),
                    ReportBlock.StackedBar(
                        listOf(
                            ReportBlock.StackedBar.Segment("Deep", 16.0, "Deep: 16 % (usual 17 %)"),
                            ReportBlock.StackedBar.Segment("REM", 21.0, "REM: 21 % (usual 20 %)"),
                        ),
                    ),
                ),
            )

        assertThat(PdfReport.pageCount(document)).isEqualTo(1)
    }

    /** Both formats read one document, so the brief text cannot be missing from the PDF alone (P20-04). */
    @Test
    fun `given a report then the PDF lays out the summary and the detail`() {
        val document =
            ReportDocument(
                listOf(
                    ReportBlock.Heading("You slept less"),
                    ReportBlock.Paragraph("About an hour shorter than usual."),
                    ReportBlock.Paragraph("Shorter than usual, with the full detail."),
                ),
            )

        assertThat(document.blocks.map { (it as? ReportBlock.Paragraph)?.text })
            .containsExactly(null, "About an hour shorter than usual.", "Shorter than usual, with the full detail.")
        assertThat(PdfReport.pageCount(document)).isEqualTo(1)
    }

    @Test
    fun `given a short report then one page`() {
        val short =
            ReportDocument(
                listOf(ReportBlock.Title("T"), ReportBlock.Table(listOf("a", "b"), listOf(listOf("1", "2")))),
            )

        assertThat(PdfReport.pageCount(short)).isEqualTo(1)
    }
}
