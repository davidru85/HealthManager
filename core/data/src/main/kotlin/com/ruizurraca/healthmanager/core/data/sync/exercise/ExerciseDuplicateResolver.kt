package com.ruizurraca.healthmanager.core.data.sync.exercise

import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.dao.ExerciseDao
import com.ruizurraca.healthmanager.core.database.dao.SourcePriorityDao
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.domain.IntervalDeduplicator
import com.ruizurraca.healthmanager.core.domain.SourcePriority
import com.ruizurraca.healthmanager.core.domain.TimedInterval
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant
import java.time.LocalDate

/**
 * Overlap dedup for exercise: two sessions from different origins that overlap by at least half are
 * the same workout. Candidates are read from the requested days and their neighbours, because a
 * session can span a day boundary.
 */
class ExerciseDuplicateResolver(
    private val exerciseDao: ExerciseDao,
    private val sourcePriorityDao: SourcePriorityDao,
    private val transactionRunner: TransactionRunner,
    private val sourcePriorityStore: com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore? = null,
) {
    suspend fun resolve(requested: Set<LocalDate>) {
        if (requested.isEmpty()) return
        val from = requested.minOf { it }.minusDays(1)
        val to = requested.maxOf { it }.plusDays(1)
        transactionRunner.run {
            val candidates =
                daysBetween(from, to)
                    .chunked(com.ruizurraca.healthmanager.core.domain.DomainConstants.IN_CLAUSE_CHUNK)
                    .flatMap { exerciseDao.candidatesForDates(it) }
            if (candidates.isEmpty()) return@run
            // Candidates first, then the ranking: a brand-new app must be rankable in this same run.
            sourcePriorityStore?.appendNewOrigins(
                HealthDataType.EXERCISE,
                candidates.map { it.originPackage }.distinct(),
            )
            val priority = SourcePriority(sourcePriorityDao.ordered(HealthDataType.EXERCISE.name))
            val generic = DomainConstants.GENERIC_EXERCISE_TYPE_CODE
            val flags =
                IntervalDeduplicator(priority, sameKind = { a, b -> a == b || a == generic || b == generic }).resolve(
                    candidates.map {
                        TimedInterval(
                            id = it.hcId,
                            origin = it.originPackage,
                            start = Instant.ofEpochMilli(it.startEpochMs),
                            end = Instant.ofEpochMilli(it.endEpochMs),
                            kind = it.exerciseType,
                        )
                    },
                )
            candidates
                .map { it.hcId }
                .chunked(com.ruizurraca.healthmanager.core.domain.DomainConstants.IN_CLAUSE_CHUNK)
                .forEach { exerciseDao.clearDuplicates(it) }
            flags.forEach { (id, winner) -> exerciseDao.markDuplicate(id, winner) }
        }
    }

    private fun daysBetween(
        from: LocalDate,
        to: LocalDate,
    ): List<LocalDate> = generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.toList()
}
