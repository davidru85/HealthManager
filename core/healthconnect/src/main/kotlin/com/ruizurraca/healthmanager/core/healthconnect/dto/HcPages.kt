package com.ruizurraca.healthmanager.core.healthconnect.dto

import java.time.Instant
import java.time.LocalDate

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
