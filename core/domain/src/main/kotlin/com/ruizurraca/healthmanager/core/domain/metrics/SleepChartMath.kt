package com.ruizurraca.healthmanager.core.domain.metrics

import java.time.Duration
import java.time.LocalDate

/**
 * The sleep chart's arithmetic (`[Q1]=A`, ADR-013): a night that exists contributes, a date without
 * one contributes nothing, and the mean is in whole minutes with half-up rounding.
 */
object SleepChartMath {
    /** Mean of the nights that exist, in whole minutes, half-up; null when none exists. */
    fun average(nights: Collection<Duration>): Duration? {
        if (nights.isEmpty()) return null
        val totalMinutes = nights.sumOf { it.toMinutes() }
        // Half-up: add half a night before the integer division, so 509.5 min becomes 510.
        val divisor = nights.size.toLong()
        return Duration.ofMinutes((totalMinutes + divisor / HALF) / divisor)
    }

    fun best(nights: Collection<Duration>): Duration? = nights.maxOrNull()

    /** Seven wake dates ending today, oldest first; a date without a night has no bar and no value. */
    fun week(today: LocalDate): List<LocalDate> = (WEEK - 1 downTo 0L).map { today.minusDays(it) }

    private const val HALF = 2L
    private const val WEEK = 7L
}
