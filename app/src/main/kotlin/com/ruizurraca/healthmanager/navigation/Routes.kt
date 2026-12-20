package com.ruizurraca.healthmanager.navigation

import android.net.Uri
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
