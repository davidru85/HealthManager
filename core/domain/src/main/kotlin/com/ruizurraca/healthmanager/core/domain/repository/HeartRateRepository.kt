package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface HeartRateRepository {
    fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<HeartRateDaily>>
}
