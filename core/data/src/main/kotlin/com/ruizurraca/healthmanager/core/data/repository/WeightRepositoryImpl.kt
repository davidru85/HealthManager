package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.di.DefaultDispatcher
import com.ruizurraca.healthmanager.core.data.mapping.toDomain
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import com.ruizurraca.healthmanager.core.model.WeightEntry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class WeightRepositoryImpl
    @Inject
    constructor(
        private val databaseAccess: DatabaseAccess,
        @param:DefaultDispatcher private val default: CoroutineDispatcher,
    ) : WeightRepository {
        override fun observeEntries(days: ClosedRange<LocalDate>): Flow<List<WeightEntry>> =
            databaseAccess
                .observe { it.weightDao().observeEntries(days.start, days.endInclusive) }
                .map { rows -> rows.map { it.toDomain() } }
                .flowOn(default)
                .distinctUntilChanged()

        override fun observeNewest(limit: Int): Flow<List<WeightEntry>> =
            databaseAccess
                .observe { it.weightDao().observeNewest(limit) }
                .map { rows -> rows.map { it.toDomain() } }

        override fun observeEntry(id: String): Flow<WeightEntry?> =
            databaseAccess
                .observe { it.weightDao().observeEntry(id) }
                .map { row -> row?.toDomain() }
                .flowOn(default)
                .distinctUntilChanged()

        override fun observePreviousBefore(time: java.time.Instant): Flow<WeightEntry?> =
            databaseAccess
                .observe { it.weightDao().observePreviousBefore(time.toEpochMilli()) }
                .map { row -> row?.toDomain() }
                .flowOn(default)
                .distinctUntilChanged()

        override fun observeLatest(): Flow<WeightEntry?> =
            databaseAccess
                .observe { it.weightDao().observeLatest() }
                .map { row -> row?.toDomain() }
                .flowOn(default)
                .distinctUntilChanged()
    }
