package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.SleepNight
import com.ruizurraca.healthmanager.core.model.SleepSession
import com.ruizurraca.healthmanager.core.model.SleepStageType
import java.time.Duration
import java.time.Instant

/**
 * Detects naps (09:00-20:00 start, under three hours) and merges same-origin night sessions whose
 * gap is under two hours; the gap counts as awake time (ADR-013).
 *
 * One app can write two sessions that overlap, or a session contained in another. The union of the
 * intervals is therefore what defines in-bed and asleep time: a sum of durations would make
 * `awake = inBed - asleep` negative and throw inside the card's flow.
 */
class SleepAssembler(
    private val dayAssigner: DayAssigner,
) {
    fun isNap(session: SleepSession): Boolean {
        val localStart = dayAssigner.localTime(session.start, session.startOffsetSeconds)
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
        // Days carry their own sessions: a merged night names the sessions it merged, and the list
        // shows one card per recorded session (ADR-026) without re-querying the database.
        val sessionDays = sessions.groupBy { it.wakeDate }
        return (nights.map { it.wakeDate to it } + naps.map { it.wakeDate to it })
            .groupBy({ pair -> pair.first }, { pair -> pair.second })
            .map { (date, items) ->
                val onDate = sessionDays[date].orEmpty().sortedBy { it.start }
                SleepDay(
                    date = date,
                    night = items.filterIsInstance<SleepNight>().maxByOrNull { it.inBed },
                    naps = items.filterIsInstance<SleepSession>().sortedBy { it.start },
                    sessions = onDate,
                )
            }.sortedBy { it.date }
    }

    /**
     * The night a session's detail shows: its own span for a nap, otherwise the merged night of its
     * origin that names it. Null when [sessionId] is not among [sessions].
     */
    fun nightOf(
        sessions: List<SleepSession>,
        sessionId: String,
    ): SleepNight? {
        val target = sessions.firstOrNull { it.id == sessionId }
        return when {
            target == null -> null
            isNap(target) -> toNight(listOf(target))
            else -> {
                val sameOrigin = sessions.filter { it.originPackage == target.originPackage && !isNap(it) }
                mergeOrigin(sameOrigin.sortedBy { it.start }).first { sessionId in it.sessionIds }
            }
        }
    }

    private fun mergeOrigin(sessions: List<SleepSession>): List<SleepNight> {
        val groups = mutableListOf<MutableList<SleepSession>>()
        sessions.forEach { session ->
            val current = groups.lastOrNull()
            // The gap is measured from the latest end of the group, not the previous session's end:
            // a contained session must not make the next one look like a separate night.
            val gap = current?.maxOf { it.end }?.let { Duration.between(it, session.start) }
            // A negative gap is an overlap: sessions are sorted by start, so it belongs to this group.
            val continues = gap != null && gap < DomainConstants.SPLIT_NIGHT_MAX_GAP
            if (current != null && continues) {
                current += session
            } else {
                groups += mutableListOf(session)
            }
        }
        return groups.map { toNight(it) }
    }

    private fun toNight(sessions: List<SleepSession>): SleepNight {
        val start = sessions.minOf { it.start }
        val last = sessions.maxBy { it.end }
        val end = last.end
        val inBed = Duration.between(start, end)
        val hasStages = sessions.all { it.stages.isNotEmpty() }
        val stageTotals =
            sessions
                .flatMap { it.stages }
                .groupBy { it.type }
                .mapValues { (_, stages) ->
                    stages.fold(Duration.ZERO) { acc, stage -> acc + Duration.between(stage.start, stage.end) }
                }
        // Decided per session: one without stages is asleep for its whole span, a staged one only in
        // its asleep stages.
        val asleepIntervals =
            sessions.flatMap { session ->
                if (session.stages.isEmpty()) {
                    listOf(session.start to session.end)
                } else {
                    session.stages.filter { it.type in ASLEEP_STAGES }.map { it.start to it.end }
                }
            }
        // Clamped to the night's own span and unioned: overlapping sessions from one app count once.
        val asleep = unionDuration(asleepIntervals.map { (s, e) -> maxOf(s, start) to minOf(e, end) })
        return SleepNight(
            wakeDate = dayAssigner.wakeDate(end, last.endOffsetSeconds),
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

    /** Total time covered by [intervals], counting overlapping spans once. */
    private fun unionDuration(intervals: List<Pair<Instant, Instant>>): Duration {
        var total = Duration.ZERO
        var coveredUntil: Instant? = null
        intervals.filter { it.second > it.first }.sortedBy { it.first }.forEach { (s, e) ->
            val from = coveredUntil?.let { maxOf(it, s) } ?: s
            if (e > from) {
                total += Duration.between(from, e)
                coveredUntil = e
            }
        }
        return total
    }

    private companion object {
        val ASLEEP_STAGES =
            setOf(
                SleepStageType.SLEEPING,
                SleepStageType.LIGHT,
                SleepStageType.DEEP,
                SleepStageType.REM,
                // Counts as Light everywhere (SleepStageGrouping), so it is asleep on the card too.
                SleepStageType.UNKNOWN,
            )
    }
}
