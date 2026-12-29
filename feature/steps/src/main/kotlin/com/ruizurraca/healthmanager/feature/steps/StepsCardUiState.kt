package com.ruizurraca.healthmanager.feature.steps

import com.ruizurraca.healthmanager.core.model.ImportProgress

/** One day in the seven-day strip: a null value means no row, which is not a zero. */
data class StepsWeekDay(
    val label: String,
    val steps: String?,
    val isToday: Boolean,
    /**
     * The raw count. The chart draws bars from this, never from [steps]: the formatted string uses
     * the reader's locale, so `12.345` in Spanish does not parse and the bar silently disappeared.
     */
    val count: Long? = null,
)

data class StepsContent(
    /** Already formatted; null means "no data today", which the card resolves to its own copy. */
    val value: String?,
    val week: List<StepsWeekDay>,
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

    /** The type has never synced: distinct from [NoData] (P16-25). */
    data object NotSynced : StepsCardUiState

    /** A failed sync with nothing saved; the reason is the banner's second line. */
    data class Failed(
        val reason: com.ruizurraca.healthmanager.core.model.SyncFailure,
    ) : StepsCardUiState

    data class Importing(
        val progress: ImportProgress,
        val content: StepsContent?,
    ) : StepsCardUiState

    data class PermissionMissing(
        val cached: StepsContent?,
    ) : StepsCardUiState
}
