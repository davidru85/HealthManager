package com.ruizurraca.healthmanager.core.database.model

import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity

/** One page of weight changes: a sample has one row, duplicates are flagged not dropped. */
data class WeightChangePage(
    val upserts: List<WeightRecordEntity>,
    val deletedIds: List<String>,
    val nextToken: String?,
    val tokenObtainedAtEpochMs: Long?,
    val tokenRecordClasses: Set<String> = emptySet(),
    val reconciliationWindow: EpochWindow? = null,
    val seenIds: Set<String> = emptySet(),
)
