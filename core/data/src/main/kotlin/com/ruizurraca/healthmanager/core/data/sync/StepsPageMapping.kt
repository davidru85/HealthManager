package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.data.sync.TokenExpiredException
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
        recordClasses: Set<String> = setOf("STEPS"),
        reconciliationWindow: com.ruizurraca.healthmanager.core.database.model.EpochWindow? = null,
        seenIds: Set<String> = emptySet(),
    ): StepsChangePage {
        require(type == HealthDataType.STEPS) { "steps mapping received $type" }
        val upserts = page.records.filterIsInstance<HcStepsRecord>().map { it.toEntity(zone) }
        // A record page never carries deletions: an unexpected class is a defect, not a delete.
        require(page.records.all { it is HcStepsRecord }) { "a steps record page contained another class" }
        val deletions = emptyList<String>()
        return StepsChangePage(
            upserts = upserts,
            deletedIds = deletions,
            nextToken = nextToken,
            tokenObtainedAtEpochMs = now.toEpochMilli(),
            // The token is only usable if its record-class signature is stored with it; the applier
            // rejects a token that does not say which classes it covers.
            tokenRecordClasses = recordClasses,
            reconciliationWindow = reconciliationWindow,
            seenIds = seenIds,
        )
    }

    /**
     * Changes pages carry both upserts and deletions, and an expired token is not a page: it means
     * the caller must resync from scratch, so it fails loudly instead of applying a partial list.
     */
    fun changesToPage(
        page: com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage,
        type: HealthDataType,
        now: Instant,
        zone: ZoneId,
        recordClasses: Set<String> = setOf("STEPS"),
    ): StepsChangePage {
        require(type == HealthDataType.STEPS) { "steps mapping received $type" }
        if (page.tokenExpired) throw TokenExpiredException("$type changes token expired")
        return StepsChangePage(
            upserts = page.upserts.filterIsInstance<HcStepsRecord>().map { it.toEntity(zone) },
            deletedIds = page.deletedIds,
            nextToken = page.nextToken,
            tokenObtainedAtEpochMs = now.toEpochMilli(),
            tokenRecordClasses = recordClasses,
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
