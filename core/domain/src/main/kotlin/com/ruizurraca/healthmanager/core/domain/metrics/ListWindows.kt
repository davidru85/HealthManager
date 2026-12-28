package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.model.HistoryDepth
import java.time.LocalDate

/**
 * The history window each list screen reads (ADR-032): the depth it has loaded, today included. The
 * hourly backfill keeps its own 30-day window, which the import's drain extends day by day.
 */
object ListWindows {
    /** The weight detail's trend keeps its own long window (D7); the lists follow their depth. */
    const val WEIGHT_DAYS = 365

    /** [days] dates ending at [today] inclusive: `days = 1` is today alone. */
    fun window(
        today: LocalDate,
        days: Int,
    ): ClosedRange<LocalDate> {
        require(days >= 1) { "days must be at least 1, was $days" }
        return today.minusDays(days - 1L)..today
    }

    /** A loaded depth of 30 days shows today and the 30 before it, so the window is 31 dates. */
    fun listDays(depth: HistoryDepth): Int = depth.days + 1
}
