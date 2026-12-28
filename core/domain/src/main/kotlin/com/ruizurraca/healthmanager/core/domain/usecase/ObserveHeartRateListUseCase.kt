package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * The heart-rate list: one card per day that has a stored summary, newest first. A day with
 * `samplesCount == 0` has no card, because a stored zero-sample day is a gap, not a reading.
 */
class ObserveHeartRateListUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val heartRate: HeartRateRepository,
    private val depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
) {
    operator fun invoke() =
        typeCardFlow(
            type = HealthDataType.HEART_RATE,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today ->
                depths
                    .observe(HealthDataType.HEART_RATE)
                    .map { it.loaded }
                    .distinctUntilChanged()
                    .flatMapLatest { heartRate.observeDaily(ListWindows.window(today, ListWindows.listDays(it))) }
            },
            toContent = { _, days ->
                days
                    .filter { it.samplesCount > 0 }
                    .sortedByDescending { it.date }
                    .takeIf { it.isNotEmpty() }
            },
        )
}
