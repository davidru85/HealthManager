package com.ruizurraca.healthmanager.core.database.model

import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SleepStageEntity

/** One page of sleep changes: a session and its stages replace each other as a block. */
data class SleepChangePage(
    val upserts: List<SleepSessionEntity>,
    val stages: Map<String, List<SleepStageEntity>>,
    val deletedIds: List<String>,
    val nextToken: String?,
    val tokenObtainedAtEpochMs: Long?,
    val tokenRecordClasses: Set<String> = emptySet(),
    val reconciliationWindow: EpochWindow? = null,
    val seenIds: Set<String> = emptySet(),
)
