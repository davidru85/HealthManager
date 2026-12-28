package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * The steps list: every day in `[Q7]`'s window that has a `daily_steps` row, newest first.
 *
 * It reuses `typeCardFlow`, so the list carries the same phase, import progress and freshness as the
 * dashboard card: a list is not a second source of truth about sync state.
 */
class ObserveStepsListUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val stepsRepository: StepsRepository,
    private val depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
) {
    operator fun invoke(): Flow<TypeCard<List<DailySteps>>> =
        typeCardFlow(
            type = HealthDataType.STEPS,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today ->
                depths
                    .observe(HealthDataType.STEPS)
                    .map { it.loaded }
                    .distinctUntilChanged()
                    .flatMapLatest { stepsRepository.observeDaily(ListWindows.window(today, ListWindows.listDays(it))) }
            },
            // The DAO answers oldest first (the dashboard strip reads it that way), so the list sorts here.
            toContent = { _, days -> days.sortedByDescending { it.date }.ifEmpty { null } },
        )
}
