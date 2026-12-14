package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.SleepNight
import com.ruizurraca.healthmanager.core.model.SleepSession
import com.ruizurraca.healthmanager.core.model.SleepStageType
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Detects naps (09:00-20:00 start, under three hours) and merges same-origin night sessions whose
 * gap is under two hours; the gap counts as awake time (ADR-013).
 */
class SleepAssembler(
    private val dayAssigner: DayAssigner,
) {
    fun isNap(session: SleepSession): Boolean {
        val start = dayAssigner.localDate(session.start, session.startOffsetSeconds).atStartOfDay()
        val localStart = LocalTime.ofInstant(session.start, offsetOf(session.startOffsetSeconds))
        val duration = Duration.between(session.start, session.end)
        return !localStart.isBefore(DomainConstants.NAP_START_FROM) &&
            localStart.isBefore(DomainConstants.NAP_START_TO) &&
            duration < DomainConstants.NAP_MAX_DURATION
    }

    fun assemble(sessions: List<SleepSession>): List<SleepDay> {
        val naps = sessions.filter { isNap(it) }
        val nightSessions = sessions.filterNot { isNap(it) }
        val nights =
            nightSessions
                .groupBy { it.originPackage }
                .flatMap { (_, originSessions) -> mergeOrigin(originSessions.sortedBy { it.start }) }
        return (nights.map { it.wakeDate to it } + naps.map { it.wakeDate to it })
            .groupBy({ pair -> pair.first }, { pair -> pair.second })
            .map { (date, items) ->
                SleepDay(
                    date = date,
                    night = items.filterIsInstance<SleepNight>().maxByOrNull { it.end },
                    naps = items.filterIsInstance<SleepSession>().sortedBy { it.start },
                )
            }.sortedBy { it.date }
    }

    private fun mergeOrigin(sessions: List<SleepSession>): List<SleepNight> {
        val groups = mutableListOf<MutableList<SleepSession>>()
        sessions.forEach { session ->
            val current = groups.lastOrNull()
            val gap = current?.last()?.let { Duration.between(it.end, session.start) }
            if (current != null && gap != null && gap < DomainConstants.SPLIT_NIGHT_MAX_GAP) {
                current += session
            } else {
                groups += mutableListOf(session)
            }
        }
        return groups.map { toNight(it) }
    }

    private fun toNight(sessions: List<SleepSession>): SleepNight {
        val start = sessions.first().start
        val end = sessions.last().end
        val inBed = Duration.between(start, end)
        val hasStages = sessions.all { it.stages.isNotEmpty() }
        val stageTotals =
            sessions
                .flatMap { it.stages }
                .groupBy { it.type }
                .mapValues { (_, stages) ->
                    stages.fold(Duration.ZERO) { acc, stage -> acc + Duration.between(stage.start, stage.end) }
                }
        val asleep =
            if (hasStages) {
                stageTotals.filterKeys { it in ASLEEP_STAGES }.values.fold(Duration.ZERO, Duration::plus)
            } else {
                sessions.fold(Duration.ZERO) { acc, session ->
                    acc + Duration.between(session.start, session.end)
                }
            }
        return SleepNight(
            wakeDate = dayAssigner.wakeDate(end, sessions.last().endOffsetSeconds),
            start = start,
            end = end,
            inBed = inBed,
            asleep = asleep,
            awake = inBed - asleep,
            stageTotals = stageTotals,
            hasStages = hasStages,
            sessionIds = sessions.map { it.id },
        )
    }

    private fun offsetOf(offsetSeconds: Int?): ZoneId =
        ZoneId.ofOffset("UTC", ZoneOffset.ofTotalSeconds(offsetSeconds ?: 0))

    private companion object {
        val ASLEEP_STAGES =
            setOf(
                SleepStageType.SLEEPING,
                SleepStageType.LIGHT,
                SleepStageType.DEEP,
                SleepStageType.REM,
            )
    }
}
