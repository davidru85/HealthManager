package com.ruizurraca.healthmanager.feature.insights

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** The two navigation arguments that name what a report is about (`docs/tasks/P19.md`, P19-17). */
object AiScopeArgs {
    const val KIND = "kind"
    const val KEY = "key"
}

/** The scope for those arguments, or null when they do not name one. */
fun aiScopeOf(
    kind: String?,
    key: String?,
): AiScope? =
    when {
        kind == "dashboard" -> AiScope.Dashboard
        key.isNullOrBlank() -> null
        else -> keyedScopeOf(kind, key)
    }

private fun keyedScopeOf(
    kind: String?,
    key: String,
): AiScope? =
    when (kind) {
        "trend" -> HealthDataType.entries.firstOrNull { it.name == key }?.let(AiScope::TypeTrend)
        "steps" -> dateOf(key)?.let(AiScope::StepsDay)
        "heartrate" -> dateOf(key)?.let(AiScope::HeartRateDayScope)
        "sleep" -> AiScope.SleepNight(key)
        "exercise" -> AiScope.ExerciseSessionScope(key)
        "weight" -> AiScope.WeightEntryScope(key)
        else -> null
    }

private fun dateOf(key: String): LocalDate? =
    try {
        LocalDate.parse(key)
    } catch (ignored: DateTimeParseException) {
        null
    }
