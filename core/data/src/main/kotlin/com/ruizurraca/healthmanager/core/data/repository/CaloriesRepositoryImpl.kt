package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.di.DefaultDispatcher
import com.ruizurraca.healthmanager.core.data.mapping.toDomain
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.HourlyCalories
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class CaloriesRepositoryImpl
    @Inject
    constructor(
        private val databaseAccess: DatabaseAccess,
        @param:DefaultDispatcher private val default: CoroutineDispatcher,
    ) : CaloriesRepository {
        override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailyCalories>> =
            databaseAccess
                .observe { it.caloriesDao().observeDaily(days.start, days.endInclusive) }
                .map { rows -> rows.map { it.toDomain() } }
                .flowOn(default)
                .distinctUntilChanged()

        override fun observeHourly(days: ClosedRange<LocalDate>): Flow<List<HourlyCalories>> =
            databaseAccess
                .observe { it.hourlyDao().observeCalories(days.start, days.endInclusive) }
                .map { rows ->
                    rows.map { row ->
                        HourlyCalories(
                            bucketStartEpochMs = row.bucketStartEpochMs,
                            date = row.localDate,
                            hour = row.hour,
                            utcOffsetSeconds = row.utcOffsetSeconds,
                            totalKcal = row.totalKcal,
                            activeKcal = row.activeKcal,
                        )
                    }
                }.flowOn(default)
                .distinctUntilChanged()
    }
