package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.LocalHmExtendedColors
import com.ruizurraca.healthmanager.core.designsystem.hmAccent

/**
 * DESIGN §12, hourly chart: one bar per hour bucket placed **by local hour** on a 24-slot axis, a
 * repeated DST hour sharing its slot, 56 % of the slot wide with 3 dp rounded tops, the cumulative line
 * 2 dp in `eyebrow` scaled so the day total is the top, and a 1 dp dashed line at the top in `outline`.
 *
 * [cumulative] holds fractions in `0..1`: the mapper already divided by its own scale, so the line is
 * drawn against `0..1` and never against the step total. Drawing it against the total was the defect
 * that flattened the line onto the baseline (P13-03).
 */
@Composable
fun MetricsHourlyChart(
    bars: List<BarValue>,
    hours: List<Int>,
    maxValue: Double,
    cumulative: List<Double>,
    xLabels: List<String>,
    description: String,
    modifier: Modifier = Modifier,
    accent: AccentKey = AccentKey.STEPS,
) {
    val accentColor = hmAccent(accent)
    val line = LocalHmExtendedColors.current.eyebrow
    val outline = MaterialTheme.colorScheme.outline
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = MaterialTheme.typography.bodyMedium
    val measurer = rememberTextMeasurer()
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(HmShape.chartHeightHourly)
                .testTag("metrics.chart.hourly")
                .clearAndSetSemantics { contentDescription = description },
    ) {
        if (bars.isEmpty() || hours.isEmpty()) return@Canvas
        val band = labelBand(labelStyle, measurer)
        val plot = (size.height - band).coerceAtLeast(1f)
        val ranges = ChartGeometry.hourBars(hours, width = size.width, widthFraction = HOUR_BAR_FRACTION)
        drawLine(
            color = outline,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = HASH_WIDTH.toPx(),
            pathEffect = dash(),
        )
        bars.forEachIndexed { index, bar ->
            val range = ranges.getOrNull(index) ?: return@forEachIndexed
            val extent = ChartGeometry.bar(bar.value, max = maxValue, height = plot) ?: return@forEachIndexed
            drawRoundedBar(
                color = if (bar.highlighted) accentColor else accentColor.copy(alpha = UNHIGHLIGHTED_ALPHA),
                // DESIGN §14.3: the hourly bars keep their 3 dp rounded tops; only the labeled bars and
                // the week strip round all four corners.
                bar =
                    BarSpec(
                        left = range.start,
                        width = range.endInclusive - range.start,
                        top = extent.start,
                        height = extent.endInclusive - extent.start,
                        radius = BAR_TOP_RADIUS,
                        allCorners = false,
                    ),
            )
        }
        drawPolyline(
            color = line,
            points =
                cumulative.mapIndexedNotNull { index, value ->
                    val hour = hours.getOrNull(index) ?: return@mapIndexedNotNull null
                    Offset(
                        ChartGeometry.slotCentre(hour, ChartDrawing.HOUR_SLOTS, size.width),
                        ChartGeometry.y(value, 0.0, 1.0, plot),
                    )
                },
            stroke = LINE_WIDTH.toPx(),
        )
        drawXLabels(measurer, labelStyle, xLabels, muted, plot)
    }
}

/** DESIGN §12: the axis labels are `caption` text, measured and drawn with the current font scale. */
private fun DrawScope.drawXLabels(
    measurer: TextMeasurer,
    style: TextStyle,
    labels: List<String>,
    color: Color,
    top: Float,
) {
    if (labels.isEmpty()) return
    val step = size.width / labels.size
    labels.forEachIndexed { index, label ->
        val layout = measurer.measure(label, style)
        val centre = index * step + step / HALF_DIVISOR
        val x = (centre - layout.size.width / HALF_DIVISOR).coerceIn(0f, size.width - layout.size.width)
        drawText(layout, color, topLeft = Offset(x, top.coerceAtLeast(0f)))
    }
}

private const val HOUR_BAR_FRACTION = 0.56f
private const val HALF_DIVISOR = 2f
private const val UNHIGHLIGHTED_ALPHA = 0.45f
private val BAR_TOP_RADIUS = 3.dp
private val HASH_WIDTH = 1.dp
private val LINE_WIDTH = 2.dp

@Preview(name = "Hourly, light", showBackground = true)
@Preview(name = "Hourly, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsHourlyChartPreview() {
    HmTheme(dynamicColor = false) {
        MetricsHourlyChart(
            bars = PREVIEW_BARS,
            hours = PREVIEW_HOURS,
            maxValue = PREVIEW_MAX,
            cumulative = PREVIEW_CUMULATIVE,
            xLabels = PREVIEW_AXIS,
            description = "Steps by hour",
        )
    }
}

private val PREVIEW_BARS = listOf(BarValue(120.0), BarValue(0.0), BarValue(900.0), BarValue(200.0))
private val PREVIEW_HOURS = listOf(6, 7, 8, 9)
private const val PREVIEW_MAX = 900.0
private val PREVIEW_CUMULATIVE = listOf(0.1, 0.1, 0.9, 1.0)
private val PREVIEW_AXIS = listOf("0h", "6h", "12h", "18h", "24h")
