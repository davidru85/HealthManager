package com.ruizurraca.healthmanager.core.data.sync.heartrate

import androidx.room3.withWriteTransaction
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSampleEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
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

                // Deletions first: their old days must be recomputed, and the ids can be many.
                val deletedDays =
                    deletedIds.chunked(DomainConstants.IN_CLAUSE_CHUNK).flatMap { chunk ->
                        chunk.flatMap { id -> dao.seriesDates(id) }
                    }
                deletedIds.chunked(DomainConstants.IN_CLAUSE_CHUNK).forEach { dao.deleteSeries(it) }
                dirty += deletedDays

                val incoming = records.filterIsInstance<HcHeartRateRecord>()
                // One version query per chunk, not per series: a page is up to 1000 records.
                val stored =
                    incoming
                        .map { it.id }
                        .chunked(DomainConstants.IN_CLAUSE_CHUNK)
                        .flatMap { dao.findSeriesVersions(it) }
                        .associateBy { it.hcId }
                val fresh = incoming.filterNot { record -> isStale(record, stored[record.id]) }
                val skipped = incoming.size - fresh.size

                // A replaced series may have occupied other days; those are dirty as well.
                fresh.forEach { record ->
                    stored[record.id]?.let { previous ->
                        dirty += previous.localDateStart
                        dirty += previous.localDateEnd
                    }
                }

                val cutoff = retentionCutoffEpochMs()
                val rows = fresh.map { record -> record.toSeries(deviceZone) }
                val samples =
                    fresh.flatMap { record ->
                        val alreadyCondensed =
                            cutoff != null &&
                                db.heartRateRetentionDao().countBucketsOn(record.startLocalDate(deviceZone)) > 0
                        record.samples
                            .filterNot { sample ->
                                // Already condensed into buckets: merging it again would double count.
                                alreadyCondensed && sample.time.toEpochMilli() < cutoff
                            }.map { sample ->
                                HeartRateSampleEntity(
                                    seriesHcId = record.id,
                                    timeEpochMs = sample.time.toEpochMilli(),
                                    localDate = localDateOf(sample.time, record.startOffsetSeconds, deviceZone),
                                    bpm = sample.bpm,
                                )
                            }
                    }
                dao.upsertSeries(rows)
                // Replaced as a block: the series is the parent, so its samples are whatever the
                // incoming record says, never a merge with what was there before.
                fresh.forEach { dao.deleteSamples(it.id) }
                dao.upsertSamples(samples)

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

    /** An incoming series older than the stored one is a late page, not a correction. */
    private fun isStale(
        record: HcHeartRateRecord,
        stored: RecordVersion?,
    ): Boolean = stored != null && record.lastModified.toEpochMilli() < stored.lastModifiedEpochMs

    private fun HcHeartRateRecord.startLocalDate(deviceZone: ZoneId): LocalDate =
        localDateOf(start, startOffsetSeconds, deviceZone)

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
