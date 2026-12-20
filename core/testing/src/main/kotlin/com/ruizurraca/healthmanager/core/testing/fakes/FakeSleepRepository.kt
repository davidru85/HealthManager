package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.SleepDetail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class FakeSleepRepository : SleepRepository {
    val data = MutableStateFlow<List<SleepDay>>(emptyList())

    val details = MutableStateFlow<Map<String, SleepDetail?>>(emptyMap())

    override fun observeDays(days: ClosedRange<LocalDate>): Flow<List<SleepDay>> = data

    override fun observeDetail(sessionId: String): Flow<SleepDetail?> = details.map { it[sessionId] }
}
