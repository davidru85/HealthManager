package com.ruizurraca.healthmanager.core.model.ai

import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/** What a report is about: the screen the AI pill was tapped on (ADR-039). */
sealed interface AiScope {
    data object Dashboard : AiScope

    data class TypeTrend(
        val type: HealthDataType,
    ) : AiScope

    data class StepsDay(
        val date: LocalDate,
    ) : AiScope

    data class SleepNight(
        val sessionId: String,
    ) : AiScope

    data class ExerciseSessionScope(
        val sessionId: String,
    ) : AiScope

    data class HeartRateDayScope(
        val date: LocalDate,
    ) : AiScope

    data class WeightEntryScope(
        val entryId: String,
    ) : AiScope
}
