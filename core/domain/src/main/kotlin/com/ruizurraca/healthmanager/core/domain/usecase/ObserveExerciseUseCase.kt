package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ObserveExerciseUseCase(
    private val exerciseRepository: ExerciseRepository,
) {
    operator fun invoke(days: ClosedRange<LocalDate>): Flow<List<ExerciseSession>> =
        exerciseRepository.observeSessions(days)
}
