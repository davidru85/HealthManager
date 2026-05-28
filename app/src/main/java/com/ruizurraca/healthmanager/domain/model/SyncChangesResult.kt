package com.ruizurraca.healthmanager.domain.model

data class SyncChangesResult(
    val upsertedRecords: List<HealthRecord>,
    val deletedIds: List<String>,
    val nextChangesToken: String,
    val hasMore: Boolean
)
