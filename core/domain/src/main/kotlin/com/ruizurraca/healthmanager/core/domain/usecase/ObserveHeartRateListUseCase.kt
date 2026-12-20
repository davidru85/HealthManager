package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HeartRateDaily

/**
 * The heart-rate list: one card per day that has a stored summary, newest first. A day with
 * `samplesCount == 0` has no card, because a stored zero-sample day is a gap, not a reading.
 */
class ObserveHeartRateListUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val heartRate: HeartRateRepository,
) {
    operator fun invoke() =
        typeCardFlow(
            type = HealthDataType.HEART_RATE,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today -> heartRate.observeDaily(ListWindows.window(today, ListWindows.STEPS_DAYS)) },
            toContent = { _, days ->
                days
                    .filter { it.samplesCount > 0 }
                    .sortedByDescending { it.date }
                    .takeIf { it.isNotEmpty() }
            },
        )
}
