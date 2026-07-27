package com.ruizurraca.healthmanager.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.analytics.SleepPhaseSlice
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.HealthRecord.SleepStageType
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.LocalAppColors
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview
import kotlin.math.max

/**
 * Indigo ramp for the sleep stages, running from the lightest tone (awake) to the
 * darkest (unknown/out of bed). [isDark] shifts the whole ramp: the dark theme starts
 * at a near-white indigo, while the light theme starts several steps darker so the
 * shallow stages stay visible against an ivory background.
 *
 * Not a composable, because the hypnogram draws these inside a DrawScope — pass
 * `LocalAppColors.current.isDark` from the calling composable.
 */
fun sleepStageColor(type: SleepStageType, isDark: Boolean): Color = if (isDark) {
    when (type) {
        SleepStageType.AWAKE -> Color(0xFFEEF2FF)      // Near-white indigo
        SleepStageType.REM -> Color(0xFF818CF8)        // Light indigo
        SleepStageType.LIGHT -> Color(0xFF6366F1)      // Indigo (AccentSleep)
        SleepStageType.DEEP -> Color(0xFF4F46E5)       // Medium-dark indigo
        SleepStageType.SLEEPING -> Color(0xFF3730A3)   // Dark indigo
        SleepStageType.OUT_OF_BED -> Color(0xFF312E81) // Deepest indigo
        SleepStageType.UNKNOWN -> Color(0xFF1E1B4B)    // Near black/purple
    }
} else {
    when (type) {
        SleepStageType.AWAKE -> Color(0xFFC7D2FE)      // Pale indigo, still visible on ivory
        SleepStageType.REM -> Color(0xFFA5B4FC)        // Light indigo
        SleepStageType.LIGHT -> Color(0xFF818CF8)      // Indigo
        SleepStageType.DEEP -> Color(0xFF6366F1)       // Medium indigo
        SleepStageType.SLEEPING -> Color(0xFF4F46E5)   // Medium-dark indigo
        SleepStageType.OUT_OF_BED -> Color(0xFF4338CA) // Dark indigo
        SleepStageType.UNKNOWN -> Color(0xFF3730A3)    // Deepest indigo
    }
}

fun sleepStageLabelRes(type: SleepStageType): Int = when (type) {
    SleepStageType.AWAKE -> R.string.sleep_stage_awake
    SleepStageType.REM -> R.string.sleep_stage_rem
    SleepStageType.LIGHT -> R.string.sleep_stage_light
    SleepStageType.DEEP -> R.string.sleep_stage_deep
    SleepStageType.SLEEPING -> R.string.sleep_stage_sleeping
    SleepStageType.OUT_OF_BED -> R.string.sleep_stage_out_of_bed
    SleepStageType.UNKNOWN -> R.string.sleep_stage_unknown
}

/**
 * Horizontal stacked proportion bar: each segment's width is the phase's share of
 * total recorded sleep, directly visualizing the proportion of each phase.
 */
@Composable
fun SleepProportionBar(
    slices: List<SleepPhaseSlice>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppColors.current.isDark
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
    ) {
        slices.forEach { slice ->
            Box(
                modifier = Modifier
                    .weight(max(0.0001f, slice.fraction))
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(sleepStageColor(slice.type, isDark))
            )
        }
    }
}

/**
 * Hypnogram: the chronological progression of sleep phases through the night.
 * Each stage is drawn at a vertical "depth" (awake at top, deep at bottom), giving
 * the classic sleep-cycle waveform.
 */
