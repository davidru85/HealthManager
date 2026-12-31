// detekt 1.23.8 (Kotlin 2.0) cannot resolve suspend calls compiled with Kotlin 2.3 and reports every function
// whose only suspension point is one of them. detekt 2.0 does not; remove this with that migration.
@file:Suppress("RedundantSuspendModifier")

package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId

/** Adds the rows of one type over [period]: days with data only, oldest first. */
internal suspend fun AiPayload.with(
    data: AiDataSources,
    type: HealthDataType,
    period: AiPeriod,
    zone: ZoneId,
): AiPayload {
    val days = period.from..period.to
    return when (type) {
        HealthDataType.STEPS -> withSteps(data, days)
        HealthDataType.CALORIES -> withCalories(data, days)
        HealthDataType.WEIGHT -> withWeight(data, days, zone)
        HealthDataType.HEART_RATE -> withHeartRate(data, days)
        HealthDataType.SLEEP -> withSleep(data, days, zone)
        HealthDataType.EXERCISE -> withExercise(data, days, zone)
    }
}

private suspend fun AiPayload.withSteps(
    data: AiDataSources,
    days: ClosedRange<LocalDate>,
) = copy(
    steps =
        data.steps
            .observeDaily(days)
            .first()
            .filter { it.date in days }
            .sortedBy { it.date }
            .map { it.toAi() },
)

private suspend fun AiPayload.withCalories(
    data: AiDataSources,
    days: ClosedRange<LocalDate>,
) = copy(
    calories =
        data.calories
            .observeDaily(days)
            .first()
            .filter { it.date in days }
            .sortedBy { it.date }
            .map { it.toAi() },
)

private suspend fun AiPayload.withWeight(
    data: AiDataSources,
    days: ClosedRange<LocalDate>,
    zone: ZoneId,
) = copy(
    weight =
        data.weight
            .observeEntries(days)
            .first()
            .filter { it.localDate in days }
            .sortedBy { it.time }
            .map { it.toAi(unitSystem, zone) },
)

private suspend fun AiPayload.withHeartRate(
    data: AiDataSources,
    days: ClosedRange<LocalDate>,
) = copy(
    heartRateDaily =
        data.heartRate
            .observeDaily(days)
            .first()
            .filter { it.date in days }
            .sortedBy { it.date }
            .mapNotNull { it.toAiOrNull() },
)

private suspend fun AiPayload.withSleep(
    data: AiDataSources,
    days: ClosedRange<LocalDate>,
    zone: ZoneId,
) = copy(
    sleep =
        data.sleep
            .observeDays(days)
            .first()
            .filter { it.date in days && (it.night != null || it.naps.isNotEmpty()) }
            .sortedBy { it.date }
            .map { it.toAi(zone) },
)

private suspend fun AiPayload.withExercise(
    data: AiDataSources,
    days: ClosedRange<LocalDate>,
    zone: ZoneId,
) = copy(
    exercise =
        data.exercise
            .observeSessions(days)
            .first()
            .filter { it.localDate in days }
            .sortedBy { it.start }
            .map { it.toAi(zone) },
)

/** One number per day with data, the value a weekly row averages. */
internal fun AiPayload.perDay(type: HealthDataType): Map<LocalDate, Double> =
    when (type) {
        HealthDataType.STEPS -> steps.associate { it.date to it.total.toDouble() }
        HealthDataType.CALORIES ->
            calories.mapNotNull { row -> row.totalKcal?.let { row.date to it } }.toMap()
        HealthDataType.WEIGHT ->
            weight.groupBy { it.date }.mapValues { day -> day.value.map { it.value }.average() }
        HealthDataType.HEART_RATE ->
            heartRateDaily.mapNotNull { row -> row.avgBpm?.let { row.date to it.toDouble() } }.toMap()
        HealthDataType.SLEEP ->
            sleep.mapNotNull { row -> row.asleepMinutes?.let { row.wakeDate to it.toDouble() } }.toMap()
        HealthDataType.EXERCISE ->
            exercise.groupBy { it.date }.mapValues { day -> day.value.sumOf { it.minutes }.toDouble() }
    }
