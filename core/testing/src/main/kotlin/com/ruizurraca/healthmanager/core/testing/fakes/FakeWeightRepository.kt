package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import com.ruizurraca.healthmanager.core.model.WeightEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class FakeWeightRepository : WeightRepository {
    val data = MutableStateFlow<List<WeightEntry>>(emptyList())
    val latest = MutableStateFlow<WeightEntry?>(null)

    var observed: ClosedRange<LocalDate>? = null

    override fun observeEntries(days: ClosedRange<LocalDate>): Flow<List<WeightEntry>> {
        observed = days
        return data
    }

    val sessions = MutableStateFlow<Map<String, WeightEntry>>(emptyMap())
    val previous = MutableStateFlow<Map<String, WeightEntry?>>(emptyMap())

    override fun observeEntry(id: String): Flow<WeightEntry?> = sessions.map { it[id] }

    override fun observePreviousBefore(time: java.time.Instant): Flow<WeightEntry?> =
        combine(data, sessions) { entries, byId ->
            entries
                .filter { it.time < time }
                .maxByOrNull { it.time }
                ?: byId.values.filter { it.time < time }.maxByOrNull { it.time }
        }

    override fun observeLatest(): Flow<WeightEntry?> = latest

    override fun observeNewest(limit: Int): Flow<List<WeightEntry>> =
        kotlinx.coroutines.flow.combine(data, latest) { entries, newest ->
            val all = (entries + listOfNotNull(newest)).distinctBy { it.id }
            all.sortedByDescending { it.time }.take(limit)
        }
}
