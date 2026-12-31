package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.ai.AiWeek
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Groups per-day values into Monday weeks. Only days that have a value count towards the average. */
internal object AiWeeklyRollup {
    fun of(days: Map<LocalDate, Double>): List<AiWeek> =
        days.entries
            .groupBy { it.key.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
            .map { (weekStart, entries) ->
                AiWeek(weekStart, entries.size, roundToOneDecimal(entries.map { it.value }.average()))
            }.sortedBy { it.weekStart }
}

internal fun roundToOneDecimal(value: Double): Double = Math.round(value * TENTHS) / TENTHS

private const val TENTHS = 10.0
