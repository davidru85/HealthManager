package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.WeightEntry
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

interface WeightRepository {
    fun observeEntries(days: ClosedRange<LocalDate>): Flow<List<WeightEntry>>

    fun observeLatest(): Flow<WeightEntry?>

    /** The newest non-duplicate entries, newest first, with no date window. */
    fun observeNewest(limit: Int): Flow<List<WeightEntry>>

    /** One entry by id; null when it no longer exists. */
    fun observeEntry(id: String): Flow<WeightEntry?>

    /** The newest non-duplicate entry strictly before [time], or null for the oldest. */
    fun observePreviousBefore(time: Instant): Flow<WeightEntry?>
}
