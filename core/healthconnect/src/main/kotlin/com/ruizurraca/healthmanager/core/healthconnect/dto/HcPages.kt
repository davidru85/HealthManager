package com.ruizurraca.healthmanager.core.healthconnect.dto

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

data class HcChangesPage(
    val upserts: List<HcRecord>,
    val deletedIds: List<String>,
    val nextToken: String,
    val hasMore: Boolean,
    val tokenExpired: Boolean,
)

data class HcRecordsPage(
    val records: List<HcRecord>,
    val nextPageToken: String?,
)

data class TimeWindow(
    val start: Instant,
    val end: Instant,
) {
    init {
        require(start < end) { "start must precede end" }
    }
}

enum class HcMetric { STEPS_COUNT, ENERGY_TOTAL_KCAL, ENERGY_ACTIVE_KCAL, SLEEP_DURATION_SECONDS }

data class HcDailyAggregate(
    val date: LocalDate,
    val values: Map<HcMetric, Double>,
)

/**
 * One `Duration`-sliced aggregate bucket (ADR-024). The bucket is half-open in the platform's terms,
 * `[bucketStart, bucketStart + slicer)`; the writer derives the hour from [bucketStart] and never
 * re-slices across a local midnight.
 */
data class HcDurationAggregate(
    /** The bucket's real start instant: its identity. Two buckets on a DST fall-back day differ here. */
    val startEpochMs: Long,
    /** The offset Health Connect reported for this bucket; presentation derives local time from it. */
    val utcOffsetSeconds: Int,
    /** The bucket's start at its own offset. Derived, never the key. */
    val bucketStart: LocalDateTime,
    val values: Map<HcMetric, Double>,
)
