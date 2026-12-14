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
                    weightRepository.observeLatest(),
                ) { recent, latest -> recent to latest }
            },
            toContent = { _, pair -> toSummary(pair.first, pair.second) },
        )

    private fun toSummary(
        recent: List<WeightEntry>,
        latest: WeightEntry?,
    ): WeightSummary? {
        if (latest == null) return null
        val ordered = recent.sortedByDescending { it.time }
        val previous = ordered.firstOrNull { it.id != latest.id }
        return WeightSummary(latest = latest, previous = previous, recent = recent)
    }

    private companion object {
        const val RECENT_DAYS = 30
    }
}
