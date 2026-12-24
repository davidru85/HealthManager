package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate
import java.time.LocalDateTime

/** A source that fails loudly: a test that reaches an unexpected call should not pass by accident. */
open class FailingSource : HealthConnectDataSource {
    override suspend fun availability(): HcAvailability = HcAvailability.AVAILABLE

    override suspend fun grantedPermissions(): Set<String> = emptySet()

    override suspend fun isBackgroundReadAvailable(): Boolean = false

    override suspend fun isHistoryReadAvailable(): Boolean = false

    override suspend fun aggregateHourly(
        type: HealthDataType,
        start: LocalDateTime,
        endExclusive: LocalDateTime,
        recordClasses: Set<HcRecordClass>,
    ): List<HcDurationAggregate> = error("unexpected")

    override suspend fun revokeAllPermissions() = Unit

    override suspend fun changesToken(
        type: HealthDataType,
        recordClasses: Set<HcRecordClass>,
    ): String = error("unexpected")

    override suspend fun changes(
        type: HealthDataType,
        token: String,
    ): HcChangesPage = error("unexpected")

    override suspend fun read(
        type: HealthDataType,
        window: TimeWindow,
        pageToken: String?,
        recordClasses: Set<HcRecordClass>,
    ): HcRecordsPage = error("unexpected")

    override suspend fun aggregateDaily(
        type: HealthDataType,
        days: ClosedRange<LocalDate>,
        recordClasses: Set<HcRecordClass>,
    ): List<HcDailyAggregate> = error("unexpected")
}
