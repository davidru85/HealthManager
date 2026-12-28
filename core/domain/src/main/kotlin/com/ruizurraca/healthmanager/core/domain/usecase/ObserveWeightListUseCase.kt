package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * The weight list: every non-duplicate entry in the `[Q7]` window, newest first. The DAO already
 * excludes duplicates, so a superseded measurement never reaches the chart or the rows.
 */
class ObserveWeightListUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val weightRepository: WeightRepository,
    private val depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
) {
    operator fun invoke() =
        typeCardFlow(
            type = HealthDataType.WEIGHT,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today ->
                depths
                    .observe(HealthDataType.WEIGHT)
                    .map { it.loaded }
                    .distinctUntilChanged()
                    .flatMapLatest {
                        weightRepository.observeEntries(
                            ListWindows.window(today, ListWindows.listDays(it)),
                        )
                    }
            },
            toContent = { _, entries -> entries.sortedByDescending { it.time }.takeIf { it.isNotEmpty() } },
        )
}
