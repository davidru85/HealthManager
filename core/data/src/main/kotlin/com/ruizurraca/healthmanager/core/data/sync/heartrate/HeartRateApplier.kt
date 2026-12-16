package com.ruizurraca.healthmanager.core.data.sync.heartrate

import androidx.room3.withWriteTransaction
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSampleEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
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
 * The day set returned is what the summary pass must recompute: the days the upserts touch and the
 * days the deletions used to occupy, so a deleted sample does not leave a stale daily row behind.
 */
class HeartRateApplier(
    private val databaseAccess: DatabaseAccess,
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
    ): ApplyResult {
        val series = records.filterIsInstance<HcHeartRateRecord>()
        if (series.isEmpty() && deletedIds.isEmpty()) {
            return ApplyResult(written = 0, skippedStale = 0, deleted = 0, dirtyDays = emptySet())
        }
        return databaseAccess.write { db ->
            db.withWriteTransaction {
                val deviceZone = zone()
                val deletedDays = deletedIds.flatMap { id -> db.heartRateDao().seriesDates(id) }
                if (deletedIds.isNotEmpty()) db.heartRateDao().deleteSeries(deletedIds)

                val rows = series.map { record -> record.toSeries(deviceZone) }
                val samples =
                    series.flatMap { record ->
                        record.samples.map { sample ->
                            HeartRateSampleEntity(
                                seriesHcId = record.id,
                                timeEpochMs = sample.time.toEpochMilli(),
                                localDate =
                                    localDateOf(sample.time, record.startOffsetSeconds, deviceZone),
                                bpm = sample.bpm,
                            )
                        }
                    }
                db.heartRateDao().upsertSeries(rows)
                // Replaced as a block: the series is the parent, so its samples are whatever the
                // incoming record says, never a merge with what was there before.
                series.forEach { db.heartRateDao().deleteSamples(it.id) }
                db.heartRateDao().upsertSamples(samples)

                val writtenDays =
                    (rows.flatMap { listOf(it.localDateStart, it.localDateEnd) } + samples.map { it.localDate }).toSet()
                ApplyResult(
                    written = series.size,
                    skippedStale = 0,
                    deleted = deletedIds.size,
                    dirtyDays = writtenDays + deletedDays,
                )
            }
        }
    }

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
