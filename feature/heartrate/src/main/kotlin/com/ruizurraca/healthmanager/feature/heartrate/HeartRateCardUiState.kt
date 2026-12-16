package com.ruizurraca.healthmanager.feature.heartrate

import com.ruizurraca.healthmanager.core.model.ImportProgress

/** Average today, with the min–max range and resting as secondary parts; nulls are omitted. */
data class HeartRateContent(
    val average: String?,
    val minimum: String?,
    val maximum: String?,
    val resting: String?,
)

sealed interface HeartRateCardUiState {
    data object Loading : HeartRateCardUiState

    data class Content(
        val content: HeartRateContent,
    ) : HeartRateCardUiState

    data object NoData : HeartRateCardUiState

    data class Importing(
        val progress: ImportProgress,
        val content: HeartRateContent?,
    ) : HeartRateCardUiState

    data class PermissionMissing(
        val cached: HeartRateContent?,
    ) : HeartRateCardUiState
}
