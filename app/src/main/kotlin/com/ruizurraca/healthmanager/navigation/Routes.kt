package com.ruizurraca.healthmanager.navigation

import android.net.Uri
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import java.time.LocalDate
import java.time.format.DateTimeParseException

object Routes {
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val STEPS = "steps"
    const val STEPS_DAY = "steps/{date}"
    const val SLEEP = "sleep"
    const val SLEEP_DETAIL = "sleep/{sessionId}"
    const val WEIGHT = "weight"
    const val CALORIES = "calories"
    const val EXERCISE = "exercise"
    const val EXERCISE_DETAIL = "exercise/{sessionId}"

    const val HEART_RATE = "heartrate"
    const val HEART_RATE_DAY = "heartrate/{date}"
    const val WEIGHT_DETAIL = "weight/{weightId}"

    /** The AI report (P19-17): what it is about travels in the two arguments `aiScopeOf` reads. */
    const val INSIGHTS = "insights/{kind}?key={key}"

    fun insights(scope: AiScope): String =
        when (scope) {
            AiScope.Dashboard -> "insights/dashboard"
            is AiScope.TypeTrend -> report("trend", scope.type.name)
            is AiScope.StepsDay -> report("steps", scope.date.toString())
            is AiScope.HeartRateDayScope -> report("heartrate", scope.date.toString())
            is AiScope.SleepNight -> report("sleep", scope.sessionId)
            is AiScope.ExerciseSessionScope -> report("exercise", scope.sessionId)
            is AiScope.WeightEntryScope -> report("weight", scope.entryId)
        }

    private fun report(
        kind: String,
        key: String,
    ): String = "insights/$kind?key=${Uri.encode(key)}"

    fun stepsDay(date: LocalDate): String = "steps/$date"

    fun sleepDetail(sessionId: String): String = "sleep/${Uri.encode(sessionId)}"

    fun exerciseDetail(sessionId: String): String = "exercise/${Uri.encode(sessionId)}"

    fun heartRateDay(date: LocalDate): String = "heartrate/$date"

    fun weightDetail(weightId: String): String = "weight/${Uri.encode(weightId)}"

    fun parseDate(raw: String?): LocalDate? =
        raw?.let {
            try {
                LocalDate.parse(it)
            } catch (_: DateTimeParseException) {
                null
            }
        }
}
