package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.domain.metrics.SleepDetailMath
import com.ruizurraca.healthmanager.core.domain.metrics.StepsChartMath
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiDelta
import com.ruizurraca.healthmanager.core.model.ai.AiHourlySteps
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiSleep
import com.ruizurraca.healthmanager.core.model.ai.AiSleepStageBlock
import com.ruizurraca.healthmanager.core.model.ai.AiWeightChange
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private const val PERCENT = 100

/**
 * The payloads about one day, session or entry. Each returns null when Room holds nothing for it, which
 * the caller turns into an empty payload.
 */
internal class AiItemPayloads(
    private val data: AiDataSources,
    private val zone: ZoneId,
    private val unit: UnitSystem,
    private val budget: AiBudget,
    private val today: LocalDate,
    private val time: LocalTime,
) {
    private val usual = AiUsualBuilder(data, zone)

    suspend fun stepsDay(scope: AiScope.StepsDay): AiPayload {
        val total = data.steps.observeDay(scope.date).first()
        val hours = data.steps.observeHourlyDay(scope.date).first()
        val day =
            payload(scope, scope.date).copy(
                steps = listOfNotNull(total?.toAi()),
                stepsHourly = hours.sortedBy { it.bucketStartEpochMs }.map { AiHourlySteps(it.hour, it.total) },
                peakHour = StepsChartMath.peak(hours)?.hour,
            )
        if (!day.hasData) return day
        return day.copy(usual = usual.steps(scope.date, time.takeIf { scope.date == today }))
    }

    suspend fun sleepNight(scope: AiScope.SleepNight): AiPayload? {
        val night = data.sleep.observeDetail(scope.sessionId).first() ?: return null
        val offset = night.startOffsetSeconds
        val isNap =
            data.sleep
                .observeDays(night.wakeDate..night.wakeDate)
                .first()
                .any { day -> day.naps.any { it.id == scope.sessionId } }
        val inBed = night.inBed.toMinutes()
        val row =
            AiSleep(
                wakeDate = night.wakeDate,
                bedTime = wallClock(night.start, offset, zone),
                wakeTime = wallClock(night.end, night.endOffsetSeconds, zone),
                inBedMinutes = night.inBed.toMinutes(),
                asleepMinutes = night.duration.toMinutes(),
                stageMinutes = night.breakdown.mapValues { it.value.toMinutes() },
                napMinutes = 0,
                isNap = isNap,
                asleepPct = if (inBed == 0L) null else (night.duration.toMinutes() * PERCENT / inBed).toInt(),
                stagePct = SleepDetailMath.percentages(night),
                awakeBlocks =
                    SleepDetailMath
                        .segments(night)
                        .count { it.group == SleepStageGroup.AWAKE }
                        .takeIf { night.segments.isNotEmpty() },
            )
        val stages =
            night.segments.takeIf { budget == AiBudget.FULL }.orEmpty().map {
                AiSleepStageBlock(
                    it.group,
                    wallClock(it.start, offset, zone),
                    Duration.between(it.start, it.end).toMinutes(),
                )
            }
        return payload(scope, night.wakeDate).copy(
            sleep = listOf(row),
            stages = stages,
            heartRateWindow = window(night.start, night.end, offset),
            usual = if (isNap) null else usual.night(night.wakeDate),
        )
    }

    suspend fun exerciseSession(scope: AiScope.ExerciseSessionScope): AiPayload? {
        val session = data.exercise.observeSession(scope.sessionId).first() ?: return null
        return payload(scope, session.localDate).copy(
            exercise = listOf(session.toAi(zone)),
            heartRateWindow = window(session.start, session.end, session.startOffsetSeconds),
            usual = usual.exercise(session),
            last7DaysMinutes = minutesOfWeek(session.localDate),
        )
    }

    suspend fun heartRateDay(scope: AiScope.HeartRateDayScope): AiPayload {
        val stats =
            data.heartRate
                .observeDaily(scope.date..scope.date)
                .first()
                .filter { it.date == scope.date }
        val start = scope.date.atStartOfDay(zone).toInstant()
        val end =
            scope.date
                .plusDays(1)
                .atStartOfDay(zone)
                .toInstant()
        val range = data.heartRate.observeRange(start, end).first()
        val day =
            payload(scope, scope.date).copy(
                heartRateDaily = stats.mapNotNull { it.toAiOrNull() },
                heartRateHourly = range?.let { AiHeartRateWindowBuilder.hourly(it, zone) }.orEmpty(),
            )
        if (!day.hasData) return day
        return day.copy(usual = usual.heartRate(scope.date))
    }

    suspend fun weightEntry(scope: AiScope.WeightEntryScope): AiPayload? {
        val entry = data.weight.observeEntry(scope.entryId).first() ?: return null
        val from = entry.localDate.minusDays(AiWindows.DAILY_DAYS.toLong())
        val earlier =
            data.weight
                .observeEntries(from..entry.localDate)
                .first()
                .filter { it.localDate >= from && it.time < entry.time }
                .sortedBy { it.time }
        val entries = earlier + entry
        val sent = if (budget == AiBudget.FULL) entries else entries.takeLast(AiWindows.COMPACT_ENTRIES)
        val isLatest =
            data.weight
                .observeEntries(entry.localDate..maxOf(today, entry.localDate))
                .first()
                .none { it.time > entry.time }
        return AiPayload(
            scope,
            AiPeriod(from, entry.localDate),
            unit,
            weight = sent.map { it.toAi(unit, zone) },
            change = change(entry, earlier),
            isLatest = isLatest,
        )
    }

    private suspend fun change(
        entry: WeightEntry,
        earlier: List<WeightEntry>,
    ): AiWeightChange? {
        fun delta(other: WeightEntry?) =
            other?.let {
                val value = entry.toAi(unit, zone).value - it.toAi(unit, zone).value
                AiDelta(roundToOneDecimal(value), it.localDate)
            }
        val month = entry.localDate.minusDays(AiWindows.USUAL_DAYS)
        val change =
            AiWeightChange(
                sincePrevious = delta(data.weight.observePreviousBefore(entry.time).first()),
                since30Days = delta(earlier.lastOrNull { it.localDate <= month }),
                sinceOldest = delta(earlier.firstOrNull()),
            )
        return change.takeIf { it != AiWeightChange(null, null, null) }
    }

    /** All exercise recorded in the seven days that end on [date]. */
    private suspend fun minutesOfWeek(date: LocalDate): Long {
        val week = date.minusDays(AiWindows.WEEK_DAYS - 1)..date
        return data.exercise
            .observeSessions(week)
            .first()
            .filter { it.localDate in week }
            .sumOf { Duration.between(it.start, it.end).toMinutes() }
    }

    private suspend fun window(
        start: Instant,
        end: Instant,
        startOffsetSeconds: Int?,
    ) = data.heartRate
        .observeRange(start, end)
        .first()
        ?.let { AiHeartRateWindowBuilder.window(it, budget, startOffsetSeconds, zone) }

    private fun payload(
        scope: AiScope,
        date: LocalDate,
    ) = AiPayload(scope, AiPeriod(date, date), unit)
}
