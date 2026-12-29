package com.ruizurraca.healthmanager.feature.sleep

import com.ruizurraca.healthmanager.core.model.ImportProgress

/** Deep and REM are shown together or not at all; `hasStages=false` means no stage breakdown exists. */
data class SleepStages(
    val deep: String,
    val rem: String,
)

/** Naps are a separate fact and never enter the asleep headline. */
data class NapSummary(
    val count: Int,
    val totalDuration: String,
)

data class SleepContent(
    val asleep: String?,
    val stages: SleepStages?,
    val naps: NapSummary?,
)

sealed interface SleepCardUiState {
    data object Loading : SleepCardUiState

    data class Content(
        val content: SleepContent,
    ) : SleepCardUiState

    data object NoData : SleepCardUiState

    /** The type has never synced: distinct from [NoData] (P16-25). */
    data object NotSynced : SleepCardUiState

    /** A failed sync with nothing saved; the reason is the banner's second line. */
    data class Failed(
        val reason: com.ruizurraca.healthmanager.core.model.SyncFailure,
    ) : SleepCardUiState

    data class Importing(
        val progress: ImportProgress,
        val content: SleepContent?,
    ) : SleepCardUiState

    data class PermissionMissing(
        val cached: SleepContent?,
    ) : SleepCardUiState
}
