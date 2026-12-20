package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.di.DefaultDispatcher
import com.ruizurraca.healthmanager.core.data.mapping.toDomain
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HourlySteps
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class StepsRepositoryImpl
    @Inject
    constructor(
        private val databaseAccess: DatabaseAccess,
        @param:DefaultDispatcher private val default: CoroutineDispatcher,
    ) : StepsRepository {
        override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailySteps>> =
            databaseAccess
                .observe { it.stepsDao().observeDaily(days.start, days.endInclusive) }
                .map { rows -> rows.map { it.toDomain() } }
                .flowOn(default)
                .distinctUntilChanged()

        override fun observeDay(date: LocalDate): Flow<DailySteps?> =
            databaseAccess
                .observe { it.stepsDao().observeDay(date) }
                .map { row -> row?.toDomain() }
                .flowOn(default)
                .distinctUntilChanged()

        override fun observeHourlyDay(date: LocalDate): Flow<List<HourlySteps>> =
            databaseAccess
                .observe { it.hourlyDao().observeStepsOn(date) }
                .map { rows -> rows.map { it.toDomain() } }
                .flowOn(default)
                .distinctUntilChanged()
    }
