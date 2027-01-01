package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.domain.metrics.SleepStageGrouping
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.HourlySteps
import com.ruizurraca.healthmanager.core.model.SleepNight
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.ai.AiUsual
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private const val MIN_DAYS = 5
private const val MIN_SESSIONS = 3
private const val MINUTES_PER_HOUR = 60.0
private const val PERCENT = 100

/** The "usual" block of each detail, or null when the history is too short to call anything usual. */
internal class AiUsualBuilder(
    private val data: AiDataSources,
    private val zone: ZoneId,
) {
    suspend fun steps(
        date: LocalDate,
        asOf: LocalTime?,
    ): AiUsual.Steps? {
        val days = before(date)
        val totals =
            data.steps
                .observeDaily(days)
                .first()
                .filter { it.date in days }
        if (totals.size < MIN_DAYS) return null
        val hours = totals.map { data.steps.observeHourlyDay(it.date).first() }.filter { it.isNotEmpty() }
        return AiUsual.Steps(
            averageTotal = totals.map { it.total }.average().roundToLong(),
            lowestTotal = totals.minOf { it.total },
            highestTotal = totals.maxOf { it.total },
            averageByAsOf = asOf?.takeIf { hours.size >= MIN_DAYS }?.let { time -> averageBy(hours, time) },
            peakHour =
                hours
                    .flatten()
                    .groupBy { it.hour }
                    .maxByOrNull { hour -> hour.value.sumOf { it.total } }
                    ?.key,
        )
    }

    /** The completed hours plus the elapsed share of the current one. */
    private fun averageBy(
        days: List<List<HourlySteps>>,
        time: LocalTime,
    ): Long =
        days
            .map { hours ->
                hours.sumOf { bucket ->
                    when {
                        bucket.hour < time.hour -> bucket.total.toDouble()
                        bucket.hour == time.hour -> bucket.total * time.minute / MINUTES_PER_HOUR
                        else -> 0.0
                    }
                }
            }.average()
            .roundToLong()

    suspend fun night(date: LocalDate): AiUsual.Night? {
        val days = before(date)
        val nights =
            data.sleep
                .observeDays(days)
                .first()
                .filter { it.date in days && it.night != null }
                .map { it to it.toAi(zone) }
        if (nights.size < MIN_DAYS) return null
        val resting =
            data.heartRate
                .observeDaily(days)
                .first()
                .filter { it.date in days }
                .mapNotNull { it.restingBpm }
        return AiUsual.Night(
            averageAsleepMinutes = nights.mapNotNull { it.second.asleepMinutes }.average().roundToLong(),
            bedTime = AiClockMath.typical(nights.mapNotNull { it.second.bedTime }),
            wakeTime = AiClockMath.typical(nights.mapNotNull { it.second.wakeTime }),
            stagePct = stageShares(nights.mapNotNull { it.first.night }.filter { it.hasStages }),
            restingBpm = resting.meanOrNull(),
        )
    }

    private fun stageShares(nights: List<SleepNight>): Map<SleepStageGroup, Int> {
        val perNight =
            nights
                .filter { it.inBed > Duration.ZERO }
                .map { night ->
                    night.stageTotals.entries
                        .groupBy({ SleepStageGrouping.of(it.key) }, { it.value.toMinutes() })
                        .mapValues { it.value.sum() * PERCENT / night.inBed.toMinutes().toDouble() }
                }
        return perNight
            .flatMap { it.keys }
            .distinct()
            .associateWith { group -> perNight.map { it[group] ?: 0.0 }.average().roundToInt() }
    }

    suspend fun exercise(session: ExerciseSession): AiUsual.Exercise? {
        val days = before(session.localDate)
        val type = ExerciseType.fromCode(session.exerciseTypeCode)
        val same =
            data.exercise
                .observeSessions(days)
                .first()
                .filter { it.localDate in days && ExerciseType.fromCode(it.exerciseTypeCode) == type }
        if (same.size < MIN_SESSIONS) return null
        val minutes = same.map { Duration.between(it.start, it.end).toMinutes() }
        val rates = same.mapNotNull { data.heartRate.observeRange(it.start, it.end).first() }
        return AiUsual.Exercise(
            sessions = same.size,
            averageMinutes = minutes.average().roundToLong(),
            longestMinutes = minutes.max(),
            averageBpm = rates.map { it.avgBpm }.meanOrNull(),
            maxBpm = rates.maxOfOrNull { it.maxBpm },
        )
    }

    suspend fun heartRate(date: LocalDate): AiUsual.HeartRate? {
        val days = before(date)
        val stats =
            data.heartRate
                .observeDaily(days)
                .first()
                .filter { it.date in days && it.toAiOrNull() != null }
        if (stats.size < MIN_DAYS) return null
        return AiUsual.HeartRate(
            minBpm = stats.mapNotNull { it.minBpm }.meanOrNull(),
            avgBpm = stats.mapNotNull { it.avgBpm }.meanOrNull(),
            maxBpm = stats.mapNotNull { it.maxBpm }.meanOrNull(),
            restingBpm = stats.mapNotNull { it.restingBpm }.meanOrNull(),
        )
    }

    private fun before(date: LocalDate) = date.minusDays(AiWindows.USUAL_DAYS)..date.minusDays(1)

    private fun List<Int>.meanOrNull(): Int? = if (isEmpty()) null else average().roundToInt()
}
