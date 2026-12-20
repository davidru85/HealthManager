package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.HealthDataType

/**
 * The exercise list: every deduplicated session inside the `[Q7]` window, newest start first. The
 * DAO already filters `duplicate_of IS NULL`, so a session that lost the dedup never reaches here.
 */
class ObserveExerciseListUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val exerciseRepository: ExerciseRepository,
) {
    operator fun invoke() =
        typeCardFlow(
            type = HealthDataType.EXERCISE,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today ->
                exerciseRepository.observeSessions(ListWindows.window(today, ListWindows.EXERCISE_DAYS))
            },
            toContent = { _, sessions -> sessions.sortedByDescending { it.start }.takeIf { it.isNotEmpty() } },
        )
}
