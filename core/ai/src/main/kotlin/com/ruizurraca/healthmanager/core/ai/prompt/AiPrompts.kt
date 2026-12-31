package com.ruizurraca.healthmanager.core.ai.prompt

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ai.AiScope

/** The text of every request (`docs/tasks/P19.md` §3.3): who the model is, what to look at and what to write. */
internal data class AiPrompt(
    val name: String,
    val role: String,
    val focus: String,
    val sections: String,
)

internal object AiPrompts {
    fun rules(language: String) =
        "Use only the data below. Cite concrete values and dates. If something is missing or sparse, say so once " +
            "and do not guess. Compare the person only with their own earlier data. Do not diagnose, do not score " +
            "their health and do not give medical advice. Write everything in $language. Use only these formats: " +
            "\"## \" and \"### \" headings, \"- \" bullets, \"---\" dividers, plain paragraphs and exactly one " +
            "line starting with \"> [!TIP]\". No bold, italics, tables, numbered lists, links or code. End with " +
            "one short line saying this is not medical advice."

    fun of(scope: AiScope): AiPrompt =
        when (scope) {
            AiScope.Dashboard ->
                AiPrompt(
                    "DASHBOARD",
                    "a health and wellness analyst",
                    "Review the recent data across all the metrics.",
                    "Summary; Cross-metric connections (only if the data supports them); By metric; Next steps",
                )
            is AiScope.TypeTrend ->
                AiPrompt(
                    "TYPE_TREND",
                    "an analyst of one metric: ${metric(scope.type)}",
                    "Describe how the ${metric(scope.type)} have evolved over the period.",
                    "Trend (improving, stable or declining, with numbers); Findings; Next steps",
                )
            is AiScope.StepsDay ->
                AiPrompt(
                    "STEPS_DAY",
                    "a supportive coach",
                    "Review the steps of one day.",
                    "Day summary; Hourly pattern; Next steps",
                )
            is AiScope.SleepNight ->
                AiPrompt(
                    "SLEEP_NIGHT",
                    "a sleep coach",
                    "Review one night of sleep.",
                    "Night summary; Stages; Overnight heart rate (only if present); Next steps",
                )
            is AiScope.ExerciseSessionScope ->
                AiPrompt(
                    "EXERCISE_SESSION",
                    "an athletic coach",
                    "Review one exercise session.",
                    "Session summary; Effort from heart rate (say so if absent); Next session",
                )
            is AiScope.HeartRateDayScope ->
                AiPrompt(
                    "HEART_RATE_DAY",
                    "a heart-rate analyst",
                    "Review the heart rate of one day.",
                    "Day summary; Hourly pattern; Next steps",
                )
            is AiScope.WeightEntryScope ->
                AiPrompt(
                    "WEIGHT_ENTRY",
                    "a weight-trend coach",
                    "Review the latest weight measurement against the earlier ones.",
                    "This measurement; Change against earlier entries; Next steps",
                )
        }

    private fun metric(type: HealthDataType) =
        when (type) {
            HealthDataType.STEPS -> "steps"
            HealthDataType.CALORIES -> "calories burned"
            HealthDataType.WEIGHT -> "body weight readings"
            HealthDataType.HEART_RATE -> "heart-rate figures"
            HealthDataType.SLEEP -> "nights of sleep"
            HealthDataType.EXERCISE -> "exercise sessions"
        }
}
