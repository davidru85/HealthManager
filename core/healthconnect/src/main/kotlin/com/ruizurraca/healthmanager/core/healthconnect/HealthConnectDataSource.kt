package com.ruizurraca.healthmanager.core.healthconnect

import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/** The only SDK entry point of the app; no SDK type crosses this boundary. */
interface HealthConnectDataSource {
    suspend fun availability(): HcAvailability

    suspend fun grantedPermissions(): Set<String>

    suspend fun isBackgroundReadAvailable(): Boolean

    suspend fun isHistoryReadAvailable(): Boolean

    suspend fun changesToken(
        type: HealthDataType,
        recordClasses: Set<HcRecordClass>,
    ): String

    suspend fun changes(
        type: HealthDataType,
        token: String,
    ): HcChangesPage

    suspend fun read(
        type: HealthDataType,
        window: TimeWindow,
        pageToken: String? = null,
        recordClasses: Set<HcRecordClass>,
    ): HcRecordsPage

    suspend fun aggregateDaily(
        type: HealthDataType,
        days: ClosedRange<LocalDate>,
        recordClasses: Set<HcRecordClass>,
    ): List<HcDailyAggregate>

    /**
     * One aggregate per `bucketStart`, sliced by a fixed [Duration] (never a `Period`) on a
     * [LocalDateTime] range. Callers pass whole local days; a bucket that lacks the type's metric is
     * absent, so a day with no data returns no bucket at all.
     */
    suspend fun aggregateHourly(
        type: HealthDataType,
        start: LocalDateTime,
        endExclusive: LocalDateTime,
        recordClasses: Set<HcRecordClass>,
    ): List<HcDurationAggregate>

    suspend fun revokeAllPermissions()
}

class HealthConnectUnavailableException : IllegalStateException("Health Connect is unavailable")
