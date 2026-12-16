package com.ruizurraca.healthmanager.core.data.sync.sleep

import com.ruizurraca.healthmanager.core.data.sync.TokenExpiredException
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SleepStageEntity
import com.ruizurraca.healthmanager.core.database.model.SleepChangePage
import com.ruizurraca.healthmanager.core.domain.DayAssigner
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcSleepRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant

/** Turns one SDK page into the page the sleep applier expects, with the wake date from the end. */
class SleepPageMapping(
    private val dayAssigner: DayAssigner,
) {
    fun toChangePage(
        page: HcRecordsPage,
        type: HealthDataType,
        nextToken: String?,
        now: Instant,
        recordClasses: Set<String> = setOf("SLEEP"),
    ): SleepChangePage {
        require(type == HealthDataType.SLEEP) { "sleep mapping received $type" }
        require(page.records.all { it is HcSleepRecord }) { "a sleep record page contained another class" }
        val sessions = page.records.filterIsInstance<HcSleepRecord>()
        return SleepChangePage(
            upserts = sessions.map { it.toEntity() },
            stages = sessions.associate { it.id to it.toStages() },
            // A record page never carries deletions: an unexpected class is a defect, not a delete.
            deletedIds = emptyList(),
            nextToken = nextToken,
            tokenObtainedAtEpochMs = now.toEpochMilli(),
            tokenRecordClasses = recordClasses,
        )
    }

    fun changesToPage(
        page: HcChangesPage,
        type: HealthDataType,
        now: Instant,
        recordClasses: Set<String> = setOf("SLEEP"),
    ): SleepChangePage {
        require(type == HealthDataType.SLEEP) { "sleep mapping received $type" }
        if (page.tokenExpired) throw TokenExpiredException("$type changes token expired")
        val sessions = page.upserts.filterIsInstance<HcSleepRecord>()
        return SleepChangePage(
            upserts = sessions.map { it.toEntity() },
            stages = sessions.associate { it.id to it.toStages() },
            deletedIds = page.deletedIds,
            nextToken = page.nextToken,
            tokenObtainedAtEpochMs = now.toEpochMilli(),
            tokenRecordClasses = recordClasses,
        )
    }

    private fun HcSleepRecord.toEntity(): SleepSessionEntity =
        SleepSessionEntity(
            hcId = id,
            startEpochMs = start.toEpochMilli(),
            startOffsetSeconds = startOffsetSeconds,
            endEpochMs = end.toEpochMilli(),
            endOffsetSeconds = endOffsetSeconds,
            title = title,
            originPackage = originPackage,
            lastModifiedEpochMs = lastModified.toEpochMilli(),
            wakeDate = dayAssigner.wakeDate(end, endOffsetSeconds),
            duplicateOf = null,
        )

    private fun HcSleepRecord.toStages(): List<SleepStageEntity> =
        stages.map {
            SleepStageEntity(
                sessionHcId = id,
                startEpochMs = it.start.toEpochMilli(),
                endEpochMs = it.end.toEpochMilli(),
                stageType = it.type.name,
            )
        }
}
