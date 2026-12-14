package com.ruizurraca.healthmanager.core.model

import java.time.Instant

sealed interface TypeSyncResult {
    data class Synced(
        val upserted: Int,
        val deleted: Int,
        val daysRecomputed: Int,
    ) : TypeSyncResult

    data class Skipped(
        val reason: SkipReason,
    ) : TypeSyncResult

    data class Failed(
        val failure: SyncFailure,
    ) : TypeSyncResult
}

enum class SkipReason { PERMISSION_MISSING, UNAVAILABLE, THROTTLED }

data class SyncReport(
    val trigger: SyncTrigger,
    val startedAt: Instant,
    val finishedAt: Instant,
    val results: Map<HealthDataType, TypeSyncResult>,
)
