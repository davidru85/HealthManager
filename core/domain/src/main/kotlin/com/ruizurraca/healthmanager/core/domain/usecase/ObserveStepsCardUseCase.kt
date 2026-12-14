package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ObserveStepsCardUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val stepsRepository: StepsRepository,
) {
    operator fun invoke(): Flow<TypeCard<StepsSummary>> =
        typeCardFlow(
            type = HealthDataType.STEPS,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today -> stepsRepository.observeDaily(today.minusDays(RECENT_OFFSET.toLong())..today) },
            toContent = { today, days -> toStepsSummary(today, days) },
        )

    private fun toStepsSummary(
        today: LocalDate,
        days: List<DailySteps>,
    ): StepsSummary? = if (days.isEmpty()) null else StepsSummary(days.find { it.date == today }, days)

    private companion object {
        const val RECENT_OFFSET = CARD_RECENT_DAYS - 1
    }
}
