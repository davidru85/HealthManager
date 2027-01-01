package com.ruizurraca.healthmanager.core.ai.prompt

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ai.AiScope

/** Which scope reads which prompt file. The texts themselves live in `resources/prompts`. */
internal data class AiPrompt(
    /** The scope's name inside the JSON payload. */
    val name: String,
    val file: String,
)

internal object AiPrompts {
    fun of(scope: AiScope): AiPrompt =
        when (scope) {
            AiScope.Dashboard -> AiPrompt("DASHBOARD", "dashboard.txt")
            is AiScope.TypeTrend -> AiPrompt("TYPE_TREND", "trend-${metric(scope.type)}.txt")
            is AiScope.StepsDay -> AiPrompt("STEPS_DAY", "steps-day.txt")
            is AiScope.SleepNight -> AiPrompt("SLEEP_NIGHT", "sleep-night.txt")
            is AiScope.ExerciseSessionScope -> AiPrompt("EXERCISE_SESSION", "exercise-session.txt")
            is AiScope.HeartRateDayScope -> AiPrompt("HEART_RATE_DAY", "heart-rate-day.txt")
            is AiScope.WeightEntryScope -> AiPrompt("WEIGHT_ENTRY", "weight-entry.txt")
        }

    private fun metric(type: HealthDataType) =
        when (type) {
            HealthDataType.STEPS -> "steps"
            HealthDataType.CALORIES -> "calories"
            HealthDataType.WEIGHT -> "weight"
            HealthDataType.HEART_RATE -> "heart-rate"
            HealthDataType.SLEEP -> "sleep"
            HealthDataType.EXERCISE -> "exercise"
        }
}
