package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.ExerciseSession
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface ExerciseRepository {
    fun observeSessions(days: ClosedRange<LocalDate>): Flow<List<ExerciseSession>>

    /** One session by id; null when it no longer exists, which the screen renders as No records. */
    fun observeSession(id: String): Flow<ExerciseSession?>
}
