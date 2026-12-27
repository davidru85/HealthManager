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
    /** The confirmation is asked before anything is deleted, never after. */
    val wipeDialogVisible: Boolean = false,
    /** A wipe is in flight: confirm is disabled so two taps cannot delete twice. */
    val wipeInFlight: Boolean = false,
    /** Set once and consumed by the route; a failed wipe leaves it null. */
    val navigateTo: WipeNavigation? = null,
    /** The unlink confirmation, and its in-flight claim. */
    val unlinkDialogVisible: Boolean = false,
    val unlinkInFlight: Boolean = false,
    /** The retention question after a revocation; empty means no question. */
    val revocationTypes: List<com.ruizurraca.healthmanager.core.model.HealthDataType> = emptyList(),
    /** True while a type deletion is running: both answers are disabled. */
    val revocationInFlight: Boolean = false,
    /** Frequency, history and units; the defaults are the model's, not a fresh guess. */
    val values: SettingsValues =
        SettingsValues(
            frequency = FrequencyChoice.FOUR_HOURS,
            history = HistoryChoice.YEAR,
            units = null,
            syncChoicesEnabled = true,
            historyChoicesEnabled = true,
        ),
)

enum class SettingsError {
    SYNC_FAILED,

    /** `Couldn't delete local data. Try again.` — the rows stay, the dialog is closed. */
    WIPE_FAILED,

    /** `Couldn't unlink. Try again.` — the grants may still be there, so nothing is claimed. */
    UNLINK_FAILED,
}

/** Where a completed wipe sends the user. */
enum class WipeNavigation { ONBOARDING, }

/** One sync-frequency choice, in minutes; the label is a resource, not a formatted duration. */
enum class FrequencyChoice(
    val minutes: Long,
) {
    FIFTEEN(MINUTES_QUARTER),
    ONE_HOUR(MINUTES_HOUR),
    TWO_HOURS(MINUTES_TWO_HOURS),
    FOUR_HOURS(MINUTES_FOUR_HOURS),
}

/** One history-range choice, in days. Above 30 needs history access, which is a separate grant. */
enum class HistoryChoice(
    val days: Long,
) {
    THIRTY(DAYS_MONTH),
    NINETY(DAYS_NINETY),
    ONE_EIGHTY(DAYS_ONE_EIGHTY),
    YEAR(DAYS_YEAR),
}

/** The settings values that are not sync rows, already resolved into what the screen shows. */
data class SettingsValues(
    val frequency: FrequencyChoice,
    val history: HistoryChoice,
    val units: com.ruizurraca.healthmanager.core.model.UnitSystem?,
    val syncChoicesEnabled: Boolean,
    val historyChoicesEnabled: Boolean,
)

/** The offered values, named once so the enum and the tests cannot drift from them. */
internal const val MINUTES_QUARTER = 15L
internal const val MINUTES_HOUR = 60L
internal const val MINUTES_TWO_HOURS = 120L
internal const val MINUTES_FOUR_HOURS = 240L
internal const val DAYS_MONTH = 30L
internal const val DAYS_NINETY = 90L
internal const val DAYS_ONE_EIGHTY = 180L
internal const val DAYS_YEAR = 365L
