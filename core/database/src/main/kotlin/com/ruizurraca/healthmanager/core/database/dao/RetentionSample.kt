package com.ruizurraca.healthmanager.core.database.dao

import java.time.LocalDate

/** An eligible detail sample with its series' origin, for the retention pass. */
data class RetentionSample(
    val timeEpochMs: Long,
    val localDate: LocalDate,
    val bpm: Int,
    val isDuplicate: Boolean,
    val originPackage: String,
)
