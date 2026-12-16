package com.ruizurraca.healthmanager.core.data.sync.calories

import com.ruizurraca.healthmanager.core.data.sync.TokenExpiredException
import com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity
import com.ruizurraca.healthmanager.core.database.model.CaloriesChangePage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcCaloriesRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** Turns one SDK page into the page the calories applier expects, both local dates included. */
object CaloriesPageMapping {
    fun toChangePage(
        page: HcRecordsPage,
        type: HealthDataType,
        nextToken: String?,
        now: Instant,
        zone: ZoneId,
        recordClasses: Set<String> = setOf("CALORIES_TOTAL"),
    ): CaloriesChangePage {
        require(type == HealthDataType.CALORIES) { "calories mapping received $type" }
        require(page.records.all { it is HcCaloriesRecord }) { "a calories record page contained another class" }
        return CaloriesChangePage(
            upserts = page.records.filterIsInstance<HcCaloriesRecord>().map { it.toEntity(zone) },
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
        zone: ZoneId,
        recordClasses: Set<String> = setOf("CALORIES_TOTAL"),
    ): CaloriesChangePage {
        require(type == HealthDataType.CALORIES) { "calories mapping received $type" }
        if (page.tokenExpired) throw TokenExpiredException("$type changes token expired")
        return CaloriesChangePage(
            upserts = page.upserts.filterIsInstance<HcCaloriesRecord>().map { it.toEntity(zone) },
            deletedIds = page.deletedIds,
            nextToken = page.nextToken,
            tokenObtainedAtEpochMs = now.toEpochMilli(),
            tokenRecordClasses = recordClasses,
        )
    }

    private fun HcCaloriesRecord.toEntity(zone: ZoneId): CaloriesRecordEntity =
        CaloriesRecordEntity(
            hcId = id,
            startEpochMs = start.toEpochMilli(),
            startOffsetSeconds = startOffsetSeconds,
            endEpochMs = end.toEpochMilli(),
            endOffsetSeconds = endOffsetSeconds,
            kcal = kcal,
            kind = kind.name,
            originPackage = originPackage,
            lastModifiedEpochMs = lastModified.toEpochMilli(),
            localDateStart = localDate(start, startOffsetSeconds, zone),
            localDateEnd = localDate(end, endOffsetSeconds, zone),
        )

    private fun localDate(
        instant: Instant,
        offsetSeconds: Int?,
        zone: ZoneId,
    ): java.time.LocalDate =
        when (offsetSeconds) {
            null -> instant.atZone(zone).toLocalDate()
            else -> instant.atOffset(ZoneOffset.ofTotalSeconds(offsetSeconds)).toLocalDate()
        }
}
