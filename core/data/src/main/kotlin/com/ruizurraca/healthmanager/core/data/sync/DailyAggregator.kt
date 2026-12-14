package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.domain.sync.groupContiguousDays
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/**
 * Drains dirty days in contiguous groups of at most 31 days with one aggregate call per group. The
 * read happens before the caller's write transaction; a failing group leaves its days pending.
 */
class DailyAggregator(
    private val dataSource: HealthConnectDataSource,
) {
    suspend fun drain(
        type: HealthDataType,
        pending: List<LocalDate>,
        recordClasses: Set<HcRecordClass>,
        write: suspend (ClosedRange<LocalDate>, List<HcDailyAggregate>) -> Unit,
    ) {
        groupContiguousDays(pending, MAX_RANGE_DAYS).forEach { group ->
            val aggregates = dataSource.aggregateDaily(type, group, recordClasses)
            write(group, aggregates)
        }
    }

    companion object {
        const val MAX_RANGE_DAYS: Int = 31
    }
}
