package com.ruizurraca.healthmanager.feature.exercise

import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.ImportProgress

/** The newest session, with its type resolved to a label by the screen. */
data class LatestExercise(
    val type: ExerciseType,
    val duration: String,
)

data class ExerciseContent(
    val todayCount: String,
    val latest: LatestExercise?,
)

sealed interface ExerciseCardUiState {
    data object Loading : ExerciseCardUiState

    data class Content(
        val content: ExerciseContent,
    ) : ExerciseCardUiState

    data object NoData : ExerciseCardUiState

    /** The type has never synced: distinct from [NoData] (P16-25). */
    data object NotSynced : ExerciseCardUiState

    /** A failed sync with nothing saved; the reason is the banner's second line. */
    data class Failed(
        val reason: com.ruizurraca.healthmanager.core.model.SyncFailure,
    ) : ExerciseCardUiState

    data class Importing(
        val progress: ImportProgress,
        val content: ExerciseContent?,
    ) : ExerciseCardUiState

    data class PermissionMissing(
        val cached: ExerciseContent?,
    ) : ExerciseCardUiState
}