@Composable
fun SleepHypnogram(
    stages: List<HealthRecord.SleepStage>,
    modifier: Modifier = Modifier
) {
    if (stages.isEmpty()) return

    // Vertical ordering of lanes, top (awake) to bottom (deep).
    val laneOrder = listOf(
        SleepStageType.AWAKE,
        SleepStageType.REM,
        SleepStageType.LIGHT,
        SleepStageType.SLEEPING,
        SleepStageType.DEEP,
        SleepStageType.OUT_OF_BED,
        SleepStageType.UNKNOWN
    )
    val laneIndex = laneOrder.withIndex().associate { (i, t) -> t to i }
    val lanes = laneOrder.size

    val sorted = stages.sortedBy { it.startTime }
    val rangeStart = sorted.first().startTime.toEpochMilli()
    val rangeEnd = sorted.last().endTime.toEpochMilli()
    val totalSpan = max(1L, rangeEnd - rangeStart)
    val isDark = LocalAppColors.current.isDark

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
    ) {
        val laneH = size.height / lanes
        val barH = laneH * 0.55f
        for (stage in sorted) {
            val lane = laneIndex[stage.type] ?: continue
            val x0 =
                ((stage.startTime.toEpochMilli() - rangeStart).toFloat() / totalSpan) * size.width
            val x1 =
                ((stage.endTime.toEpochMilli() - rangeStart).toFloat() / totalSpan) * size.width
            val y = lane * laneH + (laneH - barH) / 2f
            drawRoundRect(
                color = sleepStageColor(stage.type, isDark),
                topLeft = Offset(x0, y),
                size = Size(max(2f, x1 - x0), barH),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

@Composable
fun SleepPhaseLegendRow(slice: SleepPhaseSlice) {
    val isDark = LocalAppColors.current.isDark
    val durationText = run {
        val h = slice.minutes / 60
        val m = slice.minutes % 60
        if (h > 0) {
            stringResource(R.string.format_duration_hours_minutes, h, m)
        } else {
            stringResource(R.string.format_duration_minutes, m)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(sleepStageColor(slice.type, isDark))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            stringResource(sleepStageLabelRes(slice.type)),
            color = OnSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(
            durationText,
            color = OnSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            "${(slice.fraction * 100).toInt()}%",
            color = OnSurfaceVariant,
            fontSize = 14.sp,
            modifier = Modifier.width(44.dp)
        )
    }
}

private val previewSlices = listOf(
    SleepPhaseSlice(SleepStageType.AWAKE, 25, 0.06f),
    SleepPhaseSlice(SleepStageType.REM, 95, 0.22f),
    SleepPhaseSlice(SleepStageType.LIGHT, 210, 0.49f),
    SleepPhaseSlice(SleepStageType.DEEP, 100, 0.23f)
)

private fun previewStages(): List<HealthRecord.SleepStage> {
    val base = java.time.Instant.parse("2026-05-10T23:00:00Z")
    val plan = listOf(
        SleepStageType.AWAKE to 15L,
        SleepStageType.LIGHT to 60L,
        SleepStageType.DEEP to 50L,
        SleepStageType.LIGHT to 40L,
        SleepStageType.REM to 35L,
        SleepStageType.LIGHT to 55L,
        SleepStageType.DEEP to 30L,
        SleepStageType.REM to 40L,
        SleepStageType.AWAKE to 10L
    )
    var cursor = base
    return plan.map { (type, minutes) ->
        val end = cursor.plusSeconds(minutes * 60)
        HealthRecord.SleepStage(type, cursor, end, minutes).also { cursor = end }
    }
}

@LightDarkPreview
@Composable
private fun SleepProportionBarPreview() {
    ThemedPreview {
        SleepProportionBar(slices = previewSlices, modifier = Modifier.padding(16.dp))
    }
}

@LightDarkPreview
@Composable
private fun SleepHypnogramPreview() {
    ThemedPreview {
        SleepHypnogram(stages = previewStages(), modifier = Modifier.padding(16.dp))
    }
}

@LightDarkPreview
@Composable
private fun SleepPhaseLegendRowPreview() {
    ThemedPreview {
        Column(modifier = Modifier.padding(16.dp)) {
            previewSlices.forEach { SleepPhaseLegendRow(it) }
        }
    }
}
