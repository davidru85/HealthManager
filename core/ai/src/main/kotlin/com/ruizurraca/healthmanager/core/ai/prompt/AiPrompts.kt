package com.ruizurraca.healthmanager.core.ai.prompt

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiScope

private const val SLEEP = "reference/sleep.txt"
private const val ACTIVITY = "reference/activity.txt"

/** Which request reads which prompt files. The texts themselves live in `resources/prompts`. */
internal data class AiPrompt(
    /** The scope's name inside the JSON payload. */
    val name: String,
    val screen: String,
    /** The general guidance that may be quoted: only for night sleep and activity (ADR-042). */
    val references: List<String> = emptyList(),
)

internal object AiPrompts {
    fun of(payload: AiPayload): AiPrompt =
        when (val scope = payload.scope) {
            AiScope.Dashboard -> AiPrompt("DASHBOARD", "screens/dashboard.txt", listOf(SLEEP, ACTIVITY))
            is AiScope.TypeTrend -> trend(scope.type)
            is AiScope.StepsDay -> AiPrompt("STEPS_DAY", "screens/steps-day.txt")
            is AiScope.SleepNight -> sleep(isNap = payload.sleep.any { it.isNap })
            is AiScope.ExerciseSessionScope ->
                AiPrompt("EXERCISE_SESSION", "screens/exercise-session.txt", listOf(ACTIVITY))
            is AiScope.HeartRateDayScope -> AiPrompt("HEART_RATE_DAY", "screens/heart-rate-day.txt")
            is AiScope.WeightEntryScope -> AiPrompt("WEIGHT_ENTRY", "screens/weight-entry.txt")
        }

    private fun sleep(isNap: Boolean) =
        if (isNap) {
            AiPrompt("SLEEP_NIGHT", "screens/sleep-nap.txt")
        } else {
            AiPrompt("SLEEP_NIGHT", "screens/sleep-night.txt", listOf(SLEEP))
        }

    private fun trend(type: HealthDataType): AiPrompt {
        val (metric, references) =
            when (type) {
                HealthDataType.STEPS -> "steps" to emptyList()
                HealthDataType.CALORIES -> "calories" to emptyList()
                HealthDataType.WEIGHT -> "weight" to emptyList()
                HealthDataType.HEART_RATE -> "heart-rate" to emptyList()
                HealthDataType.SLEEP -> "sleep" to listOf(SLEEP)
                HealthDataType.EXERCISE -> "exercise" to listOf(ACTIVITY)
            }
        return AiPrompt("TYPE_TREND", "screens/trend-$metric.txt", references)
    }
}
