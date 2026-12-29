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

    /**
     * One page in several transactions (ADR-033): deletions in chunks, then every record that touches
     * a condensed day in one transaction, then the remaining series in chunks. Each transaction
     * enqueues its own dirty days, so a crash loses at most the chunk in flight, and a repeated page
     * writes the same rows again.
     */
    private suspend fun apply(
        records: List<HcRecord>,
        deletedIds: List<String>,
    ): ApplyResult {
        val dirty = linkedSetOf<LocalDate>()
        var written = 0
        var skipped = 0

        deletedIds.chunked(DomainConstants.HR_APPLY_CHUNK).forEach { chunk ->
            val days = databaseAccess.write { db -> db.withWriteTransaction { applyDeletions(chunk, db) } }
            dirty.addAll(days)
        }

        if (records.isNotEmpty()) {
            val deviceZone = zone()
            val incoming = records.filterIsInstance<HcHeartRateRecord>()
            val split =
                databaseAccess.read { db ->
                    splitForCondensedDays(incoming, deviceZone, db.heartRateDao(), db.heartRateRetentionDao())
                }
            skipped = split.skippedStale
            // Records for an already condensed day share one transaction: two series in the same
            // 5-minute slot must see each other's bucket or the second drops the first.
            if (split.late.isNotEmpty()) {
                val lateResult = writeChunk(split.late)
                dirty += lateResult.dirtyDays
                written += lateResult.written
            }
            split.normal.chunked(DomainConstants.HR_APPLY_CHUNK).forEach { chunk ->
                val result = writeChunk(chunk)
                dirty += result.dirtyDays
                written += result.written
            }
            if (records.any { it is HcRestingHeartRateRecord }) {
                val restingResult = writeResting(records)
                dirty += restingResult.dirtyDays
                written += restingResult.written
            }
        }

        return ApplyResult(
            written = written,
            skippedStale = skipped,
            deleted = deletedIds.size,
            dirtyDays = dirty,
        )
    }

    /** Ids carry no class, so both tables are asked; the days are read before the rows go. */
    private suspend fun applyDeletions(
        ids: List<String>,
        db: com.ruizurraca.healthmanager.core.database.HealthDatabase,
    ): Set<LocalDate> {
        val dao = db.heartRateDao()
        val restingDao = db.restingHeartRateDao()
        val days =
            ids.chunked(DomainConstants.IN_CLAUSE_CHUNK).flatMap { chunk ->
                chunk.flatMap { id -> dao.seriesDates(id) } + restingDao.dates(chunk)
            }
        ids.chunked(DomainConstants.IN_CLAUSE_CHUNK).forEach {
            dao.deleteSeries(it)
            restingDao.delete(it)
        }
        if (days.isNotEmpty()) {
            db.dirtyDayDao().enqueue(days.map { DirtyDayEntity(HealthDataType.HEART_RATE, it, nowEpochMs()) })
        }
        return days.toSet()
    }

    /** The read half of a page: which series are stale, and which touch a condensed day. */
    private class Split(
        val normal: List<HcHeartRateRecord>,
        val late: List<HcHeartRateRecord>,
        val skippedStale: Int,
    )

    private suspend fun splitForCondensedDays(
        incoming: List<HcHeartRateRecord>,
        deviceZone: ZoneId,
        dao: HeartRateDao,
        retention: HeartRateRetentionDao,
    ): Split {
        val stored = storedVersions(incoming, dao)
        val fresh = incoming.filterNot { record -> isStale(record, stored[record.id]) }
        val cutoff = retentionCutoffEpochMs()
        // One query per candidate date, and only for samples old enough to be bucketed.
        val candidates =
            buildSet {
                if (cutoff == null) return@buildSet
                fresh.forEach { record ->
                    record.samples.forEach { sample ->
                        if (sample.time.toEpochMilli() < cutoff) {
                            add(localDateOf(sample.time, record.startOffsetSeconds, deviceZone))
                        }
                    }
                }
            }
        val condensed = candidates.associateWith { retention.countBucketsOn(it) > 0 }
        val late = mutableListOf<HcHeartRateRecord>()
        val normal = mutableListOf<HcHeartRateRecord>()
        fresh.forEach { record ->
            val touchesCondensed =
                cutoff != null &&
                    record.samples.any { sample ->
                        sample.time.toEpochMilli() < cutoff &&
                            condensed[
                                localDateOf(sample.time, record.startOffsetSeconds, deviceZone),
                            ] == true
                    }
            if (touchesCondensed) late += record else normal += record
        }
        return Split(normal = normal, late = late, skippedStale = incoming.size - fresh.size)
    }

    /** One transaction for a set of series; its dirty days commit with it. */
    private suspend fun writeChunk(chunk: List<HcHeartRateRecord>): ApplyResult =
        databaseAccess.write { db ->
            db.withWriteTransaction {
                // The device zone is read per transaction: a page can straddle a zone change, and a
                // chunk committed with the previous zone must not be re-derived with the new one.
                val deviceZone = zone()
                val dao = db.heartRateDao()
                val dirty = linkedSetOf<LocalDate>()

                val stored = storedVersions(chunk, dao)
                dirty += storedDays(chunk, stored)

                val rows = chunk.map { record -> record.toSeries(deviceZone) }
                val routed = routeSamples(db.heartRateRetentionDao(), chunk, deviceZone)
                val samples = routed.detail
                dirty += routed.bucketedDays
                dao.upsertSeries(rows)
                // Replaced as a block: the series is the parent, so its samples are whatever the
                // incoming record says, never a merge with what was there before.
                chunk.forEach { dao.deleteSamples(it.id) }
                dao.upsertSamples(samples)

                dirty += rows.flatMap { listOf(it.localDateStart, it.localDateEnd) }
                dirty += samples.map { it.localDate }
                db.dirtyDayDao().enqueue(dirty.map { DirtyDayEntity(HealthDataType.HEART_RATE, it, nowEpochMs()) })

                ApplyResult(
                    written = rows.size,
                    skippedStale = 0,
                    deleted = 0,
                    dirtyDays = dirty,
                )
            }
        }

    /** Resting readings in their own transaction: they have no samples and no block to replace. */
    private suspend fun writeResting(records: List<HcRecord>): ApplyResult =
        databaseAccess.write { db ->
            db.withWriteTransaction {
                val days = applyResting(records, db.restingHeartRateDao(), zone())
                if (days.isNotEmpty()) {
                    db.dirtyDayDao().enqueue(days.map { DirtyDayEntity(HealthDataType.HEART_RATE, it, nowEpochMs()) })
                }
                ApplyResult(written = 0, skippedStale = 0, deleted = 0, dirtyDays = days)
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
