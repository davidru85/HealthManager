package com.ruizurraca.healthmanager.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.LocalAppColors
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Heart-rate trace for a single exercise activity.
 *
 * Plots each [HealthRecord.HeartRateSample] as a point on a continuous line,
 * with the X axis spanning the activity's elapsed time ([start]..[end]) and the
 * Y axis scaled to the bpm range seen during the activity. Min / avg / max are
 * summarised below the chart.
 */
@Composable
fun ActivityHeartRateChart(
    samples: List<HealthRecord.HeartRateSample>,
    start: Instant,
    end: Instant,
    modifier: Modifier = Modifier
) {
    // Palette values are read here so the non-composable DrawScope below can capture them.
    val palette = LocalAppColors.current
    val lineColor = palette.accentHeartRate
    val axisColor = palette.chartAxis
    val labelArgb = palette.chartLabel.toArgb()

    Column(modifier = modifier) {
        if (samples.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.chart_hr_no_activity_readings),
                    color = OnSurfaceVariant,
                    fontSize = 13.sp
                )
            }
            return@Column
        }

        val bpms = samples.map { it.bpm }
        val avgBpm = bpms.average().toInt()
        val dataMin = bpms.min()
        val dataMax = bpms.max()
        val yMin = floor((dataMin - 5).toDouble()).toFloat().coerceAtLeast(0f)
        val yMax =
            ceil((dataMax + 5).toDouble()).toFloat().let { if (it > yMin) it else yMin + 10f }
        val ySpan = yMax - yMin

        // X axis spans the full activity window so the trace reflects real timing.
        val spanMillis = Duration.between(start, end).toMillis().coerceAtLeast(1L)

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
                val leftPad = 48f
                val rightPad = 8f
                val topPad = 16f
                val bottomPad = 24f
                val chartW = size.width - leftPad - rightPad
                val chartH = size.height - topPad - bottomPad
                val baseY = topPad + chartH

                fun xForTime(t: Instant): Float {
                    val frac = Duration.between(start, t).toMillis().toFloat() / spanMillis
                    return leftPad + frac.coerceIn(0f, 1f) * chartW
                }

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

                // Heart-rate line across the activity.
                val path = Path()
                samples.forEachIndexed { index, sample ->
                    val x = xForTime(sample.time)
                    val y = yForBpm(sample.bpm)
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path = path, color = lineColor, style = Stroke(width = 4f))

                // Start / end time labels on the X axis.
                val xTextPaint = android.graphics.Paint().apply {
                    color = labelArgb
                    textSize = 22f
                    isAntiAlias = true
                }
                val zone = ZoneId.systemDefault()
                val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(zone)
                xTextPaint.textAlign = android.graphics.Paint.Align.LEFT
                drawContext.canvas.nativeCanvas.drawText(
                    timeFormatter.format(start), leftPad, baseY + 20f, xTextPaint
                )
                xTextPaint.textAlign = android.graphics.Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(
                    timeFormatter.format(end), leftPad + chartW, baseY + 20f, xTextPaint
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            HeartRateStat(stringResource(R.string.chart_hr_min), dataMin)
            HeartRateStat(stringResource(R.string.chart_hr_avg_short), avgBpm)
            HeartRateStat(stringResource(R.string.chart_hr_max), dataMax)
        }
    }
}

@Composable
private fun HeartRateStat(label: String, bpm: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = OnSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            stringResource(R.string.format_bpm, bpm),
            color = OnSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@LightDarkPreview
@Composable
private fun ActivityHeartRateChartPreview() {
    ThemedPreview {
        val start = Instant.parse("2026-05-10T08:00:00Z")
        val end = Instant.parse("2026-05-10T08:30:00Z")
        val samples = (0..30 step 2).map { min ->
            HealthRecord.HeartRateSample(
                time = start.plusSeconds(min * 60L),
                bpm = 90 + (min * 2) % 60
            )
        }
        ActivityHeartRateChart(
            samples = samples,
            start = start,
            end = end,
            modifier = Modifier.width(360.dp)
        )
    }
}

@LightDarkPreview
@Composable
private fun ActivityHeartRateChartEmptyPreview() {
    ThemedPreview {
        val start = Instant.parse("2026-05-10T08:00:00Z")
        ActivityHeartRateChart(
            samples = emptyList(),
            start = start,
            end = start.plusSeconds(1800),
            modifier = Modifier.width(360.dp)
        )
    }
}
