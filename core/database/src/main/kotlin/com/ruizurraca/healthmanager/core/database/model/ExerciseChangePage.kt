package com.ruizurraca.healthmanager.core.database.model

import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity

/** One page of exercise changes: sessions carry both spanned local dates. */
data class ExerciseChangePage(
    val upserts: List<ExerciseSessionEntity>,
    val deletedIds: List<String>,
    val nextToken: String?,
    val tokenObtainedAtEpochMs: Long?,
    val tokenRecordClasses: Set<String> = emptySet(),
    val reconciliationWindow: EpochWindow? = null,
    val seenIds: Set<String> = emptySet(),
)
