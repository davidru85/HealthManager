package com.ruizurraca.healthmanager.core.model

import java.time.LocalDate

/**
 * One steps bucket (ADR-024, amended by P11-08).
 *
 * [bucketStartEpochMs] is the identity: on a DST fall-back day two buckets share local hour 2, and a
 * westbound trip repeats local hours, so the wall clock cannot key a bucket. [date], [hour] and
 * [utcOffsetSeconds] are derived from it for presentation.
 *
 * A bucket with no data has no row: "no data" and "0 steps" are different facts, and only the latter
 * is a real zero.
 */
data class HourlySteps(
    val bucketStartEpochMs: Long,
    val date: LocalDate,
    val hour: Int,
    val utcOffsetSeconds: Int,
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
