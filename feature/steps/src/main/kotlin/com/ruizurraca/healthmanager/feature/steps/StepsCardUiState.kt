package com.ruizurraca.healthmanager.feature.steps

import com.ruizurraca.healthmanager.core.model.ImportProgress

/** One day in the seven-day strip: a null value means no row, which is not a zero. */
data class StepsWeekDay(
    val label: String,
    val steps: String?,
    val isToday: Boolean,
)

data class StepsContent(
    val value: String,
    val caption: String,
    val week: List<StepsWeekDay>,
    val accessibilityValue: String,
)

/**
 * The card's five states. `Importing` keeps its cached content, because a first import must not blank
 * a card that already shows something.
 */
sealed interface StepsCardUiState {
    data object Loading : StepsCardUiState

    data class Content(
        val content: StepsContent,
    ) : StepsCardUiState

    data object NoData : StepsCardUiState

    data class Importing(
        val progress: ImportProgress,
        val content: StepsContent?,
    ) : StepsCardUiState

    data class PermissionMissing(
        val cached: StepsContent?,
    ) : StepsCardUiState
}
