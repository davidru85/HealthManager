package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeHeartRateRepository : HeartRateRepository {
    val data = MutableStateFlow<List<HeartRateDaily>>(emptyList())

    override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<HeartRateDaily>> = data
}
