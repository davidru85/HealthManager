package com.ruizurraca.healthmanager.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.analytics.HourlyHeartRate
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.LocalAppColors
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview
import kotlin.math.ceil
import kotlin.math.floor

/**
 * 24-hour time-series chart of heart rate for a single day.
 *
 * - The red line connects each hour's average bpm across the day.
 * - The shaded band behind it spans that hour's min–max bpm range.
 * - Dots mark the hourly averages; the Y axis is scaled to the day's bpm range.
 */
@Composable
fun HeartRateHourlyChart(
    hourly: List<HourlyHeartRate>,
    modifier: Modifier = Modifier
) {
    // Palette values are read here so the non-composable DrawScope below can capture them.
    val palette = LocalAppColors.current
    val lineColor = palette.accentHeartRate
    val pointColor = palette.accentHeartRate
    val rangeColor = palette.accentHeartRate.copy(alpha = 0.2f)
    val axisColor = palette.chartAxis
    val labelArgb = palette.chartLabel.toArgb()

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            if (hourly.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(R.string.chart_hr_no_readings),
                        color = OnSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
                return@Box
            }

            // Y bounds from the recorded min/max, padded so the line isn't glued to edges.
            val dataMin = hourly.minOf { it.minBpm }
            val dataMax = hourly.maxOf { it.maxBpm }
            val yMin = floor((dataMin - 5).toDouble()).toFloat().coerceAtLeast(0f)
            val yMax =
                ceil((dataMax + 5).toDouble()).toFloat().let { if (it > yMin) it else yMin + 10f }
            val ySpan = yMax - yMin

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                val leftPad = 48f
                val rightPad = 8f
                val topPad = 16f
                val bottomPad = 24f
                val chartW = size.width - leftPad - rightPad
                val chartH = size.height - topPad - bottomPad
                val baseY = topPad + chartH
                val slot = chartW / 24f

                fun xForHour(hour: Int): Float = leftPad + (hour + 0.5f) * slot
                fun yForBpm(bpm: Int): Float = baseY - ((bpm - yMin) / ySpan) * chartH

                // Baseline (x-axis)
                drawLine(
                    color = axisColor,
                    start = Offset(leftPad, baseY),
                    end = Offset(leftPad + chartW, baseY),
                    strokeWidth = 2f
                )

                // Horizontal grid lines + Y labels at min / mid / max.
                val yTextPaint = android.graphics.Paint().apply {
                    color = labelArgb
                    textSize = 22f
                    textAlign = android.graphics.Paint.Align.RIGHT
                    isAntiAlias = true
                }
                for (frac in listOf(0f, 0.5f, 1f)) {
                    val bpm = (yMin + ySpan * frac)
                    val y = baseY - frac * chartH
                    drawLine(
                        color = axisColor.copy(alpha = 0.5f),
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + chartW, y),
                        strokeWidth = 1f
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "${bpm.toInt()}",
                        leftPad - 8f,
                        y + 8f,
                        yTextPaint
                    )
                }

                // Min–max range band per hour (drawn behind the average line).
                for (point in hourly) {
                    val x = xForHour(point.hour)
                    drawLine(
                        color = rangeColor,
                        start = Offset(x, yForBpm(point.minBpm)),
                        end = Offset(x, yForBpm(point.maxBpm)),
                        strokeWidth = slot * 0.5f
                    )
                }

                // Average bpm line across the day.
                val path = Path()
                hourly.forEachIndexed { index, point ->
                    val x = xForHour(point.hour)
                    val y = yForBpm(point.avgBpm)
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path = path, color = lineColor, style = Stroke(width = 4f))

                // Average dots.
                for (point in hourly) {
                    drawCircle(
                        color = pointColor,
                        radius = 4f,
                        center = Offset(xForHour(point.hour), yForBpm(point.avgBpm))
                    )
                }

                // Hour axis labels at 0 / 6 / 12 / 18 / 24.
                val xTextPaint = android.graphics.Paint().apply {
                    color = labelArgb
                    textSize = 22f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                }
                for (hour in listOf(0, 6, 12, 18, 24)) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "${hour}h",
                        leftPad + hour * slot,
                        baseY + 20f,
                        xTextPaint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LegendDot(lineColor, stringResource(R.string.chart_hr_avg))
            LegendDot(pointColor.copy(alpha = 0.5f), stringResource(R.string.chart_hr_range))
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = OnSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@LightDarkPreview
@Composable
private fun HeartRateHourlyChartPreview() {
    ThemedPreview {
        val sample = listOf(
            HourlyHeartRate(0, 58, 52, 64, 12),
            HourlyHeartRate(1, 55, 50, 60, 10),
            HourlyHeartRate(6, 62, 55, 70, 14),
            HourlyHeartRate(8, 78, 65, 95, 20),
            HourlyHeartRate(12, 84, 70, 110, 22),
            HourlyHeartRate(15, 92, 74, 128, 18),
            HourlyHeartRate(18, 105, 80, 140, 24),
            HourlyHeartRate(21, 72, 64, 88, 16),
            HourlyHeartRate(23, 61, 54, 70, 11)
        )
        HeartRateHourlyChart(hourly = sample, modifier = Modifier.padding(16.dp))
    }
}

@LightDarkPreview
@Composable
private fun HeartRateHourlyChartEmptyPreview() {
    ThemedPreview {
        HeartRateHourlyChart(hourly = emptyList(), modifier = Modifier.padding(16.dp))
    }
}
