package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import com.ruizurraca.healthmanager.core.model.WeightEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeWeightRepository : WeightRepository {
    val data = MutableStateFlow<List<WeightEntry>>(emptyList())
    val latest = MutableStateFlow<WeightEntry?>(null)

    var observed: ClosedRange<LocalDate>? = null

    override fun observeEntries(days: ClosedRange<LocalDate>): Flow<List<WeightEntry>> {
        observed = days
        return data
    }

    override fun observeLatest(): Flow<WeightEntry?> = latest

    override fun observeNewest(limit: Int): Flow<List<WeightEntry>> =
        kotlinx.coroutines.flow.combine(data, latest) { entries, newest ->
            val all = (entries + listOfNotNull(newest)).distinctBy { it.id }
            all.sortedByDescending { it.time }.take(limit)
        }
}
