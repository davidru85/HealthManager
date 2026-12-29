package com.ruizurraca.healthmanager.feature.calories

import com.ruizurraca.healthmanager.core.model.ImportProgress

/** Total today, with active as a secondary line; the two are never summed or promoted. */
data class CaloriesContent(
    val total: String?,
    val active: String?,
)

/**
 * The shared card state shape. `Importing` and `PermissionMissing` keep the cached content: losing
 * access is not a reason to hide what was already read, and an import is not an error.
 */
sealed interface CaloriesCardUiState {
    data object Loading : CaloriesCardUiState

    data class Content(
        val content: CaloriesContent,
    ) : CaloriesCardUiState

    data object NoData : CaloriesCardUiState

    /** The type has never synced: distinct from [NoData] (P16-25). */
    data object NotSynced : CaloriesCardUiState

    /** A failed sync with nothing saved; the reason is the banner's second line. */
    data class Failed(
        val reason: com.ruizurraca.healthmanager.core.model.SyncFailure,
    ) : CaloriesCardUiState

    data class Importing(
        val progress: ImportProgress,
        val content: CaloriesContent?,
    ) : CaloriesCardUiState

    data class PermissionMissing(
        val cached: CaloriesContent?,
    ) : CaloriesCardUiState
}
