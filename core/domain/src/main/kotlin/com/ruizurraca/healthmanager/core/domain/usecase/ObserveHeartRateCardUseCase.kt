package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ObserveHeartRateCardUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val heartRateRepository: HeartRateRepository,
) {
    operator fun invoke(): Flow<TypeCard<HeartRateSummary>> =
        typeCardFlow(
            type = HealthDataType.HEART_RATE,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today -> heartRateRepository.observeDaily(today.minusDays(RECENT_OFFSET.toLong())..today) },
            toContent = { today, days -> toSummary(today, days) },
        )

    private fun toSummary(
        today: LocalDate,
        days: List<HeartRateDaily>,
    ): HeartRateSummary? = if (days.isEmpty()) null else HeartRateSummary(days.find { it.date == today }, days)

    private companion object {
        const val RECENT_OFFSET = CARD_RECENT_DAYS - 1
    }
}
