package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.ruizurraca.healthmanager.core.designsystem.hmAccent

/**
 * DESIGN §12, trend: three gridlines with their [yLabels] (`[min, mid, max]`), a 2 dp line with 3 dp
 * dots, a vertical fill from the accent at 22 % to transparent (the list only), an optional dashed line
 * at [dashedAt] in the accent at 35 %, and the first and last entry of [xLabels] below. A `null` point
 * breaks the stroke: two readings a week apart must not be joined as if everything in between was
 * measured.
 */
@Composable
fun MetricsTrendChart(
    points: List<LinePoint?>,
    yMin: Double,
    yMax: Double,
    yLabels: List<String>,
    xLabels: List<String>,
    description: String,
    modifier: Modifier = Modifier,
    accent: AccentKey = AccentKey.HEART_RATE,
    fill: Boolean = false,
    dashedAt: Double? = null,
    showDots: Boolean = false,
) {
    val accentColor = hmAccent(accent)
    val grid = MaterialTheme.colorScheme.outline
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val axisStyle = MaterialTheme.typography.bodyMedium
    val measurer = rememberTextMeasurer()
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(HmShape.chartHeightTrend)
                .testTag("metrics.chart.trend")
                .clearAndSetSemantics { contentDescription = description },
    ) {
        drawTrendFrame(measurer, axisStyle, yLabels, grid, muted)
        val band = labelBand(axisStyle, measurer)
        val plot = (size.height - band).coerceAtLeast(1f)
        val widest = yLabels.maxOfOrNull { measurer.measure(it, axisStyle).size.width }?.toFloat() ?: 0f
        val plotLeft = (widest + ChartDrawing.plotGap.toPx()).coerceAtMost(size.width / 2f)
        dashedAt?.let { value ->
            drawLine(
                color = accentColor.copy(alpha = DASHED_ALPHA),
                start = Offset(plotLeft, ChartGeometry.y(value, yMin, yMax, plot)),
                end = Offset(size.width, ChartGeometry.y(value, yMin, yMax, plot)),
                strokeWidth = HASH_WIDTH.toPx(),
                pathEffect = dash(),
            )
        }
        points.toSegments().forEach { segment ->
            val offsets =
                segment.map {
                    Offset(
                        x = plotLeft + it.x.coerceIn(0f, 1f) * (size.width - plotLeft),
                        y = ChartGeometry.y(it.y, yMin, yMax, plot),
                    )
                }
            if (fill && offsets.size > 1) drawFill(offsets, accentColor, plot)
            drawPolyline(color = accentColor, points = offsets, stroke = LINE_WIDTH.toPx())
            if (showDots) {
                offsets.forEach { drawCircle(color = accentColor, radius = DOT_RADIUS.toPx(), center = it) }
            }
        }
        drawDateLabels(measurer, axisStyle, xLabels, muted, plotLeft)
    }
}

private fun DrawScope.drawFill(
    offsets: List<Offset>,
    color: Color,
    plot: Float,
) {
    val path = Path()
    path.moveTo(offsets.first().x, plot)
    offsets.forEach { path.lineTo(it.x, it.y) }
    path.lineTo(offsets.last().x, plot)
    path.close()
    drawPath(
        path = path,
        brush =
            Brush.verticalGradient(
                listOf(color.copy(alpha = FILL_ALPHA), color.copy(alpha = 0f)),
                startY = 0f,
                endY = plot,
            ),
    )
}

/** DESIGN §12: the three gridlines and their labels sit at the top, the middle and the bottom. */
private fun DrawScope.drawTrendFrame(
    measurer: TextMeasurer,
    style: TextStyle,
    yLabels: List<String>,
    grid: Color,
    labelColor: Color,
) {
    if (yLabels.size < GRIDLINE_LABELS) return
    val band = labelBand(style, measurer)
    val plot = (size.height - band).coerceAtLeast(1f)
    val widest = yLabels.maxOfOrNull { measurer.measure(it, style).size.width }?.toFloat() ?: 0f
    val plotLeft = (widest + ChartDrawing.plotGap.toPx()).coerceAtMost(size.width / 2f)
    yLabels.forEachIndexed { index, label ->
        val y =
            when (index) {
                TOP_GRIDLINE -> 0f
                MIDDLE_GRIDLINE -> plot / HALF_DIVISOR
                else -> plot
            }
        drawLine(
            color = grid,
            start = Offset(plotLeft, y),
            end = Offset(size.width, y),
            strokeWidth = HASH_WIDTH.toPx(),
        )
        val layout = measurer.measure(label, style)
        val top = (y - layout.size.height / HALF_DIVISOR).coerceIn(0f, plot)
        val labelLeft = (plotLeft - ChartDrawing.plotGap.toPx() - layout.size.width).coerceAtLeast(0f)
        drawText(
            textLayoutResult = layout,
            color = labelColor,
            topLeft = Offset(labelLeft, top),
        )
    }
}

private fun DrawScope.drawDateLabels(
    measurer: TextMeasurer,
    style: TextStyle,
    xLabels: List<String>,
    color: Color,
    plotLeft: Float,
) {
    if (xLabels.isEmpty()) return
    val first = measurer.measure(xLabels.first(), style)
    drawText(first, color, topLeft = Offset(plotLeft, size.height - first.size.height))
    xLabels.lastOrNull()?.let { label ->
        val layout = measurer.measure(label, style)
        drawText(layout, color, topLeft = Offset(size.width - layout.size.width, size.height - layout.size.height))
    }
}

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

private const val GRIDLINE_LABELS = 3
private const val TOP_GRIDLINE = 0
private const val MIDDLE_GRIDLINE = 1
private const val HALF_DIVISOR = 2f
private const val DASHED_ALPHA = 0.35f
private const val FILL_ALPHA = 0.22f
private val HASH_WIDTH = 1.dp
private val LINE_WIDTH = 2.dp
private val DOT_RADIUS = 3.dp

@Preview(name = "Trend, light", showBackground = true)
@Preview(name = "Trend, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsTrendChartPreview() {
    HmTheme(dynamicColor = false) {
        MetricsTrendChart(
            points = PREVIEW_POINTS,
            yMin = PREVIEW_MIN,
            yMax = PREVIEW_MAX,
            yLabels = PREVIEW_Y_LABELS,
            xLabels = PREVIEW_X_LABELS,
            description = "Weight",
            accent = AccentKey.WEIGHT,
            fill = true,
            dashedAt = PREVIEW_LATEST,
            showDots = true,
        )
    }
}

private val PREVIEW_POINTS =
    listOf(LinePoint(0f, 72.0), LinePoint(0.5f, 71.2), null, LinePoint(1f, 71.8))
private const val PREVIEW_MIN = 70.0
private const val PREVIEW_MAX = 73.0
private const val PREVIEW_LATEST = 71.8
private val PREVIEW_Y_LABELS = listOf("70.0", "71.5", "73.0")
private val PREVIEW_X_LABELS = listOf("1 Dec", "24 Dec")
