package com.ruizurraca.healthmanager.feature.insights.export

import android.graphics.Canvas
import android.graphics.Paint

// The bars P20-06 draws inside a report. They are shapes on a canvas, so they live beside the text renderer
// instead of in it, and the Markdown writer keeps its own character version of the same data.

internal const val BAR_HEIGHT = 10f
private const val BAR_GAP = 4f
private const val BAR_FILL = 0xFF3F51B5.toInt()
private const val BAR_FADED = 0xFFE0E0E0.toInt()

internal object ReportBars {
    /** How tall a one-value bar strip is, so the page layout reserves the same room it draws. */
    const val ONE_ROW = BAR_HEIGHT + BAR_GAP

    /** A filled part and the faded rest; the total width is the caller's. */
    fun Canvas.one(
        fraction: Double,
        width: Float,
    ) {
        val filled = (width * fraction.toFloat()).coerceIn(0f, width)
        drawRect(0f, BAR_GAP, filled, BAR_GAP + BAR_HEIGHT, paint(faded = false))
        drawRect(filled, BAR_GAP, width, BAR_GAP + BAR_HEIGHT, paint(faded = true))
    }

    /** Segments end to end, each its share of [width]; a zero share draws nothing. */
    fun Canvas.stacked(
        segments: List<ReportBlock.StackedBar.Segment>,
        width: Float,
    ) {
        val whole = segments.sumOf { it.share }.takeIf { it > 0.0 } ?: return
        var left = 0f
        segments.forEach { segment ->
            val span = (segment.share / whole * width).toFloat()
            if (span > 0f) {
                drawRect(left, 0f, left + span, BAR_HEIGHT, paint(faded = false))
                left += span
            }
        }
    }

    private fun paint(faded: Boolean) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (faded) BAR_FADED else BAR_FILL
        }
}
