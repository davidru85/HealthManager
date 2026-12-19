package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.WeightEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveWeightCardUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val weightRepository: WeightRepository,
) {
    operator fun invoke(): Flow<TypeCard<WeightSummary>> =
        typeCardFlow(
            type = HealthDataType.WEIGHT,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today ->
                combine(
                    weightRepository.observeEntries(today.minusDays(RECENT_DAYS.toLong())..today),
                    // The trend compares with the newest entries regardless of age: a user who last
                    // weighed in 60 days ago still gets a delta, as `WeightSummary` documents.
                    weightRepository.observeNewest(TREND_WINDOW),
                ) { recent, newest -> recent to newest }
            },
            toContent = { _, pair -> toSummary(pair.first, pair.second) },
        )

    private fun toSummary(
        recent: List<WeightEntry>,
        newest: List<WeightEntry>,
    ): WeightSummary? {
        val latest = newest.firstOrNull() ?: return null
        val previous = newest.firstOrNull { it.id != latest.id }
        return WeightSummary(latest = latest, previous = previous, recent = recent)
    }

    private companion object {
        const val RECENT_DAYS = 30
        const val TREND_WINDOW = 2
    }
}
