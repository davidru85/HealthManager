package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HourlyCalories

/**
 * The calories list: one row per local clock hour in the `[Q7]` 30-day window, newest hour first.
 * An hour with neither figure has no row (ADR-014), so a gap never renders as a zero.
 */
class ObserveCaloriesListUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val caloriesRepository: CaloriesRepository,
) {
    operator fun invoke() =
        typeCardFlow(
            type = HealthDataType.CALORIES,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today -> caloriesRepository.observeHourly(ListWindows.window(today, ListWindows.CALORIES_DAYS)) },
            toContent = { _, hours ->
                hours
                    .sortedWith(compareByDescending<HourlyCalories> { it.date }.thenByDescending { it.hour })
                    .takeIf { it.isNotEmpty() }
            },
        )
}
