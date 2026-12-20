package com.ruizurraca.healthmanager.feature.metrics.sleep

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.SleepListContent
import com.ruizurraca.healthmanager.core.domain.usecase.SleepListEntry
import java.time.Duration
import java.time.LocalDate

/** One row of the sleep list: its own session, labelled as a nap or a night (ADR-026). */
data class SleepListRow(
    val sessionId: String,
    val label: SleepRowLabel,
    val duration: String,
    val times: String,
)

enum class SleepRowLabel { NIGHT, NAP }

/** The chart of the seven wake dates, plus the two statistics underneath. */
data class SleepListChart(
    val bars: List<SleepBar>,
    val average: String?,
    val best: String?,
)

/** One bar: a wake date and its asleep time; [hours] is the one-decimal figure drawn above it. */
data class SleepBar(
    val date: LocalDate,
    val weekday: String,
    val hours: String,
)

data class SleepListUi(
    val chart: SleepListChart?,
    val rows: List<SleepListRow>,
)

/**
 * The sleep list's pure mapping: the chart reads the merged night (never the sum of sessions, which
 * would double a split night) and the rows read each recorded session.
 */
class SleepListMapper(
    private val formatters: Formatters,
    private val dates: DateFormatters,
) {
    fun map(content: SleepListContent): SleepListUi {
        val chart =
            content.takeIf { it.nights.isNotEmpty() }?.let { withNights ->
                SleepListChart(
                    bars =
                        withNights.week.mapNotNull { date ->
                            withNights.nights[date]?.let { asleep -> bar(date, asleep) }
                        },
                    average = withNights.average?.let { formatters.formatHourlyDuration(it) },
                    best = withNights.best?.let { formatters.formatHourlyDuration(it) },
                )
            }
        return SleepListUi(chart = chart, rows = content.entries.map { row(it) })
    }

    private fun bar(
        date: LocalDate,
        asleep: Duration,
    ) = SleepBar(date = date, weekday = dates.dayLabel(date), hours = formatters.formatHourlyDuration(asleep))

    private fun row(entry: SleepListEntry) =
        SleepListRow(
            sessionId = entry.sessionId,
            label = if (entry.isNap) SleepRowLabel.NAP else SleepRowLabel.NIGHT,
            duration = formatters.formatDuration(entry.duration),
            // Each timestamp carries its own offset: a session can start in one zone and end in another.
            times =
                "${dates.shortDateTime(entry.start, entry.startOffsetSeconds)} " +
                    "\u2192 ${dates.shortDateTime(entry.end, entry.endOffsetSeconds)}",
        )
}
