package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.database.entity.StepsRecordEntity
import com.ruizurraca.healthmanager.core.database.model.StepsChangePage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Turns one SDK page into the page the applier expects: every record becomes an entity with both
 * local dates computed from its own offset, falling back to the device zone when the SDK gave none.
 */
object StepsPageMapping {
    fun toChangePage(
        page: HcRecordsPage,
        type: HealthDataType,
        nextToken: String?,
        now: Instant,
        zone: ZoneId,
    ): StepsChangePage {
        require(type == HealthDataType.STEPS) { "steps mapping received $type" }
        val upserts = page.records.filterIsInstance<HcStepsRecord>().map { it.toEntity(zone) }
        val deletions = page.records.filterNot { it is HcStepsRecord }.map(HcRecord::id)
        return StepsChangePage(
            upserts = upserts,
            deletedIds = deletions,
            nextToken = nextToken,
            tokenObtainedAtEpochMs = now.toEpochMilli(),
        )
    }

    private fun HcStepsRecord.toEntity(zone: ZoneId): StepsRecordEntity =
        StepsRecordEntity(
            hcId = id,
            startEpochMs = start.toEpochMilli(),
            startOffsetSeconds = startOffsetSeconds,
            endEpochMs = end.toEpochMilli(),
            endOffsetSeconds = endOffsetSeconds,
            count = count,
            originPackage = originPackage,
            lastModifiedEpochMs = lastModified.toEpochMilli(),
            localDateStart = localDate(start, startOffsetSeconds, zone),
            localDateEnd = localDate(end, endOffsetSeconds, zone),
        )

    private fun localDate(
        instant: Instant,
        offsetSeconds: Int?,
        zone: ZoneId,
    ) = when (offsetSeconds) {
        null -> instant.atZone(zone).toLocalDate()
        else -> instant.atOffset(ZoneOffset.ofTotalSeconds(offsetSeconds)).toLocalDate()
    }
}
