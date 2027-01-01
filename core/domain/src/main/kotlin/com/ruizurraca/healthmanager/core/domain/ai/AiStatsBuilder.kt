package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.ai.AiActiveStats
import com.ruizurraca.healthmanager.core.model.ai.AiDashboardStat
import com.ruizurraca.healthmanager.core.model.ai.AiDayValue
import com.ruizurraca.healthmanager.core.model.ai.AiExerciseStats
import com.ruizurraca.healthmanager.core.model.ai.AiHourlyKcal
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiRestingStats
import com.ruizurraca.healthmanager.core.model.ai.AiSleep
import com.ruizurraca.healthmanager.core.model.ai.AiSleepStats
import com.ruizurraca.healthmanager.core.model.ai.AiStats
import com.ruizurraca.healthmanager.core.model.ai.AiTypeMinutes
import com.ruizurraca.healthmanager.core.model.ai.AiWeightStats
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

private const val MIN_DAYS = 5
private const val WEEKS = 4
private const val USUAL_WEEKDAYS = 3

/** The figures a trend or the dashboard compares, so the model does no arithmetic (ADR-042). */
internal class AiStatsBuilder(
    private val data: AiDataSources,
    private val zone: ZoneId,
    private val unit: UnitSystem,
    private val today: LocalDate,
) {
    private val last30 = today.minusDays(AiWindows.USUAL_DAYS)..today.minusDays(1)
    private val previous30 = today.minusDays(2 * AiWindows.USUAL_DAYS)..today.minusDays(AiWindows.USUAL_DAYS + 1)

    /** [sent] is the payload as built so far, whose rows the period-long weight figures come from. */
    suspend fun trend(
        type: HealthDataType,
        sent: AiPayload,
    ): AiPayload {
        val recent = rows(type, previous30.start, today)
        val values = recent.perDay(type)
        val current = values.filterKeys { it in last30 }
        val base =
            AiStats(
                last30 = current.meanIfEnough(),
                previous30 = values.filterKeys { it in previous30 }.meanIfEnough(),
                highest = current.maxByOrNull { it.value }?.let { AiDayValue(it.key, it.value) },
                lowest = current.minByOrNull { it.value }?.let { AiDayValue(it.key, it.value) },
                weekday = current.filterKeys { !it.isWeekend() }.meanOrNull(),
                weekend = current.filterKeys { it.isWeekend() }.meanOrNull(),
            )
        val stats =
            when (type) {
                HealthDataType.STEPS -> base
                HealthDataType.CALORIES -> base.copy(calories = active(recent))
                HealthDataType.HEART_RATE -> base.copy(resting = resting(recent))
                HealthDataType.SLEEP ->
                    base.copy(
                        sleep =
                            sleep(
                                recent.sleep.filter {
                                    it.wakeDate >
                                        last30.start.minusDays(1)
                                },
                            ),
                    )
                HealthDataType.WEIGHT -> base.copy(weight = weight(rows(type, sent.period.from, sent.period.to)))
                HealthDataType.EXERCISE -> base.copy(exercise = exercise(recent))
            }
        return sent.copy(
            stats = stats.takeIf { it != AiStats() },
            typicalDayByHour = if (type == HealthDataType.CALORIES) typicalDay() else emptyList(),
        )
    }

    suspend fun dashboard(): Map<HealthDataType, AiDashboardStat> {
        val week = today.minusDays(AiWindows.WEEK_DAYS)..today.minusDays(1)
        val month = week.start.minusDays(AiWindows.USUAL_DAYS)..week.start.minusDays(1)
        return HealthDataType.entries
            .associateWith { type ->
                val values = rows(type, month.start, today).perDay(type)
                AiDashboardStat(
                    today = values[today],
                    last7 = values.filterKeys { it in week }.meanOrNull(),
                    previous30 = values.filterKeys { it in month }.meanOrNull(),
                )
            }.filterValues { it != AiDashboardStat(null, null, null) }
    }

    private suspend fun rows(
        type: HealthDataType,
        from: LocalDate,
        to: LocalDate,
    ): AiPayload {
        val period = AiPeriod(from, to)
        return AiPayload(com.ruizurraca.healthmanager.core.model.ai.AiScope.Dashboard, period, unit)
            .with(data, type, period, zone)
    }

    private fun active(recent: AiPayload): AiActiveStats? {
        val active = recent.calories.mapNotNull { row -> row.activeKcal?.let { row.date to it } }.toMap()
        return AiActiveStats(
            activeLast30 = active.filterKeys { it in last30 }.meanIfEnough(),
            activePrevious30 = active.filterKeys { it in previous30 }.meanIfEnough(),
        ).takeIf { it.activeLast30 != null || it.activePrevious30 != null }
    }

    private fun resting(recent: AiPayload): AiRestingStats? {
        val resting =
            recent.heartRateDaily
                .mapNotNull { row ->
                    row.restingBpm?.let { row.date to it.toDouble() }
                }.toMap()
        return AiRestingStats(
            restingLast30 = resting.filterKeys { it in last30 }.meanIfEnough(),
            restingPrevious30 = resting.filterKeys { it in previous30 }.meanIfEnough(),
        ).takeIf { it.restingLast30 != null || it.restingPrevious30 != null }
    }

    /** A night that ends today is complete, so it counts. */
    private fun sleep(rows: List<AiSleep>): AiSleepStats? {
        val beds = rows.mapNotNull { it.bedTime }
        if (beds.isEmpty()) return null
        val typicalBed = AiClockMath.typical(beds)
        return AiSleepStats(
            bedTime = typicalBed,
            wakeTime = AiClockMath.typical(rows.mapNotNull { it.wakeTime }),
            bedTimeSpreadMinutes = AiClockMath.spreadMinutes(beds, typicalBed),
            naps = rows.count { it.napMinutes > 0 },
        )
    }

    /** Real readings, never the weekly averages an old period is sent as. */
    private fun weight(period: AiPayload): AiWeightStats? {
        val first = period.weight.firstOrNull()?.let { AiDayValue(it.date, it.value) } ?: return null
        val latest = period.weight.last().let { AiDayValue(it.date, it.value) }
        return AiWeightStats(first, latest, roundToOneDecimal(latest.value - first.value))
    }

    private fun exercise(recent: AiPayload): AiExerciseStats? {
        val month = today.minusDays(AiWindows.USUAL_DAYS - 1)..today
        val sessions = recent.exercise.filter { it.date in month }
        if (sessions.isEmpty()) return null
        val blocks =
            (WEEKS - 1 downTo 0).map { back ->
                val end = today.minusDays(back * AiWindows.WEEK_DAYS)
                recent.exercise.filter { it.date in end.minusDays(AiWindows.WEEK_DAYS - 1)..end }.sumOf { it.minutes }
            }
        return AiExerciseStats(
            byType =
                sessions
                    .groupBy { it.type }
                    .map { (type, same) -> AiTypeMinutes(type, same.size, same.sumOf { it.minutes }) }
                    .sortedByDescending { it.minutes },
            weekMinutes = blocks,
            usualWeekdays =
                sessions
                    .groupingBy { it.date.dayOfWeek }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(USUAL_WEEKDAYS)
                    .filter { it.value > 1 }
                    .map { it.key },
            usualStartHour =
                sessions
                    .groupingBy { it.start.hour }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key,
        )
    }

    private suspend fun typicalDay(): List<AiHourlyKcal> =
        data.calories
            .observeHourly(last30)
            .first()
            .filter { it.date in last30 }
            .groupBy { it.hour }
            .toSortedMap()
            .map { (hour, rows) ->
                AiHourlyKcal(
                    hour,
                    rows.mapNotNull { it.totalKcal }.averageOrNull(),
                    rows.mapNotNull { it.activeKcal }.averageOrNull(),
                )
            }

    private fun List<Double>.averageOrNull() = if (isEmpty()) null else roundToOneDecimal(average())

    private fun Map<LocalDate, Double>.meanOrNull() = values.toList().averageOrNull()

    private fun Map<LocalDate, Double>.meanIfEnough() = if (size < MIN_DAYS) null else meanOrNull()

    private fun LocalDate.isWeekend() = dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY
}
