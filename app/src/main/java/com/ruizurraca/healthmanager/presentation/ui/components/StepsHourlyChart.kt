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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.ui.theme.AccentSteps
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import kotlin.math.max

private val BarColor = AccentSteps
private val BarColorTop = Color(0xFF5C8DFF)
private val CumulativeColor = Color(0xFFFBBF24)
private val AsymptoteColor = Color(0xFFEF4444)
private val AxisColor = Color(0xFF334155)
private val LabelColor = OnSurfaceVariant

/**
 * 24-hour time-series chart of step activity for a single day.
 *
 * - Bars show the per-hour step count (the distribution / density across the day).
 * - The amber curve is the cumulative accumulation of steps over the 24 hours,
 *   which flattens as activity stops.
 * - The horizontal dashed "asymptote" marks the day's total step count — the
 *   value the cumulative curve approaches and never exceeds.
 * - The vertical dashed line marks the end of the 24-hour time frame.
 */
@Composable
fun StepsHourlyChart(
    hourly: LongArray,
    cumulative: LongArray,
    totalSteps: Long,
    modifier: Modifier = Modifier
) {
    val maxHourly = max(1L, hourly.maxOrNull() ?: 1L)
    val maxCumulative = max(1L, totalSteps)

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(220.dp)) {
                val leftPad = 8f
                val rightPad = 8f
                val topPad = 24f
                val bottomPad = 24f
                val chartW = size.width - leftPad - rightPad
                val chartH = size.height - topPad - bottomPad
                val baseY = topPad + chartH
                val slot = chartW / 24f

                // Baseline (x-axis)
                drawLine(
                    color = AxisColor,
                    start = Offset(leftPad, baseY),
                    end = Offset(leftPad + chartW, baseY),
                    strokeWidth = 2f
                )

                // Hourly bars
                val barWidth = slot * 0.6f
                for (hour in 0 until 24) {
                    val value = hourly[hour]
                    if (value <= 0) continue
                    val barH = (value.toFloat() / maxHourly.toFloat()) * chartH
                    val x = leftPad + hour * slot + (slot - barWidth) / 2f
                    drawRoundRect(
                        color = BarColor,
                        topLeft = Offset(x, baseY - barH),
                        size = androidx.compose.ui.geometry.Size(barWidth, barH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = BarColorTop,
                        topLeft = Offset(x, baseY - barH),
                        size = androidx.compose.ui.geometry.Size(barWidth, max(2f, barH * 0.12f)),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                    )
                }

                // Horizontal asymptote: total steps for the day.
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                drawLine(
                    color = AsymptoteColor,
                    start = Offset(leftPad, topPad),
                    end = Offset(leftPad + chartW, topPad),
                    strokeWidth = 2f,
                    pathEffect = dash
                )

                // Vertical asymptote: the end of the 24-hour time frame.
                drawLine(
                    color = AsymptoteColor.copy(alpha = 0.6f),
                    start = Offset(leftPad + chartW, topPad),
                    end = Offset(leftPad + chartW, baseY),
                    strokeWidth = 2f,
                    pathEffect = dash
                )

                // Cumulative accumulation curve (scaled to the total/asymptote).
                val path = Path()
                var started = false
                for (hour in 0 until 24) {
                    val cx = leftPad + (hour + 0.5f) * slot
                    val cy = baseY - (cumulative[hour].toFloat() / maxCumulative.toFloat()) * chartH
                    if (!started) {
                        path.moveTo(leftPad, baseY)
                        path.lineTo(cx, cy)
                        started = true
                    } else {
                        path.lineTo(cx, cy)
                    }
                }
                if (started) {
                    drawPath(
                        path = path,
                        color = CumulativeColor,
                        style = Stroke(width = 4f)
                    )
                }

                // Hour axis labels at 0 / 6 / 12 / 18 / 24.
                val textPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#A0A0A8")
                    textSize = 22f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                }
                for (hour in listOf(0, 6, 12, 18, 24)) {
                    val x = leftPad + hour * slot
                    drawContext.canvas.nativeCanvas.drawText(
                        "${hour}h",
                        x,
                        baseY + 20f,
                        textPaint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LegendDot(BarColor, stringResource(R.string.chart_steps_hourly))
            LegendDot(CumulativeColor, stringResource(R.string.chart_steps_cumulative))
            LegendDot(AsymptoteColor, stringResource(R.string.chart_steps_total, totalSteps))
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
        androidx.compose.material3.Text(
            text = label,
            color = LabelColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF1B1B23)
@Composable
private fun StepsHourlyChartPreview() {
    val hourly = LongArray(24)
    listOf(7 to 800L, 8 to 1500L, 12 to 1200L, 13 to 900L, 18 to 2200L, 19 to 1800L, 21 to 600L)
        .forEach { (h, v) -> hourly[h] = v }
    val cumulative = LongArray(24)
    var running = 0L
    for (i in 0 until 24) { running += hourly[i]; cumulative[i] = running }
    StepsHourlyChart(
        hourly = hourly,
        cumulative = cumulative,
        totalSteps = running,
        modifier = Modifier.padding(16.dp)
    )
}
