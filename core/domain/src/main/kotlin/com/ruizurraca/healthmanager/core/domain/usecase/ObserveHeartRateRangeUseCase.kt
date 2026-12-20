package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** The heart-rate card's data for one interval; null means the card is not composed at all. */
class ObserveHeartRateRangeUseCase(
    private val repository: HeartRateRepository,
) {
    operator fun invoke(
        start: Instant,
        end: Instant,
    ): Flow<HeartRateRange?> = repository.observeRange(start, end)
}
