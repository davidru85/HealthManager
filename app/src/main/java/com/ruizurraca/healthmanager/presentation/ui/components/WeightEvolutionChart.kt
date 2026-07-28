package com.ruizurraca.healthmanager.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.analytics.WeightSeries
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.LocalAppColors
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

private val monthFormatter: DateTimeFormatter
    get() = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())


/**
 * Line chart of body-weight evolution across the last year.
 *
 * - The emerald line connects one point per day (multiple same-day measurements
 *   are pre-averaged by [com.ruizurraca.healthmanager.domain.analytics.WeightAnalytics]).
 * - Points are positioned on the X axis by their calendar date, so gaps between
 *   sparse measurements are shown to scale.
 * - The Y axis spans the recorded min/max (padded by 1 kg) and is labelled with
 *   those bounds; month abbreviations label the X axis.
 */
@Composable
fun WeightEvolutionChart(
    series: WeightSeries,
    modifier: Modifier = Modifier
) {
    if (series.isEmpty) return

    // Y bounds padded by 1 kg, with a guard so a flat series still has height.
    val rawMin = floor(series.minKg - 1.0)
    val rawMax = ceil(series.maxKg + 1.0)
    val yMin = rawMin
    val yMax = if (rawMax > rawMin) rawMax else rawMin + 2.0
    val ySpan = yMax - yMin

    val points = series.points
    val firstDay = points.first().date.toEpochDay()
    val lastDay = points.last().date.toEpochDay()
    val daySpan = (lastDay - firstDay).coerceAtLeast(1L)

    // Palette values are read here so the non-composable DrawScope below can capture them.
    val palette = LocalAppColors.current
    val lineColor = palette.accentWeight
    val pointColor = palette.accentWeight
    val areaTop = palette.accentWeight.copy(alpha = 0.25f)
    val areaBottom = palette.accentWeight.copy(alpha = 0f)
    val gridColor = palette.chartGrid
    val labelArgb = palette.chartLabel.toArgb()

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                val leftPad = 56f
                val rightPad = 12f
                val topPad = 16f
                val bottomPad = 28f
                val chartW = size.width - leftPad - rightPad
                val chartH = size.height - topPad - bottomPad
                val baseY = topPad + chartH

                fun xFor(epochDay: Long): Float =
                    leftPad + ((epochDay - firstDay).toFloat() / daySpan.toFloat()) * chartW

                fun yFor(kg: Double): Float =
                    (baseY - ((kg - yMin) / ySpan).toFloat() * chartH)

                // Horizontal grid lines + Y labels at min / mid / max.
                val textPaint = android.graphics.Paint().apply {
                    color = labelArgb
                    textSize = 22f
                    isAntiAlias = true
                }
                val yTextPaint = android.graphics.Paint(textPaint).apply {
                    textAlign = android.graphics.Paint.Align.RIGHT
                }
                for (frac in listOf(0f, 0.5f, 1f)) {
                    val kg = yMin + (yMax - yMin) * frac
                    val y = yFor(kg)
                    drawLine(
                        color = gridColor,
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + chartW, y),
                        strokeWidth = 1f
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        String.format(Locale.US, "%.0f", kg),
                        leftPad - 10f,
                        y + 8f,
                        yTextPaint
                    )
                }

                // Build the line path (and a matching closed path for the gradient fill).
                val linePath = Path()
                val fillPath = Path()
                points.forEachIndexed { index, p ->
                    val x = xFor(p.date.toEpochDay())
                    val y = yFor(p.weightKg)
                    if (index == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, baseY)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(xFor(lastDay), baseY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(areaTop, areaBottom),
                        startY = topPad,
                        endY = baseY
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 4f)
                )

                // Data points (only mark them when sparse enough to stay readable).
                if (points.size <= 60) {
                    points.forEach { p ->
                        drawCircle(
                            color = pointColor,
                            radius = 4f,
                            center = Offset(xFor(p.date.toEpochDay()), yFor(p.weightKg))
                        )
                    }
                }

                // Dashed line at the latest weight for quick reference.
                series.latestKg?.let { latest ->
                    val y = yFor(latest)
                    drawLine(
                        color = lineColor.copy(alpha = 0.4f),
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + chartW, y),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }

                // X labels: first and last month in the window.
                val xTextPaint = android.graphics.Paint(textPaint).apply {
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                drawContext.canvas.nativeCanvas.drawText(
                    points.first().date.format(monthFormatter).replaceFirstChar { it.uppercase() },
                    xFor(firstDay),
                    baseY + 22f,
                    xTextPaint
                )
                if (daySpan > 1) {
                    drawContext.canvas.nativeCanvas.drawText(
                        points.last().date.format(monthFormatter)
                            .replaceFirstChar { it.uppercase() },
                        xFor(lastDay),
                        baseY + 22f,
                        xTextPaint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            series.latestKg?.let {
                Stat(
                    stringResource(R.string.chart_weight_actual),
                    stringResource(R.string.format_weight, it)
                )
            }
            Stat(
                stringResource(R.string.chart_weight_min),
                stringResource(R.string.format_weight, series.minKg)
            )
            Stat(
                stringResource(R.string.chart_weight_max),
                stringResource(R.string.format_weight, series.maxKg)
            )
            series.changeKg?.let {
                val sign = if (it > 0) "+" else ""
                Stat(
                    stringResource(R.string.chart_weight_change),
                    stringResource(R.string.format_weight_change, sign, it)
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(
            text = label,
            color = OnSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(text = value, color = OnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@LightDarkPreview
@Composable
private fun WeightEvolutionChartPreview() {
    ThemedPreview {
        val start = java.time.LocalDate.of(2025, 7, 1)
        val sample = listOf(82.4, 82.0, 81.1, 81.6, 80.3, 79.8, 80.1, 79.2, 78.9, 78.4, 78.7, 77.9)
        val points = sample.mapIndexed { i, kg ->
            com.ruizurraca.healthmanager.domain.analytics.WeightPoint(
                start.plusMonths(i.toLong()),
                kg
            )
        }
        WeightEvolutionChart(
            series = WeightSeries(points = points, minKg = sample.min(), maxKg = sample.max()),
            modifier = Modifier.padding(16.dp)
        )
    }
}
