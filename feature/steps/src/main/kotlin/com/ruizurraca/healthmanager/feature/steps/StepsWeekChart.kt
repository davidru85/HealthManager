package com.ruizurraca.healthmanager.feature.steps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmAccents
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent

/**
 * The seven-day strip, in its own file so the card stays within the function threshold.
 *
 * A missing day draws **no bar**; a real zero draws a one-pixel stub. That difference is the whole
 * point: "no data" and "0 steps" must be distinguishable at a glance, not only in a caption.
 */
@Composable
internal fun WeekChart(days: List<StepsWeekDay>) {
    val accent = hmAccent(AccentKey.STEPS)
    Column(modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp)) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(HmShape.CHART_HEIGHT.dp)
                    .testTag("steps.week_chart"),
        ) {
            if (days.isEmpty()) return@Canvas
            // The raw count, not the formatted string: parsing the user's locale broke every bar.
            val max = (days.mapNotNull { it.count }.maxOrNull() ?: 0L).coerceAtLeast(1L)
            val gap = size.width * BAR_GAP_RATIO / days.size
            val barWidth = (size.width - gap * (days.size - 1)) / days.size
            days.forEachIndexed { index, day ->
                val value = day.count
                val height = if (value == null) 0f else (size.height * (value.toFloat() / max)).coerceAtLeast(1f)
                drawRect(
                    color = if (day.isToday) accent else accent.copy(alpha = HmAccents.CARD_BORDER_ALPHA),
                    topLeft = Offset(index * (barWidth + gap), size.height - height),
                    size = Size(barWidth, height),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEach { day ->
                Text(
                    text = day.label,
                    style = HmType.caption,
                    color = if (day.isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Gap between bars as a fraction of the chart width; 0.06 reads as separated without wasting space. */
private const val BAR_GAP_RATIO = 0.06f

@androidx.compose.ui.tooling.preview.Preview(name = "Week chart", showBackground = true)
@Composable
private fun WeekChartPreview() {
    com.ruizurraca.healthmanager.core.designsystem.HmTheme {
        WeekChart(
            days =
                listOf(
                    StepsWeekDay(label = "M", steps = "4,000", isToday = false, count = 4_000),
                    StepsWeekDay(label = "T", steps = null, isToday = false),
                    StepsWeekDay(label = "W", steps = "9,500", isToday = true, count = 9_500),
                ),
        )
    }
}
