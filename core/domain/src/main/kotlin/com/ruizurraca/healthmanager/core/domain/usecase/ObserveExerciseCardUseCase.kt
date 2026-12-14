package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ObserveExerciseCardUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val exerciseRepository: ExerciseRepository,
) {
    operator fun invoke(): Flow<TypeCard<ExerciseSummary>> =
        typeCardFlow(
            type = HealthDataType.EXERCISE,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today -> exerciseRepository.observeSessions(today.minusDays(RECENT_OFFSET.toLong())..today) },
            toContent = { today, sessions -> toSummary(today, sessions) },
        )

    private fun toSummary(
        today: LocalDate,
        sessions: List<ExerciseSession>,
    ): ExerciseSummary? =
        if (sessions.isEmpty()) {
            null
        } else {
            ExerciseSummary(
                today = sessions.filter { it.localDate == today },
                recent = sessions.sortedByDescending { it.start },
            )
        }

    private companion object {
        const val RECENT_OFFSET = CARD_RECENT_DAYS - 1
    }
}
