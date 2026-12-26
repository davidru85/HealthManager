package com.ruizurraca.healthmanager.core.domain.metrics

import java.time.LocalDate

/**
 * The history window each list screen reads: every list reads 365 days (Q7, amended by ADR-030). The
 * hourly backfill keeps its own 30-day window, which the import's drain extends day by day.
 */
object ListWindows {
    const val STEPS_DAYS = 365
    const val SLEEP_DAYS = 365
    const val WEIGHT_DAYS = 365
    const val EXERCISE_DAYS = 365
    const val CALORIES_DAYS = 365

    /** [days] dates ending at [today] inclusive: `days = 1` is today alone. */
    fun window(
        today: LocalDate,
        days: Int,
    ): ClosedRange<LocalDate> {
        require(days >= 1) { "days must be at least 1, was $days" }
        return today.minusDays(days - 1L)..today
    }
}
