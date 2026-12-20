package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.LocalDate

class FakeHeartRateRepository : HeartRateRepository {
    val data = MutableStateFlow<List<HeartRateDaily>>(emptyList())

    val ranges = MutableStateFlow<HeartRateRange?>(null)
    val rangeCalls = mutableListOf<Pair<Instant, Instant>>()

    override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<HeartRateDaily>> = data

    override fun observeRange(
        start: Instant,
        end: Instant,
    ): Flow<HeartRateRange?> {
        rangeCalls += start to end
        return ranges
    }
}
