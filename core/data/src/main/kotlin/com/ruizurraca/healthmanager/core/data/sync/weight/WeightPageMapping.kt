package com.ruizurraca.healthmanager.core.data.sync.weight

import com.ruizurraca.healthmanager.core.data.sync.TokenExpiredException
import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity
import com.ruizurraca.healthmanager.core.database.model.WeightChangePage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcWeightRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Turns one SDK page into the page the weight applier expects; one local date per sample. */
object WeightPageMapping {
    fun toChangePage(
        page: HcRecordsPage,
        type: HealthDataType,
        nextToken: String?,
        now: Instant,
        zone: ZoneId,
        recordClasses: Set<String> = setOf("WEIGHT"),
    ): WeightChangePage {
        require(type == HealthDataType.WEIGHT) { "weight mapping received $type" }
        require(page.records.all { it is HcWeightRecord }) { "a weight record page contained another class" }
        return WeightChangePage(
            upserts = page.records.filterIsInstance<HcWeightRecord>().map { it.toEntity(zone) },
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
        recordClasses: Set<String> = setOf("WEIGHT"),
    ): WeightChangePage {
        require(type == HealthDataType.WEIGHT) { "weight mapping received $type" }
        if (page.tokenExpired) throw TokenExpiredException("$type changes token expired")
        return WeightChangePage(
            upserts = page.upserts.filterIsInstance<HcWeightRecord>().map { it.toEntity(zone) },
            deletedIds = page.deletedIds,
            nextToken = page.nextToken,
            tokenObtainedAtEpochMs = now.toEpochMilli(),
            tokenRecordClasses = recordClasses,
        )
    }

    private fun HcWeightRecord.toEntity(zone: ZoneId): WeightRecordEntity =
        WeightRecordEntity(
            hcId = id,
            timeEpochMs = time.toEpochMilli(),
            zoneOffsetSeconds = offsetSeconds,
            weightKg = kg,
            originPackage = originPackage,
            lastModifiedEpochMs = lastModified.toEpochMilli(),
            localDate = localDate(time, offsetSeconds, zone),
            duplicateOf = null,
        )

    private fun localDate(
        instant: Instant,
        offsetSeconds: Int?,
        zone: ZoneId,
    ): LocalDate =
        when (offsetSeconds) {
            null -> instant.atZone(zone).toLocalDate()
            else -> instant.atOffset(ZoneOffset.ofTotalSeconds(offsetSeconds)).toLocalDate()
        }
}
