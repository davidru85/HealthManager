package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.domain.format.Conversions
import com.ruizurraca.healthmanager.core.domain.metrics.SleepStageGrouping
import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.model.ai.AiCalories
import com.ruizurraca.healthmanager.core.model.ai.AiExercise
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateDay
import com.ruizurraca.healthmanager.core.model.ai.AiSleep
import com.ruizurraca.healthmanager.core.model.ai.AiSteps
import com.ruizurraca.healthmanager.core.model.ai.AiWeight
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/** Domain rows to payload rows. Ids, origins, titles and notes have nowhere to go. */
internal fun DailySteps.toAi() = AiSteps(date, total)

internal fun DailyCalories.toAi() = AiCalories(date, totalKcal, activeKcal)

/** A day with neither readings nor a resting value carries nothing, so it has no row. */
internal fun HeartRateDaily.toAiOrNull(): AiHeartRateDay? =
    if (listOf(minBpm, avgBpm, maxBpm, restingBpm).all { it == null }) {
        null
    } else {
        AiHeartRateDay(date, minBpm, avgBpm, maxBpm, restingBpm)
    }

internal fun WeightEntry.toAi(
    unit: UnitSystem,
    zone: ZoneId,
): AiWeight {
    val value = if (unit == UnitSystem.IMPERIAL) Conversions.kgToLb(kg) else kg
    return AiWeight(localDate, wallClock(time, offsetSeconds, zone), roundToOneDecimal(value))
}

internal fun ExerciseSession.toAi(zone: ZoneId) =
    AiExercise(
        date = localDate,
        start = wallClock(start, startOffsetSeconds, zone),
        type = ExerciseType.fromCode(exerciseTypeCode).labelKey,
        minutes = Duration.between(start, end).toMinutes(),
    )

internal fun SleepDay.toAi(zone: ZoneId): AiSleep {
    val bedOffset = sessions.firstOrNull { it.start == night?.start }?.startOffsetSeconds
    val wakeOffset = sessions.firstOrNull { it.end == night?.end }?.endOffsetSeconds
    return AiSleep(
        wakeDate = date,
        bedTime = night?.let { wallClock(it.start, bedOffset, zone) },
        wakeTime = night?.let { wallClock(it.end, wakeOffset, zone) },
        inBedMinutes = night?.inBed?.toMinutes(),
        asleepMinutes = night?.asleep?.toMinutes(),
        stageMinutes =
            night
                ?.takeIf { it.hasStages }
                ?.stageTotals
                ?.entries
                ?.groupBy({ SleepStageGrouping.of(it.key) }, { it.value.toMinutes() })
                ?.mapValues { it.value.sum() }
                .orEmpty(),
        napMinutes = naps.sumOf { Duration.between(it.start, it.end).toMinutes() },
    )
}

/** The writer's clock when the record has an offset, the device zone otherwise, to the minute. */
internal fun wallClock(
    instant: Instant,
    offsetSeconds: Int?,
    zone: ZoneId,
): LocalTime =
    LocalTime
        .ofInstant(instant, offsetSeconds?.let(ZoneOffset::ofTotalSeconds) ?: zone)
        .truncatedTo(ChronoUnit.MINUTES)
