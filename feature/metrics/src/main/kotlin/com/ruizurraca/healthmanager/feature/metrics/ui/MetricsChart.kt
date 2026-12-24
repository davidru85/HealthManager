package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.hmAccent

/** One bar. A null entry in the list means "no data for this slot" and is not drawn at all. */
data class BarValue(
    val value: Double,
    val highlighted: Boolean = false,
)

/** One point. `x` is 0f..1f across the plot; a null entry in the list breaks the line. */
data class LinePoint(
    val x: Float,
    val y: Double,
)

/**
 * Vertical bars.
 *
 * The distinction that matters: a bar whose value is `0.0` is a real zero and keeps a one-pixel stub, so
 * the slot is visibly empty-but-measured; a `null` bar is a slot with no record at all and draws nothing.
 * Rendering both the same would tell the user "you walked zero steps" when the truth is "no record".
 */
@Composable
fun MetricsBarChart(
    bars: List<BarValue?>,
    maxValue: Double,
    modifier: Modifier = Modifier,
    description: String,
    accent: AccentKey = AccentKey.STEPS,
) {
    val accentColor = hmAccent(accent)
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(HmShape.chartHeightHero)
                .testTag("metrics.chart.bars")
                .clearAndSetSemantics { contentDescription = description },
    ) {
        if (bars.isEmpty()) return@Canvas
        val slot = size.width / bars.size
        val gap = slot * BAR_GAP_FRACTION
        val barWidth = (slot - gap).coerceAtLeast(1f)
        bars.forEachIndexed { index, bar ->
            if (bar == null) return@forEachIndexed
            val fraction = if (maxValue <= 0.0) 0.0 else (bar.value / maxValue).coerceIn(0.0, 1.0)
            // A real zero keeps a visible stub; a maximum fills the plot exactly.
            val height = if (bar.value <= 0.0) ZERO_STUB else (fraction * size.height).toFloat()
            drawRect(
                color = if (bar.highlighted) accentColor else accentColor.copy(alpha = UNHIGHLIGHTED_ALPHA),
                topLeft = Offset(x = index * slot + gap / 2f, y = size.height - height),
                size = Size(width = barWidth, height = height),
            )
        }
    }
}

/**
 * A line through [points]. A null entry breaks the stroke: two readings an hour apart must not be joined
 * as if the device had measured everything in between.
 */
@Composable
fun MetricsLineChart(
    points: List<LinePoint?>,
    yMin: Double,
    yMax: Double,
    modifier: Modifier = Modifier,
    description: String,
    accent: AccentKey = AccentKey.HEART_RATE,
) {
    val accentColor = hmAccent(accent)
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(HmShape.chartHeightHero)
                .testTag("metrics.chart.line")
                .clearAndSetSemantics { contentDescription = description },
    ) {
        if (points.isEmpty()) return@Canvas
        val span = (yMax - yMin).takeIf { it > 0.0 } ?: 1.0
        points.toSegments().forEach { segment ->
            val path = Path()
            segment.forEachIndexed { i, point ->
                val x = point.x * size.width
                val y = size.height - (((point.y - yMin) / span).coerceIn(0.0, 1.0) * size.height).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            if (segment.size == 1) {
                val x = segment.first().x * size.width
                val y = size.height - (((segment.first().y - yMin) / span).coerceIn(0.0, 1.0) * size.height).toFloat()
                drawCircle(color = accentColor, radius = DOT_RADIUS, center = Offset(x, y))
            } else {
                drawPath(path = path, color = accentColor, style = Stroke(width = STROKE_WIDTH))
            }
        }
    }
}

/** Splits at nulls, keeping the run order: `[a, b, null, c]` yields `[[a, b], [c]]`. */
private fun List<LinePoint?>.toSegments(): List<List<LinePoint>> {
    val segments = mutableListOf<List<LinePoint>>()
    var current = mutableListOf<LinePoint>()
    for (point in this) {
        if (point == null) {
            if (current.isNotEmpty()) segments += current
            current = mutableListOf()
        } else {
            current += point
        }
    }
    if (current.isNotEmpty()) segments += current
    return segments
}

private const val BAR_GAP_FRACTION = 0.35f
private const val PREVIEW_ZERO = 0.0
private const val PREVIEW_THREE = 3.0
private const val PREVIEW_NINE = 9.0
private const val PREVIEW_LOW = 60.0
private const val PREVIEW_RESTING = 72.0
private const val PREVIEW_HIGH = 80.0
private const val PREVIEW_FLOOR = 50.0
private const val PREVIEW_CEILING = 90.0
private const val PREVIEW_START = 0f
private const val PREVIEW_MID = 0.5f
private const val PREVIEW_END = 1f
private const val UNHIGHLIGHTED_ALPHA = 0.45f
private const val ZERO_STUB = 1f
private const val STROKE_WIDTH = 3f
private const val DOT_RADIUS = 4f

@Preview(name = "Bars, light", showBackground = true)
@Preview(name = "Bars, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsBarChartPreview() {
    HmTheme {
        MetricsBarChart(
            bars =
                listOf(
                    BarValue(PREVIEW_THREE),
                    null,
                    BarValue(PREVIEW_ZERO),
                    BarValue(PREVIEW_NINE, highlighted = true),
                ),
            maxValue = PREVIEW_NINE,
            description = "Four slots",
            modifier = Modifier,
        )
    }
}

@Preview(name = "Line, light", showBackground = true)
@Preview(name = "Line, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsLineChartPreview() {
    HmTheme {
        MetricsLineChart(
            points =
                listOf(
                    LinePoint(PREVIEW_START, PREVIEW_LOW),
                    LinePoint(
                        PREVIEW_MID,
                        PREVIEW_RESTING,
                    ),
                    null,
                    LinePoint(PREVIEW_END, PREVIEW_HIGH),
                ),
            yMin = PREVIEW_FLOOR,
            yMax = PREVIEW_CEILING,
            description = "Three points",
        )
    }
}
