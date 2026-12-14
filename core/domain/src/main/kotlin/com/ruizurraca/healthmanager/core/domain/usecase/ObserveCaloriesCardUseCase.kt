package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ObserveCaloriesCardUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val caloriesRepository: CaloriesRepository,
) {
    operator fun invoke(): Flow<TypeCard<CaloriesSummary>> =
        typeCardFlow(
            type = HealthDataType.CALORIES,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today -> caloriesRepository.observeDaily(today.minusDays(RECENT_OFFSET.toLong())..today) },
            toContent = { today, days -> toSummary(today, days) },
        )

    private fun toSummary(
        today: LocalDate,
        days: List<DailyCalories>,
    ): CaloriesSummary? = if (days.isEmpty()) null else CaloriesSummary(days.find { it.date == today }, days)

    private companion object {
        const val RECENT_OFFSET = CARD_RECENT_DAYS - 1
    }
}
