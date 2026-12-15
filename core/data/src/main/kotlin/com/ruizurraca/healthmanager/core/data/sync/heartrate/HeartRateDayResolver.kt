package com.ruizurraca.healthmanager.core.data.sync.heartrate

import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.dao.HeartRateDao
import com.ruizurraca.healthmanager.core.database.dao.SourcePriorityDao
import com.ruizurraca.healthmanager.core.database.entity.DailyHeartRateEntity
import com.ruizurraca.healthmanager.core.domain.HeartRateMinuteDeduplicator
import com.ruizurraca.healthmanager.core.domain.HrSample
import com.ruizurraca.healthmanager.core.domain.SourcePriority
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/**
 * Resolves one run of dirty days: per-UTC-minute dedup on the current priority, then the summary
 * from the surviving samples only. A day whose samples are all duplicates has no summary, not zero.
 */
class HeartRateDayResolver(
    private val heartRateDao: HeartRateDao,
    private val sourcePriorityDao: SourcePriorityDao,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
) {
    suspend fun resolve(days: Set<LocalDate>) {
        if (days.isEmpty()) return
        val priority = SourcePriority(sourcePriorityDao.ordered(HealthDataType.HEART_RATE.name))
        val deduplicator = HeartRateMinuteDeduplicator(priority)
        transactionRunner.run {
            heartRateDao.clearDuplicateFlags(days.toList())
            val samples = heartRateDao.samplesWithOrigin(days.toList())
            val duplicateIds =
                deduplicator.duplicates(
                    samples.map {
                        HrSample(
                            id = "${it.seriesHcId}@${it.timeEpochMs}",
                            origin = it.originPackage,
                            time = Instant.ofEpochMilli(it.timeEpochMs),
                        )
                    },
                )
            // The deduplicator works on ids; the store needs the pair, so map back per sample.
            val duplicatesBySample =
                samples.filter { "${it.seriesHcId}@${it.timeEpochMs}" in duplicateIds }
            duplicatesBySample.groupBy { it.seriesHcId }.forEach { (seriesId, rows) ->
                heartRateDao.markDuplicateSamples(seriesId, rows.map { it.timeEpochMs })
            }
            // The summary counts survivors only: the duplicates are filtered by id here, before the
            // flags are even read back, so a mark that failed would not silently inflate the mean.
            val survivors = samples.filterNot { "${it.seriesHcId}@${it.timeEpochMs}" in duplicateIds }
            writeSummaries(days, survivors.map { it.localDate to it.bpm })
        }
    }

    private suspend fun writeSummaries(
        days: Set<LocalDate>,
        samples: List<Pair<LocalDate, Int>>,
    ) {
        val byDay = samples.groupBy({ it.first }, { it.second })
        val rows =
            days.mapNotNull { day ->
                HeartRateSummary.of(byDay[day].orEmpty())?.let {
                    DailyHeartRateEntity(
                        localDate = day,
                        minBpm = it.minBpm,
                        avgBpm = it.avgBpm,
                        maxBpm = it.maxBpm,
                        restingBpm = null,
                        samplesCount = it.samplesCount,
                        computedAtEpochMs = clock.millis(),
                    )
                }
            }
        if (rows.isNotEmpty()) heartRateDao.upsertDaily(rows)
        val empty = days - rows.map { it.localDate }.toSet()
        if (empty.isNotEmpty()) heartRateDao.deleteDaily(empty.toList())
    }
}
