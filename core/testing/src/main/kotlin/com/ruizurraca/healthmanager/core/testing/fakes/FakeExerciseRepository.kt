package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

class FakeExerciseRepository : ExerciseRepository {
    val data = MutableStateFlow<List<ExerciseSession>>(emptyList())

    override fun observeSessions(days: ClosedRange<LocalDate>): Flow<List<ExerciseSession>> = data
}
