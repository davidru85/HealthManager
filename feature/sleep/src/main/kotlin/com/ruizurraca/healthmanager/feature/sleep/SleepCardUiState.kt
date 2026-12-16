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

    data class Importing(
        val progress: ImportProgress,
        val content: SleepContent?,
    ) : SleepCardUiState

    data class PermissionMissing(
        val cached: SleepContent?,
    ) : SleepCardUiState
}

/** What the card needs from a night, so the mapper stays independent of the storage model. */
data class SleepNightView(
    val asleep: java.time.Duration,
    val hasStages: Boolean,
    val deep: java.time.Duration,
    val rem: java.time.Duration,
)

/** What the card needs from a day: the night that ended today and today's naps. */
data class SleepSummary(
    val lastNight: SleepNightView?,
    val napsToday: List<java.time.Duration>,
)
