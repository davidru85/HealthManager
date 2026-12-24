package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One labeled bar. A `null` value is a slot with no record and draws nothing at all (DESIGN §12). */
data class LabeledBar(
    val label: String,
    val valueLabel: String?,
    val value: Double?,
)

/**
 * The drawing primitives the three charts of DESIGN §12 share, so a bar's radius, a dashed line's
 * on/off and a label's band are declared once and three charts cannot drift into three of each.
 */
internal object ChartDrawing {
    val plotGap: Dp = 8.dp
    const val HOUR_SLOTS = 24

    fun dashOn(): Dp = 4.dp

    fun dashOff(): Dp = 4.dp
}

internal fun DrawScope.dash(): PathEffect =
    PathEffect.dashPathEffect(floatArrayOf(ChartDrawing.dashOn().toPx(), ChartDrawing.dashOff().toPx()))

/** One bar: a rounded top and square foot, so a row of bars reads as bars and not as a column. */
internal fun DrawScope.drawRoundedBar(
    color: Color,
    left: Float,
    width: Float,
    top: Float,
    height: Float,
    radius: Dp,
) {
    val r = radius.toPx()
    val right = left + width
    val bottom = top + height
    val path =
        Path().apply {
            moveTo(left, bottom)
            lineTo(left, top + r)
            quadraticTo(left, top, left + r, top)
            lineTo(right - r, top)
            quadraticTo(right, top, right, top + r)
            lineTo(right, bottom)
            close()
        }
    drawPath(path = path, color = color)
}

/** A run of points. A single point is a dot: a one-pixel line would read as a rendering artifact. */
internal fun DrawScope.drawPolyline(
    color: Color,
    points: List<Offset>,
    stroke: Float,
) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        drawCircle(color = color, radius = stroke, center = points.first())
        return
    }
    val path = Path()
    points.forEachIndexed { index, offset ->
        if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
    }
    drawPath(path = path, color = color, style = Stroke(width = stroke))
}

/** The height one line of [style] needs, measured at the current font scale (DESIGN §12). */
internal fun DrawScope.labelBand(
    style: TextStyle,
    measurer: TextMeasurer,
): Float = measurer.measure("0", style).size.height + ChartDrawing.plotGap.toPx()

internal fun DrawScope.centredText(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    color: Color,
    centre: Float,
    top: Float,
) {
    val layout = measurer.measure(text, style)
    drawText(layout, color, topLeft = Offset(centre - layout.size.width / 2f, top))
}
