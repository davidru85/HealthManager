package com.ruizurraca.healthmanager.core.model.ai

import com.ruizurraca.healthmanager.core.model.UnitSystem

/**
 * Everything an AI request may carry (ADR-040, `docs/tasks/P19.md` §3). A field that is not here cannot be
 * sent: no id, origin package, zone id, title or note has a place to go.
 */
data class AiPayload(
    val scope: AiScope,
    val period: AiPeriod,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val steps: List<AiSteps> = emptyList(),
    val stepsHourly: List<AiHourlySteps> = emptyList(),
    val calories: List<AiCalories> = emptyList(),
    val weight: List<AiWeight> = emptyList(),
    val heartRateDaily: List<AiHeartRateDay> = emptyList(),
    val heartRateHourly: List<AiHeartRateHour> = emptyList(),
    val sleep: List<AiSleep> = emptyList(),
    val stages: List<AiSleepStageBlock> = emptyList(),
    val exercise: List<AiExercise> = emptyList(),
    val heartRateWindow: AiHeartRateWindow? = null,
    val weeks: List<AiWeek> = emptyList(),
) {
    val hasData: Boolean
        get() =
            listOf(
                steps,
                stepsHourly,
                calories,
                weight,
                heartRateDaily,
                heartRateHourly,
                sleep,
                exercise,
                weeks,
            ).any { it.isNotEmpty() } || heartRateWindow != null
}
