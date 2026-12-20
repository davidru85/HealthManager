package com.ruizurraca.healthmanager.core.model

import java.time.LocalDate

/**
 * One calories bucket (ADR-024, amended by P11-08). Identity is [bucketStartEpochMs]; the local date,
 * hour and offset are derived. A bucket exists only when it has at least one figure.
 */
data class HourlyCalories(
    val bucketStartEpochMs: Long,
    val date: LocalDate,
    val hour: Int,
    val utcOffsetSeconds: Int,
    val totalKcal: Double?,
    val activeKcal: Double?,
) {
    init {
        require(hour in HOURS) { "hour must be in $HOURS, was $hour" }
        require(totalKcal != null || activeKcal != null) {
            "an hourly row needs at least one of totalKcal and activeKcal"
        }
    }

    private companion object {
        val HOURS = 0..23
    }
}
