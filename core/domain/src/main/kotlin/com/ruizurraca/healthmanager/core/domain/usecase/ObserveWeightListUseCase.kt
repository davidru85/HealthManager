package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.WeightEntry

/**
 * The weight list: every non-duplicate entry in the `[Q7]` window, newest first. The DAO already
 * excludes duplicates, so a superseded measurement never reaches the chart or the rows.
 */
class ObserveWeightListUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val weightRepository: WeightRepository,
) {
    operator fun invoke() =
        typeCardFlow(
            type = HealthDataType.WEIGHT,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today -> weightRepository.observeEntries(ListWindows.window(today, ListWindows.WEIGHT_DAYS)) },
            toContent = { _, entries -> entries.sortedByDescending { it.time }.takeIf { it.isNotEmpty() } },
        )
}
