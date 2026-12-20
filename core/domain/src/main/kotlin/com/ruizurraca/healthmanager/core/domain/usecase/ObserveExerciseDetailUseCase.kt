package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.AppLabelRepository
import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.ExerciseType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ExerciseDetailPhase { CONTENT, NO_DATA }

/** One session with the two labels the screen shows; both are resolved here, never in the UI. */
data class ExerciseDetailState(
    val session: ExerciseSession?,
    val typeLabel: String,
    val sourceLabel: String,
    val phase: ExerciseDetailPhase,
)

/**
 * The exercise detail by id. A missing id is not an error: the state says [ExerciseDetailPhase.NO_DATA]
 * and the screen keeps its header, exactly as a deleted record must behave.
 */
class ObserveExerciseDetailUseCase(
    private val repository: ExerciseRepository,
    private val labels: AppLabelRepository,
    private val typeLabel: (ExerciseType) -> String,
) {
    operator fun invoke(id: String): Flow<ExerciseDetailState> =
        repository.observeSession(id).map { session ->
            if (session == null) {
                ExerciseDetailState(
                    session = null,
                    typeLabel = "",
                    sourceLabel = "",
                    phase = ExerciseDetailPhase.NO_DATA,
                )
            } else {
                ExerciseDetailState(
                    session = session,
                    typeLabel = typeLabel(ExerciseType.fromCode(session.exerciseTypeCode)),
                    sourceLabel = labels.labelFor(session.originPackage),
                    phase = ExerciseDetailPhase.CONTENT,
                )
            }
        }
}
