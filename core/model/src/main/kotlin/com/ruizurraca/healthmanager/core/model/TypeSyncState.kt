package com.ruizurraca.healthmanager.core.model

import java.time.Instant

enum class TypePhase { NEVER_SYNCED, IMPORTING, UP_TO_DATE, PERMISSION_MISSING, FAILED }

/** Import progress of the initial load, in 7-day blocks. Non-null only while importing. */
data class ImportProgress(
    val completedBlocks: Int,
    val totalBlocks: Int,
) {
    init {
        require(totalBlocks >= 1) { "totalBlocks must be at least 1, was $totalBlocks" }
        require(completedBlocks in 0..totalBlocks) {
            "completedBlocks must be in 0..totalBlocks, was $completedBlocks of $totalBlocks"
        }
    }
}

data class TypeSyncState(
    val type: HealthDataType,
    val phase: TypePhase,
    val lastSuccessAt: Instant?,
    val lastError: SyncFailure?,
    val importProgress: ImportProgress?,
) {
    init {
        require((phase == TypePhase.IMPORTING) == (importProgress != null)) {
            "importProgress must be non-null exactly while phase is IMPORTING"
        }
    }
}
