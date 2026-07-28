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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.analytics.DailySleepDuration
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.LocalAppColors
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private val dayFormatter: DateTimeFormatter
    get() = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())

/**
 * Bar chart of total sleep duration over the last 7 days, one bar per day (oldest
 * on the left). Bar height is proportional to the day's total sleep in minutes;
 * days without sleep render as a short muted placeholder. The weekday label sits
 * under each bar and the hours value above it.
 */
@Composable
fun SleepDurationBarChart(
    days: List<DailySleepDuration>,
    modifier: Modifier = Modifier
) {
    if (days.isEmpty()) return

    val maxMinutes = max(1L, days.maxOf { it.totalMinutes })
    val avgMinutes = days.filter { it.hasData }
        .map { it.totalMinutes }
        .let { if (it.isEmpty()) 0L else it.average().roundToInt().toLong() }

    val hoursFormat = stringResource(R.string.format_hours_value)

    // Palette values are read here so the non-composable DrawScope below can capture them.
    val palette = LocalAppColors.current
    val barColor = palette.accentSleep
    val barCapColor = palette.accentSleep.copy(alpha = 0.75f)
    val emptyBarColor = palette.chartEmptyBar
    val axisColor = palette.chartAxis
    val valueTextArgb = palette.onSurface.toArgb()
    val dayTextArgb = palette.chartLabel.toArgb()

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                val leftPad = 8f
                val rightPad = 8f
                val topPad = 28f
                val bottomPad = 28f
                val chartW = size.width - leftPad - rightPad
                val chartH = size.height - topPad - bottomPad
                val baseY = topPad + chartH
                val slot = chartW / days.size

                // Baseline (x-axis)
                drawLine(
                    color = axisColor,
                    start = Offset(leftPad, baseY),
                    end = Offset(leftPad + chartW, baseY),
                    strokeWidth = 2f
                )

                val barWidth = slot * 0.55f
                val valuePaint = android.graphics.Paint().apply {
                    color = valueTextArgb
                    textSize = 24f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                    isFakeBoldText = true
                }
                val dayPaint = android.graphics.Paint().apply {
                    color = dayTextArgb
                    textSize = 22f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                }

                days.forEachIndexed { index, day ->
                    val centerX = leftPad + index * slot + slot / 2f
                    val left = centerX - barWidth / 2f

                    if (day.hasData) {
                        val barH = (day.totalMinutes.toFloat() / maxMinutes.toFloat()) * chartH
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, baseY - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = barCapColor,
                            topLeft = Offset(left, baseY - barH),
                            size = Size(barWidth, max(3f, barH * 0.1f)),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        // Hours value above the bar (e.g. "7.5h").
                        val hours = day.totalMinutes / 60f
                        val formattedHours = String.format(Locale.getDefault(), hoursFormat, hours)
                        drawContext.canvas.nativeCanvas.drawText(
                            formattedHours,
                            centerX,
                            baseY - barH - 8f,
                            valuePaint
                        )
                    } else {
                        // Muted placeholder stub for a day without sleep.
                        drawRoundRect(
                            color = emptyBarColor,
                            topLeft = Offset(left, baseY - 6f),
                            size = Size(barWidth, 6f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }

                    // Weekday label under each bar.
                    val label = day.date.format(dayFormatter)
                        .replaceFirstChar { it.uppercase() }
                        .removeSuffix(".")
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        centerX,
                        baseY + 22f,
                        dayPaint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Stat(stringResource(R.string.chart_sleep_avg), formatDuration(avgMinutes))
            Stat(
                stringResource(R.string.chart_sleep_best),
                formatDuration(days.maxOf { it.totalMinutes })
            )
        }
    }
}

@Composable
private fun formatDuration(minutes: Long): String {
    if (minutes <= 0) return stringResource(R.string.no_data_placeholder)
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) {
        stringResource(R.string.format_duration_hours_minutes, h, m)
    } else {
        stringResource(R.string.format_duration_minutes, m)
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
private fun SleepDurationBarChartPreview() {
    ThemedPreview {
        val start = java.time.LocalDate.of(2026, 5, 26)
        val minutes = listOf(450L, 0L, 410L, 480L, 395L, 510L, 460L)
        val days = minutes.mapIndexed { i, m -> DailySleepDuration(start.plusDays(i.toLong()), m) }
        SleepDurationBarChart(days = days, modifier = Modifier.padding(16.dp))
    }
}
