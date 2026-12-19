package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.WeightEntry
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface WeightRepository {
    fun observeEntries(days: ClosedRange<LocalDate>): Flow<List<WeightEntry>>

    fun observeLatest(): Flow<WeightEntry?>

    /** The newest non-duplicate entries, newest first, with no date window. */
    fun observeNewest(limit: Int): Flow<List<WeightEntry>>
}
