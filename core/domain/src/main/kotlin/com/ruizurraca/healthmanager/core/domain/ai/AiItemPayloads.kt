// detekt 1.23.8 (Kotlin 2.0) cannot resolve suspend calls compiled with Kotlin 2.3 and reports every function
// whose only suspension point is one of them. detekt 2.0 does not; remove this with that migration.
@file:Suppress("RedundantSuspendModifier")

package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiHourlySteps
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiSleep
import com.ruizurraca.healthmanager.core.model.ai.AiSleepStageBlock
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The payloads about one day, session or entry. Each returns null when Room holds nothing for it, which
 * the caller turns into an empty payload.
 */
internal class AiItemPayloads(
    private val data: AiDataSources,
    private val zone: ZoneId,
    private val unit: UnitSystem,
    private val budget: AiBudget,
) {
    suspend fun stepsDay(scope: AiScope.StepsDay): AiPayload {
        val total = data.steps.observeDay(scope.date).first()
        val hours = data.steps.observeHourlyDay(scope.date).first()
        return payload(scope, scope.date).copy(
            steps = listOfNotNull(total?.toAi()),
            stepsHourly = hours.sortedBy { it.bucketStartEpochMs }.map { AiHourlySteps(it.hour, it.total) },
        )
    }

    suspend fun sleepNight(scope: AiScope.SleepNight): AiPayload? {
        val night = data.sleep.observeDetail(scope.sessionId).first() ?: return null
        val offset = night.startOffsetSeconds
        val row =
            AiSleep(
                wakeDate = night.wakeDate,
                bedTime = wallClock(night.start, offset, zone),
                wakeTime = wallClock(night.end, night.endOffsetSeconds, zone),
                inBedMinutes = night.inBed.toMinutes(),
                asleepMinutes = night.duration.toMinutes(),
                stageMinutes = night.breakdown.mapValues { it.value.toMinutes() },
                napMinutes = 0,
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
        )
    }

    suspend fun exerciseSession(scope: AiScope.ExerciseSessionScope): AiPayload? {
        val session = data.exercise.observeSession(scope.sessionId).first() ?: return null
        return payload(scope, session.localDate).copy(
            exercise = listOf(session.toAi(zone)),
            heartRateWindow = window(session.start, session.end, session.startOffsetSeconds),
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
        return payload(scope, scope.date).copy(
            heartRateDaily = stats.mapNotNull { it.toAiOrNull() },
            heartRateHourly = range?.let { AiHeartRateWindowBuilder.hourly(it, zone) }.orEmpty(),
        )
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
        return AiPayload(scope, AiPeriod(from, entry.localDate), unit, weight = sent.map { it.toAi(unit, zone) })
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
