package com.ruizurraca.healthmanager.feature.insights.export

import android.graphics.Canvas
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.withSave
import androidx.core.graphics.withTranslation
import java.io.OutputStream

// A4 in points.
private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN = 48f
private const val CELL_PADDING = 6
private const val TITLE_SIZE = 20f
private const val HEADING_SIZE = 14f
private const val BODY_SIZE = 11f
private const val GAP = 8f
private const val WIDTH = PAGE_WIDTH - 2 * MARGIN

/** A piece of a page that is never split: one line of text, or one table row. */
private class Strip(
    val height: Float,
    val draw: Canvas.() -> Unit,
)

/** Draws a [ReportDocument] with the platform's PDF writer (ADR-043). */
object PdfReport {
    fun pageCount(document: ReportDocument): Int = pages(document.blocks.flatMap(::strips)).size

    fun write(
        document: ReportDocument,
        out: OutputStream,
    ) {
        val strips = document.blocks.flatMap(::strips)
        val pages = pages(strips)
        val pdf = PdfDocument()
        try {
            pages.forEachIndexed { number, indices ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number + 1).create())
                page.canvas.translate(MARGIN, MARGIN)
                indices.forEach {
                    strips[it].draw(page.canvas)
                    page.canvas.translate(0f, strips[it].height)
                }
                pdf.finishPage(page)
            }
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }

    private fun pages(strips: List<Strip>) = paginate(strips.map { it.height }, PAGE_HEIGHT - 2 * MARGIN)

    private fun strips(block: ReportBlock): List<Strip> =
        when (block) {
            is ReportBlock.Title -> lines(block.text, paint(TITLE_SIZE, bold = true))
            is ReportBlock.Heading -> lines(block.text, paint(HEADING_SIZE, bold = true))
            is ReportBlock.Subheading -> lines(block.text, paint(BODY_SIZE, bold = true))
            is ReportBlock.Paragraph -> lines(block.text, paint(BODY_SIZE))
            is ReportBlock.Table ->
                listOf(row(block.header, paint(BODY_SIZE, bold = true))) +
                    block.rows.map { row(it, paint(BODY_SIZE)) }
            is ReportBlock.Bar -> bar(block)
            is ReportBlock.StackedBar -> listOf(stacked(block))
        } + Strip(GAP) {}

    /** The label and its value, then the bar: [ReportBlock.Bar.sentence] is drawn under it when there is one. */
    private fun bar(block: ReportBlock.Bar): List<Strip> {
        val texts = lines("${block.label}: ${block.value}", paint(BODY_SIZE, bold = true))
        val drawing = Strip(ReportBars.ONE_ROW) { with(ReportBars) { one(block.fraction, WIDTH) } }
        val sentence = block.sentence?.let { lines(it, paint(BODY_SIZE - 1f)) }.orEmpty()
        return texts + drawing + sentence
    }

    private fun stacked(block: ReportBlock.StackedBar): Strip =
        Strip(BAR_HEIGHT) { with(ReportBars) { stacked(block.segments, WIDTH) } }

    private fun paint(
        size: Float,
        bold: Boolean = false,
    ) = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun layout(
        text: String,
        paint: TextPaint,
        width: Int,
    ) = StaticLayout.Builder.obtain(text, 0, text.length, paint, width).build()

    /** Each line is drawn by clipping the whole layout, so right-to-left text keeps its shaping. */
    private fun lines(
        text: String,
        paint: TextPaint,
    ): List<Strip> {
        val layout = layout(text, paint, WIDTH.toInt())
        return List(layout.lineCount) { line ->
            val top = layout.getLineTop(line).toFloat()
            val height = layout.getLineBottom(line) - top
            Strip(height) {
                withSave {
                    clipRect(0f, 0f, WIDTH, height)
                    translate(0f, -top)
                    layout.draw(this)
                }
            }
        }
    }

    private fun row(
        cells: List<String>,
        paint: TextPaint,
    ): Strip {
        val column = WIDTH / cells.size
        val layouts = cells.map { layout(it, paint, column.toInt() - CELL_PADDING) }
        return Strip(layouts.maxOf { it.height }.toFloat()) {
            layouts.forEachIndexed { index, layout ->
                withTranslation(index * column) { layout.draw(this) }
            }
        }
    }
}

/** Which strips go on each page, in order. A strip taller than a page gets one to itself. */
internal fun paginate(
    heights: List<Float>,
    pageHeight: Float,
): List<List<Int>> {
    val pages = mutableListOf<MutableList<Int>>()
    var used = 0f
    heights.forEachIndexed { index, height ->
        if (pages.isEmpty() || used + height > pageHeight) {
            pages += mutableListOf<Int>()
            used = 0f
        }
        pages.last() += index
        used += height
    }
    return pages
}
