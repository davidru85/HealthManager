package com.ruizurraca.healthmanager.core.model

import java.time.Instant

/** Process-wide sync state shown by the dashboard and the settings screen. */
sealed interface SyncStatus {
    val lastSuccessAt: Instant?

    data class Idle(
        override val lastSuccessAt: Instant?,
    ) : SyncStatus

    data class Running(
        override val lastSuccessAt: Instant?,
        val pending: Set<HealthDataType>,
    ) : SyncStatus

    data class Failed(
        override val lastSuccessAt: Instant?,
        val reason: SyncFailure,
    ) : SyncStatus
}
