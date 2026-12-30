package com.ruizurraca.healthmanager.core.model

import java.time.Instant

/** Process-wide sync state shown by the dashboard and the settings screen. */
sealed interface SyncStatus {
    val lastSuccessAt: Instant?

    data class Idle(
        override val lastSuccessAt: Instant?,
    ) : SyncStatus

    /**
     * P17-02: [userRequested] is true from the moment a sync control starts or joins the run until no
     * run is left. A user-started sync is always shown, whatever the age of the surface's cache; it is
     * process-wide so the indicator follows the user from screen to screen. It defaults to false so an
     * automatic run keeps the quiet-refresh rule of P17-01.
     */
    data class Running(
        override val lastSuccessAt: Instant?,
        val pending: Set<HealthDataType>,
        val userRequested: Boolean = false,
    ) : SyncStatus

    data class Failed(
        override val lastSuccessAt: Instant?,
        val reason: SyncFailure,
    ) : SyncStatus
}
