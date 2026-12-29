package com.ruizurraca.healthmanager.core.data.sync.heartrate

import androidx.room3.withWriteTransaction
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Rebuilds the buckets of a day that was already condensed, after a deletion or an edit touched it
 * (P16-11, decision D02).
 *
 * It runs **before** the page is applied on purpose: while the page is not applied the deleted series
 * and the old version of an edited one are still stored, so a crash at any point re-derives the same
 * dates on the next run. No pending-work store and no schema change are needed.
 *
 * The re-read is optional. Without the history permission the app cannot read a day older than the
 * window, and the summary stays as it is: a wrong summary is better than a read forbidden by the
 * grant. A read that throws propagates, so the token is not saved and the next run retries.
 */
class CondensedDayRefresher(
    private val dataSource: HealthConnectDataSource,
    private val databaseAccess: DatabaseAccess,
    private val historyGranted: suspend () -> Boolean,
    private val zone: () -> ZoneId,
    private val nowEpochMs: () -> Long,
) {
    suspend fun refresh(
        records: List<HcRecord>,
        deletedIds: List<String>,
    ): Set<LocalDate> {
        if (!historyGranted()) return emptySet()
        val deviceZone = zone()
        val candidates =
            databaseAccess.read { db ->
                val dao = db.heartRateDao()
                val retirement = db.heartRateRetentionDao()
                val days = linkedSetOf<LocalDate>()
                deletedIds.chunked(DomainConstants.IN_CLAUSE_CHUNK).forEach { chunk ->
                    chunk.forEach { id -> days += dao.seriesDates(id) }
                }
                records.filterIsInstance<HcHeartRateRecord>().forEach { record ->
                    // Only an edit replaces the buckets, and only when it is newer than what is
                    // stored; an unchanged record is a repeated page and has nothing to rebuild.
                    val stored = dao.findDates(listOf(record.id)).firstOrNull() ?: return@forEach
                    if (record.lastModified.toEpochMilli() <= storedVersionOf(db, record.id)) return@forEach
                    days += listOf(stored.localDateStart, stored.localDateEnd)
                    record.samples.forEach { sample ->
                        days += localDateOf(sample.time, record.startOffsetSeconds, deviceZone)
                    }
                }
                days.filter { retirement.countBucketsOn(it) > 0 }
            }
        val refreshed = linkedSetOf<LocalDate>()
        candidates.sorted().forEach { date ->
            refreshDay(date, deviceZone)
            refreshed += date
        }
        return refreshed
    }

    private suspend fun storedVersionOf(
        db: HealthDatabase,
        id: String,
    ): Long =
        db
            .heartRateDao()
            .findSeriesVersions(listOf(id))
            .firstOrNull()
            ?.lastModifiedEpochMs ?: Long.MAX_VALUE

    /**
     * Read the whole day again, keep the samples that belong to it, then replace its buckets and
     * samples in one transaction. The samples are replaced too: they are the input the next read
     * would use, and a duplicate flag computed from the old set would be wrong.
     */
    private suspend fun refreshDay(
        date: LocalDate,
        deviceZone: ZoneId,
    ) {
        val start = date.atStartOfDay(deviceZone).toInstant()
        // Two days either side: a record overlapping midnight is returned by a window that starts
        // inside the day, and the samples are filtered back to the date below.
        val window =
            TimeWindow(
                start.minusSeconds(BEFORE_DAYS * SECONDS_PER_DAY),
                start.plusSeconds(AFTER_DAYS * SECONDS_PER_DAY),
            )
        val samples = mutableListOf<Triple<String, Long, Int>>()
        dataSource.readAll(HEART_RATE, window, setOf(HcRecordClass.HEART_RATE)) { page ->
            page.records.filterIsInstance<HcHeartRateRecord>().forEach { record ->
                record.samples.forEach { sample ->
                    if (localDateOf(sample.time, record.startOffsetSeconds, deviceZone) == date) {
                        samples += Triple(record.originPackage, sample.time.toEpochMilli(), sample.bpm)
                    }
                }
            }
        }
        databaseAccess.write { db ->
            db.withWriteTransaction {
                db.heartRateRefreshDao().deleteBucketsOn(date)
                db.heartRateRefreshDao().deleteSamplesOn(date)
                val buckets =
                    samples
                        .groupBy { (origin, time) ->
                            origin to BucketMerge.bucketStartFor(time, DomainConstants.HR_BUCKET.toMillis())
                        }.map { (key, rows) ->
                            val merged = BucketMerge.of(rows.map { it.third }, key.first, key.second)
                            HeartRateBucketEntity(
                                originPackage = merged.origin,
                                bucketStartEpochMs = merged.bucketStartEpochMs,
                                localDate = date,
                                minBpm = merged.minBpm,
                                bpmSum = merged.bpmSum,
                                avgBpm = merged.avgBpm,
                                maxBpm = merged.maxBpm,
                                samplesCount = merged.samplesCount,
                            )
                        }
                db.heartRateRetentionDao().insertBuckets(buckets)
                db.dirtyDayDao().enqueue(listOf(DirtyDayEntity(HealthDataType.HEART_RATE, date, nowEpochMs())))
            }
        }
    }

    private fun localDateOf(
        instant: java.time.Instant,
        offsetSeconds: Int?,
        deviceZone: ZoneId,
    ): LocalDate =
        (offsetSeconds?.let { ZoneId.ofOffset("UTC", ZoneOffset.ofTotalSeconds(it)) } ?: deviceZone)
            .let { instant.atZone(it).toLocalDate() }

    private companion object {
        val HEART_RATE: HealthDataType = HealthDataType.HEART_RATE
        const val BEFORE_DAYS: Long = 2
        const val AFTER_DAYS: Long = 3
        const val SECONDS_PER_DAY: Long = 86_400
    }
}
