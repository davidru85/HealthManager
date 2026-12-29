package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant

/** The heart-rate card's data for one interval; null means the card is not composed at all. */
class ObserveHeartRateRangeUseCase(
    private val repository: HeartRateRepository,
) {
    /**
     * [startOffsetSeconds] and [endOffsetSeconds] are the record's own offsets, when the interval is
     * a sleep or an exercise session: the chart must label the hours the writer saw, not the device's.
     */
    operator fun invoke(
        start: Instant,
        end: Instant,
        startOffsetSeconds: Int? = null,
        endOffsetSeconds: Int? = null,
    ): Flow<HeartRateRange?> =
        repository.observeRange(start, end).map { range ->
            range?.copy(
                startOffsetSeconds = startOffsetSeconds,
                endOffsetSeconds = endOffsetSeconds,
            )
        }
}
