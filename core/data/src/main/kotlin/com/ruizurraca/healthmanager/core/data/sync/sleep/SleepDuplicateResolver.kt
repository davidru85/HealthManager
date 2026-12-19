package com.ruizurraca.healthmanager.core.data.sync.sleep

import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.dao.SleepDao
import com.ruizurraca.healthmanager.core.database.dao.SourcePriorityDao
import com.ruizurraca.healthmanager.core.domain.IntervalDeduplicator
import com.ruizurraca.healthmanager.core.domain.SourcePriority
import com.ruizurraca.healthmanager.core.domain.TimedInterval
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant
import java.time.LocalDate

/**
 * Overlap dedup for sleep: two sessions from different origins that overlap by at least half are the
 * same night or nap, and the configured source priority picks the winner.
 *
 * Before this existed nothing flagged sleep duplicates, so two apps recording the same nap showed it
 * twice and the "night" was simply whichever session ended latest, ignoring the priority.
 */
class SleepDuplicateResolver(
    private val sleepDao: SleepDao,
    private val sourcePriorityDao: SourcePriorityDao,
    private val transactionRunner: TransactionRunner,
    private val sourcePriorityStore: com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore? = null,
) {
    suspend fun resolve(requested: Set<LocalDate>) {
        if (requested.isEmpty()) return
        // The resolver is asked for whole days of every sync; a 30-day cap keeps one query bounded.
        daysBetween(requested.minOf { it }.minusDays(1), requested.maxOf { it }.plusDays(1))
            .chunked(MAX_DAYS)
            .forEach { dates -> resolveChunk(dates) }
    }

    private suspend fun resolveChunk(dates: List<LocalDate>) {
        transactionRunner.run {
            val candidates = sleepDao.candidatesForDates(dates)
            if (candidates.isEmpty()) return@run
            // Candidates first, then the ranking: a brand-new app must be rankable in this same run.
            sourcePriorityStore?.appendNewOrigins(
                HealthDataType.SLEEP,
                candidates.map { it.originPackage }.distinct(),
            )
            val priority = SourcePriority(sourcePriorityDao.ordered(HealthDataType.SLEEP.name))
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
            candidates
                .map { it.hcId }
                .chunked(com.ruizurraca.healthmanager.core.domain.DomainConstants.IN_CLAUSE_CHUNK)
                .forEach { sleepDao.clearDuplicates(it) }
            flags.forEach { (id, winner) -> sleepDao.markDuplicate(id, winner) }
        }
    }

    private fun daysBetween(
        from: LocalDate,
        to: LocalDate,
    ): List<LocalDate> = generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.toList()

    private companion object {
        const val MAX_DAYS = 30
    }
}
