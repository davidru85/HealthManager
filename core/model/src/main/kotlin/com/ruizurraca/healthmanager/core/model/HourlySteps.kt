package com.ruizurraca.healthmanager.core.model

import java.time.LocalDate

/**
 * One local clock hour of steps, as Health Connect aggregated it (ADR-024).
 *
 * A hour with no bucket has no row: "no data" and "0 steps" are different facts, and only the latter
 * is a real zero.
 */
data class HourlySteps(
    val date: LocalDate,
    val hour: Int,
    val total: Long,
) {
    init {
        require(hour in HOURS) { "hour must be in $HOURS, was $hour" }
        require(total >= 0) { "total must not be negative, was $total" }
    }

    private companion object {
        val HOURS = 0..23
    }
}
