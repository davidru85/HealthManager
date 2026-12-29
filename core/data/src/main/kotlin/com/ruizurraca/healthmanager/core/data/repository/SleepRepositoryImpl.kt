package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.di.DefaultDispatcher
import com.ruizurraca.healthmanager.core.data.mapping.toDomain
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.DayAssigner
import com.ruizurraca.healthmanager.core.domain.SleepAssembler
import com.ruizurraca.healthmanager.core.domain.metrics.SleepStageGrouping
import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.SleepDetail
import com.ruizurraca.healthmanager.core.model.SleepSession
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.SleepStageSegment
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject

/**
 * Reads one extra day on each side (the assembler merges sessions that cross a wake-date boundary)
 * and then keeps only the requested days.
 */
class SleepRepositoryImpl
    @Inject
    constructor(
        private val databaseAccess: DatabaseAccess,
        private val dayAssigner: DayAssigner,
        @param:DefaultDispatcher private val default: CoroutineDispatcher,
    ) : SleepRepository {
        private val assembler = SleepAssembler(dayAssigner)

        override fun observeDays(days: ClosedRange<LocalDate>): Flow<List<SleepDay>> =
            databaseAccess
                .observe {
                    it.sleepDao().observeSessionsWithStages(days.start.minusDays(1), days.endInclusive.plusDays(1))
                }.map { rows ->
                    assembler
                        .assemble(rows.map { it.toDomain() })
                        .filter { it.date in days }
                }.flowOn(default)
                .distinctUntilChanged()

        /**
         * Reads the session's own wake date (with one day of slack, because the assembler merges across
         * midnight), assembles that window, and returns the merged night that names this session so a
         * split night's second card opens the whole night. A nap is not merged: its own span is shown.
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun observeDetail(sessionId: String): Flow<SleepDetail?> =
            databaseAccess
                .observe { database ->
                    database
                        .sleepDao()
                        .observeWakeDate(sessionId)
                        .flatMapLatest { date ->
                            if (date == null) {
                                flowOf(emptyList())
                            } else {
                                database
                                    .sleepDao()
                                    .observeSessionsWithStages(date.minusDays(1), date.plusDays(1))
                            }
                        }
                }.map { rows -> toDetail(sessionId, rows.map { it.toDomain() }) }
                .flowOn(default)
                .distinctUntilChanged()

        private fun toDetail(
            sessionId: String,
            sessions: List<SleepSession>,
        ): SleepDetail? {
            val target = sessions.firstOrNull { it.id == sessionId } ?: return null
            val day = assembler.assemble(sessions).firstOrNull { target.id in it.sessions.map { s -> s.id } }
            val spans =
                if (day == null || assembler.isNap(target)) {
                    listOf(target)
                } else {
                    day.sessions.filterNot { assembler.isNap(it) }
                }
            val start = spans.minOf { it.start }
            val end = spans.maxOf { it.end }
            val segments =
                spans
                    .flatMap { session ->
                        session.stages.map { stage ->
                            SleepStageSegment(
                                group = SleepStageGrouping.of(stage.type),
                                start = stage.start,
                                end = stage.end,
                            )
                        }
                    }.sortedBy { it.start }
            val breakdown =
                segments
                    .groupBy { it.group }
                    .mapValues { (_, list) ->
                        list.fold(Duration.ZERO) { acc, segment -> acc + Duration.between(segment.start, segment.end) }
                    }
            // A session without stages is asleep for its whole span, as on the card.
            val unstaged =
                spans
                    .filter { it.stages.isEmpty() }
                    .fold(Duration.ZERO) { acc, session -> acc + Duration.between(session.start, session.end) }
            val asleep =
                breakdown.entries
                    .filter { it.key != SleepStageGroup.AWAKE }
                    .fold(unstaged) { acc, entry -> acc + entry.value }
            return SleepDetail(
                wakeDate = day?.date ?: target.wakeDate,
                start = start,
                end = end,
                inBed = Duration.between(start, end),
                duration = asleep,
                segments = segments,
                breakdown = breakdown,
                startOffsetSeconds = spans.minBy { it.start }.startOffsetSeconds,
                endOffsetSeconds = spans.maxBy { it.end }.endOffsetSeconds,
            )
        }
    }
