package com.ruizurraca.healthmanager.core.data.sync.heartrate

import androidx.room3.withWriteTransaction
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.dao.HeartRateDao
import com.ruizurraca.healthmanager.core.database.dao.HeartRateRetentionDao
import com.ruizurraca.healthmanager.core.database.dao.RestingHeartRateDao
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSampleEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity
import com.ruizurraca.healthmanager.core.database.entity.RestingHeartRateEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRestingHeartRateRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Stores a heart-rate page: each series header and its samples as one block, in one transaction.
 *
 * Every sample carries its own local date, computed from the sample time and the **series'** start
 * offset, falling back to the device zone only when that offset is null. A sample near midnight can
 * therefore belong to a different day than its series, and the summary has to follow the sample.
 *
 * Two rules the old version got wrong: an incoming series **older** than the stored one is skipped
 * (an out-of-order page must not overwrite newer data), and the replaced series' days are dirty too,
 * so a series that moved days does not leave a stale summary behind. The dirty days are written in
 * the same transaction as the rows, with the injected clock, so a crash cannot separate them.
 */
class HeartRateApplier(
    private val databaseAccess: DatabaseAccess,
    /** Always injected: `Clock` is the only allowed source of "now" (AGENTS.md). */
    private val nowEpochMs: () -> Long,
    /** Samples older than this many days are already condensed into buckets on the days that have them. */
    private val retentionCutoffEpochMs: () -> Long? = { null },
    private val zone: () -> ZoneId,
) {
    suspend fun apply(page: HcRecordsPage): ApplyResult = apply(page.records, emptyList())

    /**
     * The changes form: upserts and ids that no longer exist. A deletion carries nothing else, so
     * its days are read from what was stored before the row goes.
     */
    suspend fun apply(page: com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage): ApplyResult =
        apply(page.upserts, page.deletedIds)

    private suspend fun apply(
        records: List<HcRecord>,
        deletedIds: List<String>,
    ): ApplyResult =
        databaseAccess.write { db ->
            db.withWriteTransaction {
                val deviceZone = zone()
                val dao = db.heartRateDao()
                val dirty = linkedSetOf<LocalDate>()

                // Deletions first: their old days must be recomputed, and the ids can be many. An id
                // carries no class, so both tables are asked: a resting reading's day is as dirty as
                // a series'.
                val restingDao = db.restingHeartRateDao()
                val deletedDays =
                    deletedIds.chunked(DomainConstants.IN_CLAUSE_CHUNK).flatMap { chunk ->
                        chunk.flatMap { id -> dao.seriesDates(id) } + restingDao.dates(chunk)
                    }
                deletedIds.chunked(DomainConstants.IN_CLAUSE_CHUNK).forEach {
                    dao.deleteSeries(it)
                    restingDao.delete(it)
                }
                dirty += deletedDays

                val incoming = records.filterIsInstance<HcHeartRateRecord>()
                val stored = storedVersions(incoming, dao)
                val fresh = incoming.filterNot { record -> isStale(record, stored[record.id]) }
                val skipped = incoming.size - fresh.size
                // A replaced series may have occupied other days; those are dirty as well.
                dirty += storedDays(fresh, stored)

                val rows = fresh.map { record -> record.toSeries(deviceZone) }
                val routed = routeSamples(db.heartRateRetentionDao(), fresh, deviceZone)
                val samples = routed.detail
                dirty += routed.bucketedDays
                dao.upsertSeries(rows)
                // Replaced as a block: the series is the parent, so its samples are whatever the
                // incoming record says, never a merge with what was there before.
                fresh.forEach { dao.deleteSamples(it.id) }
                dao.upsertSamples(samples)

                dirty += applyResting(records, db.restingHeartRateDao(), deviceZone)

                dirty += rows.flatMap { listOf(it.localDateStart, it.localDateEnd) }
                dirty += samples.map { it.localDate }
                db.dirtyDayDao().enqueue(dirty.map { DirtyDayEntity(HealthDataType.HEART_RATE, it, nowEpochMs()) })

                ApplyResult(
                    written = rows.size,
                    skippedStale = skipped,
                    deleted = deletedIds.size,
                    dirtyDays = dirty,
                )
            }
        }

    private class RoutedSamples(
        val detail: List<HeartRateSampleEntity>,
        val bucketedDays: Set<LocalDate>,
    )

    /**
     * Samples are stored as detail, except those older than the retention cutoff on a day that was
     * already condensed: those go straight into buckets.
     */
    private suspend fun routeSamples(
        retention: HeartRateRetentionDao,
        fresh: List<HcHeartRateRecord>,
        deviceZone: ZoneId,
    ): RoutedSamples {
        val cutoff = retentionCutoffEpochMs()
        val condensedDates = mutableMapOf<LocalDate, Boolean>()
        val late = linkedMapOf<Pair<String, Long>, MutableList<Pair<LocalDate, Int>>>()
        val detail =
            fresh.flatMap { record ->
                record.samples.mapNotNull { sample ->
                    val time = sample.time.toEpochMilli()
                    val date = localDateOf(sample.time, record.startOffsetSeconds, deviceZone)
                    val condensed =
                        cutoff != null &&
                            time < cutoff &&
                            condensedDates.getOrPut(date) { retention.countBucketsOn(date) > 0 }
                    if (condensed) {
                        val start = BucketMerge.bucketStartFor(time, DomainConstants.HR_BUCKET.toMillis())
                        late.getOrPut(record.originPackage to start) { mutableListOf() }.add(date to sample.bpm)
                        null
                    } else {
                        HeartRateSampleEntity(
                            seriesHcId = record.id,
                            timeEpochMs = time,
                            localDate = date,
                            bpm = sample.bpm,
                        )
                    }
                }
            }
        return RoutedSamples(detail, bucketLateSamples(retention, late))
    }

    /**
     * Samples that arrive after their day was condensed. A slot that already has a bucket for the
     * origin has counted them (or a re-read is repeating them); any other slot gets its own bucket.
     */
    private suspend fun bucketLateSamples(
        retention: HeartRateRetentionDao,
        late: Map<Pair<String, Long>, List<Pair<LocalDate, Int>>>,
    ): Set<LocalDate> {
        val buckets =
            late.mapNotNull { (key, rows) ->
                val (origin, start) = key
                if (retention.bucket(origin, start) != null) return@mapNotNull null
                val merged = BucketMerge.of(rows.map { it.second }, origin, start)
                HeartRateBucketEntity(
                    originPackage = origin,
                    bucketStartEpochMs = start,
                    localDate = rows.first().first,
                    minBpm = merged.minBpm,
                    bpmSum = merged.bpmSum,
                    avgBpm = merged.avgBpm,
                    maxBpm = merged.maxBpm,
                    samplesCount = merged.samplesCount,
                )
            }
        if (buckets.isNotEmpty()) retention.insertBuckets(buckets)
        return buckets.mapTo(linkedSetOf()) { it.localDate }
    }

    /** One version query per chunk, not per series: a page is up to 1000 records. */
    private suspend fun storedVersions(
        incoming: List<HcHeartRateRecord>,
        dao: HeartRateDao,
    ): Map<String, RecordVersion> =
        incoming
            .map { it.id }
            .chunked(DomainConstants.IN_CLAUSE_CHUNK)
            .flatMap { dao.findSeriesVersions(it) }
            .associateBy { it.hcId }

    private fun storedDays(
        fresh: List<HcHeartRateRecord>,
        stored: Map<String, RecordVersion>,
    ): Set<LocalDate> =
        fresh.flatMapTo(linkedSetOf()) { record ->
            stored[record.id]?.let { listOf(it.localDateStart, it.localDateEnd) } ?: emptyList()
        }

    /**
     * Stores the page's resting readings and answers the days they touch.
     *
     * One row per reading, keyed by its own id: there is no block to replace, and a reading older than
     * the stored one is a late page like a series, so it is skipped rather than merged.
     */
    private suspend fun applyResting(
        records: List<HcRecord>,
        dao: RestingHeartRateDao,
        deviceZone: ZoneId,
    ): Set<LocalDate> {
        val rows =
            records.filterIsInstance<HcRestingHeartRateRecord>().map { record ->
                RestingHeartRateEntity(
                    hcId = record.id,
                    timeEpochMs = record.time.toEpochMilli(),
                    zoneOffsetSeconds = record.offsetSeconds,
                    bpm = record.bpm,
                    originPackage = record.originPackage,
                    lastModifiedEpochMs = record.lastModified.toEpochMilli(),
                    localDate = localDateOf(record.time, record.offsetSeconds, deviceZone),
                )
            }
        if (rows.isEmpty()) return emptySet()
        val stored = dao.versions(rows.map { it.hcId }).associateBy { it.hcId }
        val fresh =
            rows.filter { row ->
                stored[row.hcId]?.let { row.lastModifiedEpochMs >= it.lastModifiedEpochMs }
                    ?: true
            }
        dao.upsert(fresh)
        return fresh.map { it.localDate }.toSet()
    }

    /** An incoming series older than the stored one is a late page, not a correction. */
    private fun isStale(
        record: HcHeartRateRecord,
        stored: RecordVersion?,
    ): Boolean = stored != null && record.lastModified.toEpochMilli() < stored.lastModifiedEpochMs

    private fun HcHeartRateRecord.toSeries(deviceZone: ZoneId) =
        HeartRateSeriesEntity(
            hcId = id,
            startEpochMs = start.toEpochMilli(),
            startOffsetSeconds = startOffsetSeconds,
            endEpochMs = end.toEpochMilli(),
            endOffsetSeconds = endOffsetSeconds,
            originPackage = originPackage,
            lastModifiedEpochMs = lastModified.toEpochMilli(),
            localDateStart = localDateOf(start, startOffsetSeconds, deviceZone),
            localDateEnd = localDateOf(end, endOffsetSeconds, deviceZone),
        )

    private fun localDateOf(
        instant: Instant,
        offsetSeconds: Int?,
        deviceZone: ZoneId,
    ): LocalDate =
        // The record's own offset wins: it is what the writer saw, and it is the only way a
        // travelled sample lands on the day the user experienced.
        (offsetSeconds?.let { ZoneId.ofOffset("UTC", java.time.ZoneOffset.ofTotalSeconds(it)) } ?: deviceZone)
            .let { instant.atZone(it).toLocalDate() }
}
