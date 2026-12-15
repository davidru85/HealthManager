package com.ruizurraca.healthmanager.core.database.model

import com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity

/** One page of calories changes: both classes share the table and differ only by `kind`. */
data class CaloriesChangePage(
    val upserts: List<CaloriesRecordEntity>,
    val deletedIds: List<String>,
    val nextToken: String?,
    val tokenObtainedAtEpochMs: Long?,
    val tokenRecordClasses: Set<String> = emptySet(),
    val reconciliationWindow: EpochWindow? = null,
    val seenIds: Set<String> = emptySet(),
)
