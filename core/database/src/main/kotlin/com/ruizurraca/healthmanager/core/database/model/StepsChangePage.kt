package com.ruizurraca.healthmanager.core.database.model

import com.ruizurraca.healthmanager.core.database.entity.StepsRecordEntity

/** One page of changes: upserts, deletions and the optional token/cursor updates (SC-33). */
data class StepsChangePage(
    val upserts: List<StepsRecordEntity>,
    val deletedIds: List<String>,
    val nextToken: String?,
    val tokenObtainedAtEpochMs: Long?,
    val tokenRecordClasses: Set<String> = emptySet(),
    val reconciliationWindow: EpochWindow? = null,
    val seenIds: Set<String> = emptySet(),
)
