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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent

/**
 * The seven-day strip, in its own file so the card stays within the function threshold.
 *
 * DESIGN §12: 7 bars with 6 dp rounded tops, **today at full accent and the other days at 30 %**. A
 * missing day draws **no bar**; a real zero draws a one-pixel stub. That difference is the whole point:
 * "no data" and "0 steps" must be distinguishable at a glance, not only in a caption.
 */
@Composable
internal fun WeekChart(days: List<StepsWeekDay>) {
    val accent = hmAccent(AccentKey.STEPS)
    // A chart with no bars describes nothing: announcing "last 7 days:" would claim a week the app does
    // not have. An empty strip is the caller's empty state, not a week of zeroes.
    val description = if (days.isEmpty()) null else weekDescription(days)
    Column(modifier = Modifier.padding(top = HmSpacing.cardGap)) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(HmShape.chartHeightHero)
                    .testTag("steps.week_chart")
                    // A Canvas draws nothing a screen reader can read: without this the hero is an
                    // empty box, and the hero is the first number of the screen.
                    .semantics { description?.let { contentDescription = it } },
        ) {
            if (days.isEmpty()) return@Canvas
            // The raw count, not the formatted string: parsing the user's locale broke every bar.
            val max = (days.mapNotNull { it.count }.maxOrNull() ?: 0L).coerceAtLeast(1L)
            val gap = size.width * BAR_GAP_RATIO / days.size
            val barWidth = (size.width - gap * (days.size - 1)) / days.size
            days.forEachIndexed { index, day ->
                val value = day.count
                val height = if (value == null) 0f else (size.height * (value.toFloat() / max)).coerceAtLeast(1f)
                if (value == null) return@forEachIndexed
                val left = index * (barWidth + gap)
                val top = size.height - height
                // DESIGN §14.3: the week strip is rounded on **all four** corners, by 8 dp where the bar
                // is wide enough for it and by half the bar or half its height where it is not.
                val radius = BAR_RADIUS.toPx().coerceAtMost(barWidth / 2f).coerceAtMost(height / 2f)
                drawRoundRect(
                    color = if (day.isToday) accent else accent.copy(alpha = CARD_OTHER_DAYS_ALPHA),
                    topLeft =
                        androidx.compose.ui.geometry
                            .Offset(left, top),
                    size =
                        androidx.compose.ui.geometry
                            .Size(barWidth, height),
                    cornerRadius =
                        androidx.compose.ui.geometry
                            .CornerRadius(radius),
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

/**
 * The spoken week: every day with its count, a real zero as `0`, a missing day as "none". Built from
 * resources so both languages read naturally; an empty week still names the chart.
 */
@Composable
private fun weekDescription(days: List<StepsWeekDay>): String {
    val noData = stringResource(R.string.steps_week_day_none)
    val format = stringResource(R.string.steps_week_day_with_steps)
    val spoken =
        days.joinToString(", ") { day ->
            // A count already formatted by the mapper, or "none" when the day has no record at all.
            format.format(day.label, day.steps ?: noData)
        }
    return stringResource(R.string.steps_week_chart_description, spoken)
}

/** Gap between bars as a fraction of the chart width; 0.06 reads as separated without wasting space. */
private const val BAR_GAP_RATIO = 0.06f

/** DESIGN §3.3 and §12: the days that are not today are drawn at 30 % of the accent. */
private const val CARD_OTHER_DAYS_ALPHA = 0.30f

/** DESIGN §14.3: the week strip's corner, on all four corners. */
private val BAR_RADIUS = 8.dp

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
