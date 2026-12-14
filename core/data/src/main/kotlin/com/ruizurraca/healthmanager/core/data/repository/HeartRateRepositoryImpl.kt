package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.di.DefaultDispatcher
import com.ruizurraca.healthmanager.core.data.mapping.toDomain
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class HeartRateRepositoryImpl
    @Inject
    constructor(
        private val databaseAccess: DatabaseAccess,
        @param:DefaultDispatcher private val default: CoroutineDispatcher,
    ) : HeartRateRepository {
        override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<HeartRateDaily>> =
            databaseAccess
                .observe { it.heartRateDao().observeDaily(days.start, days.endInclusive) }
                .map { rows -> rows.map { it.toDomain() } }
                .flowOn(default)
                .distinctUntilChanged()
    }
