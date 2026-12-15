package com.ruizurraca.healthmanager.core.data.sync.exercise

import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.dao.ExerciseDao
import com.ruizurraca.healthmanager.core.database.dao.SourcePriorityDao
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
) {
    suspend fun resolve(requested: Set<LocalDate>) {
        if (requested.isEmpty()) return
        val priority = SourcePriority(sourcePriorityDao.ordered(HealthDataType.EXERCISE.name))
        val from = requested.minOf { it }.minusDays(1)
        val to = requested.maxOf { it }.plusDays(1)
        transactionRunner.run {
            val candidates = exerciseDao.candidatesForDates(daysBetween(from, to))
            if (candidates.isEmpty()) return@run
            val flags =
                IntervalDeduplicator(priority).resolve(
                    candidates.map {
                        TimedInterval(
                            id = it.hcId,
                            origin = it.originPackage,
                            start = Instant.ofEpochMilli(it.startEpochMs),
                            end = Instant.ofEpochMilli(it.endEpochMs),
                        )
                    },
                )
            exerciseDao.clearDuplicates(candidates.map { it.hcId })
            flags.forEach { (id, winner) -> exerciseDao.markDuplicate(id, winner) }
        }
    }

    private fun daysBetween(
        from: LocalDate,
        to: LocalDate,
    ): List<LocalDate> = generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.toList()
}
