package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.di.DefaultDispatcher
import com.ruizurraca.healthmanager.core.data.mapping.toDomain
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class ExerciseRepositoryImpl
    @Inject
    constructor(
        private val databaseAccess: DatabaseAccess,
        @param:DefaultDispatcher private val default: CoroutineDispatcher,
    ) : ExerciseRepository {
        override fun observeSessions(days: ClosedRange<LocalDate>): Flow<List<ExerciseSession>> =
            databaseAccess
                .observe { it.exerciseDao().observeSessions(days.start, days.endInclusive) }
                .map { rows -> rows.map { it.toDomain() } }
                .flowOn(default)
                .distinctUntilChanged()

        override fun observeSession(id: String): Flow<ExerciseSession?> =
            databaseAccess
                .observe { it.exerciseDao().observeSession(id) }
                .map { row -> row?.toDomain() }
                .flowOn(default)
                .distinctUntilChanged()
    }
