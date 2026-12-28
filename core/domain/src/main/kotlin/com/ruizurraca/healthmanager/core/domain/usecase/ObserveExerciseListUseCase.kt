package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * The exercise list: every deduplicated session inside the `[Q7]` window, newest start first. The
 * DAO already filters `duplicate_of IS NULL`, so a session that lost the dedup never reaches here.
 */
class ObserveExerciseListUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val exerciseRepository: ExerciseRepository,
    private val depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
) {
    operator fun invoke() =
        typeCardFlow(
            type = HealthDataType.EXERCISE,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today ->
                depths
                    .observe(HealthDataType.EXERCISE)
                    .map { it.loaded }
                    .distinctUntilChanged()
                    .flatMapLatest {
                        exerciseRepository.observeSessions(ListWindows.window(today, ListWindows.listDays(it)))
                    }
            },
            toContent = { _, sessions -> sessions.sortedByDescending { it.start }.takeIf { it.isNotEmpty() } },
        )
}
