package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class FakeExerciseRepository : ExerciseRepository {
    val data = MutableStateFlow<List<ExerciseSession>>(emptyList())

    var observed: ClosedRange<LocalDate>? = null

    val sessions = MutableStateFlow<Map<String, ExerciseSession>>(emptyMap())

    override fun observeSessions(days: ClosedRange<LocalDate>): Flow<List<ExerciseSession>> {
        observed = days
        return data
    }

    override fun observeSession(id: String): Flow<ExerciseSession?> = sessions.map { it[id] }
}
