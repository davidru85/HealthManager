package com.ruizurraca.healthmanager.domain.model

import java.time.Instant

data class SyncMetadata(
    val category: String, // steps, weight, sleep, heart_rate, calories, activity
    val lastFullSyncStatus: SyncStatus,
    val fullSyncStartBoundary: Instant?,
    val fullSyncEndBoundary: Instant?,
    val lastImportedTimeWindow: Instant?,
    val changesToken: String?,
    val lastIncrementalSyncTime: Instant?,
    val lastSyncFailureTime: Instant?,
    val lastSyncFailureReason: String?
) {
    enum class SyncStatus {
        NOT_STARTED, IN_PROGRESS, COMPLETED, FAILED
    }
}
