package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * The calories list: one row per local clock hour in the `[Q7]` 30-day window, newest hour first.
 * An hour with neither figure has no row (ADR-014), so a gap never renders as a zero.
 */
class ObserveCaloriesListUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val caloriesRepository: CaloriesRepository,
    private val depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
) {
    operator fun invoke() =
        typeCardFlow(
            type = HealthDataType.CALORIES,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today ->
                depths
                    .observe(HealthDataType.CALORIES)
                    .map { it.loaded }
                    .distinctUntilChanged()
                    .flatMapLatest {
                        caloriesRepository.observeHourly(
                            ListWindows.window(today, ListWindows.listDays(it)),
                        )
                    }
            },
            toContent = { _, hours -> hours.sortedByDescending { it.bucketStartEpochMs }.takeIf { it.isNotEmpty() } },
        )
}
