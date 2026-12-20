package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

interface HeartRateRepository {
    fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<HeartRateDaily>>

    /**
     * The readings of any interval: detail samples when the range has them, the preferred origin's
     * five-minute buckets otherwise. Null when neither has anything, so the card is not composed.
     */
    fun observeRange(
        start: Instant,
        end: Instant,
    ): Flow<HeartRateRange?>
}
