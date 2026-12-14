package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.di.DefaultDispatcher
import com.ruizurraca.healthmanager.core.data.mapping.toDomain
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.DayAssigner
import com.ruizurraca.healthmanager.core.domain.SleepAssembler
import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.model.SleepDay
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

/**
 * Reads one extra day on each side (the assembler merges sessions that cross a wake-date boundary)
 * and then keeps only the requested days.
 */
class SleepRepositoryImpl
    @Inject
    constructor(
        private val databaseAccess: DatabaseAccess,
        private val dayAssigner: DayAssigner,
        @param:DefaultDispatcher private val default: CoroutineDispatcher,
    ) : SleepRepository {
        private val assembler = SleepAssembler(dayAssigner)

        override fun observeDays(days: ClosedRange<LocalDate>): Flow<List<SleepDay>> =
            databaseAccess
                .observe {
                    it.sleepDao().observeSessionsWithStages(days.start.minusDays(1), days.endInclusive.plusDays(1))
                }.map { rows ->
                    assembler
                        .assemble(rows.map { it.toDomain() })
                        .filter { it.date in days }
                }.flowOn(default)
                .distinctUntilChanged()
    }
