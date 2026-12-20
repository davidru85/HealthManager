package com.ruizurraca.healthmanager.core.domain.metrics

import java.time.LocalDate

/**
 * The history window each list screen reads (`[Q7]`: calories 30 days, every other list 365). The
 * hourly backfill uses the same numbers, so the screen never asks for a day the tables do not cover.
 */
object ListWindows {
    const val STEPS_DAYS = 365
    const val SLEEP_DAYS = 365
    const val WEIGHT_DAYS = 365
    const val EXERCISE_DAYS = 365
    const val CALORIES_DAYS = 30

    /** [days] dates ending at [today] inclusive: `days = 1` is today alone. */
    fun window(
        today: LocalDate,
        days: Int,
    ): ClosedRange<LocalDate> {
        require(days >= 1) { "days must be at least 1, was $days" }
        return today.minusDays(days - 1L)..today
    }
}
