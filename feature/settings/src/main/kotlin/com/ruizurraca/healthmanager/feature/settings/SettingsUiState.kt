package com.ruizurraca.healthmanager.feature.settings

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypePhase

/** How a row's second line reads, already resolved to the one thing it should say. */
sealed interface SyncRowDetail {
    data object PermissionNeeded : SyncRowDetail

    data object Syncing : SyncRowDetail

    /** A short, exhaustive label for the failure; the raw code never reaches the screen. */
    data class Failed(
        val reason: FailureCopy,
    ) : SyncRowDetail

    data class LastSynced(
        val age: AgeCopy,
    ) : SyncRowDetail

    data object NeverSynced : SyncRowDetail

    data class Importing(
        val completed: Int,
        val total: Int,
    ) : SyncRowDetail
}

/** The failure classes the screen can name, mapped exhaustively from `SyncFailure`. */
enum class FailureCopy {
    PERMISSION,
    UNAVAILABLE,
    QUOTA,
    TRANSIENT,
    STORAGE,
    UNEXPECTED,
}

/** An age already bucketed, so the screen never computes a duration. */
sealed interface AgeCopy {
    data object JustNow : AgeCopy

    data class Minutes(
        val n: Int,
    ) : AgeCopy

    data class Hours(
        val n: Int,
    ) : AgeCopy

    data class Days(
        val n: Int,
    ) : AgeCopy
}

data class SyncRowUiState(
    val type: HealthDataType,
    val phase: TypePhase,
    val detail: SyncRowDetail,
    val isRunning: Boolean,
)

data class SettingsUiState(
    val rows: List<SyncRowUiState> = emptyList(),
    /** True while a manual sync is in flight: the button is disabled for the whole run. */
    val canSyncNow: Boolean = true,
    /** A non-blocking error; the cached rows stay visible underneath. */
    val error: SettingsError? = null,
)

enum class SettingsError { SYNC_FAILED }
