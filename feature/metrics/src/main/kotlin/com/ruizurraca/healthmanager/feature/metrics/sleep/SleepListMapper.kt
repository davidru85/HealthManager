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

/**
 * One bar per wake date of the week (DESIGN §12): [hours] is the one-decimal figure drawn above it, and
 * [asleepMinutes] is null on a date with no night, so the slot keeps its weekday and draws no bar.
 */
data class SleepBar(
    val date: LocalDate,
    val weekday: String,
    val hours: String?,
    val asleepMinutes: Long?,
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
                    bars = withNights.week.map { date -> bar(date, withNights.nights[date]) },
                    // P14-05 formatting change 1: the statistics read `7 h 5 min`, not `7.1h`.
                    average = withNights.average?.let { formatters.formatDuration(it) },
                    best = withNights.best?.let { formatters.formatDuration(it) },
                )
            }
        return SleepListUi(chart = chart, rows = content.entries.map { row(it) })
    }

    private fun bar(
        date: LocalDate,
        asleep: Duration?,
    ) = SleepBar(
        date = date,
        weekday = dates.dayLabel(date),
        // P14-05 formatting change 2: the figure above a bar keeps the one-decimal hours.
        hours = asleep?.let { formatters.formatHourlyDuration(it) },
        asleepMinutes = asleep?.toMinutes(),
    )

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
