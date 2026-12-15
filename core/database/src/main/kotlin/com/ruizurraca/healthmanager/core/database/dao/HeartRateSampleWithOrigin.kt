package com.ruizurraca.healthmanager.core.database.dao

import java.time.LocalDate

/** A sample joined with its series' origin: the minute deduplicator needs both. */
data class HeartRateSampleWithOrigin(
    val seriesHcId: String,
    val timeEpochMs: Long,
    val localDate: LocalDate,
    val bpm: Int,
    val originPackage: String,
)
