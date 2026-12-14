package com.ruizurraca.healthmanager.core.healthconnect

import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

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

    suspend fun revokeAllPermissions()
}

class HealthConnectUnavailableException : IllegalStateException("Health Connect is unavailable")
