package com.ruizurraca.healthmanager.core.model

import java.time.LocalDate

/**
 * One local clock hour of calories (ADR-024). A row exists only when the hour has at least one
 * figure; an hour with neither is a missing row, never a zero.
 */
data class HourlyCalories(
    val date: LocalDate,
    val hour: Int,
    val totalKcal: Double?,
    val activeKcal: Double?,
) {
    init {
        require(hour in FIRST_HOUR..LAST_HOUR) { "hour must be in $FIRST_HOUR..$LAST_HOUR, was $hour" }
        require(totalKcal != null || activeKcal != null) {
            "an hourly row needs at least one of totalKcal and activeKcal"
        }
    }
}

private const val FIRST_HOUR = 0
private const val LAST_HOUR = 23
