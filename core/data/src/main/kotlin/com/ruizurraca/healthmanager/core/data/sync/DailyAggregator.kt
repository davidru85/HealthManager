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
        clear: suspend (ClosedRange<LocalDate>) -> Unit = {},
        write: suspend (ClosedRange<LocalDate>, List<HcDailyAggregate>) -> Unit,
    ) {
        groupContiguousDays(pending, MAX_RANGE_DAYS).forEach { group ->
            val aggregates = dataSource.aggregateDaily(type, group, recordClasses)
            // Days in the group that no longer have data must lose their stored total: otherwise a
            // deleted record leaves its day behind showing steps that no longer exist.
            val present = aggregates.map { it.date }.toSet()
            val empty =
                generateSequence(group.start) { it.plusDays(1) }
                    .takeWhile { it <= group.endInclusive }
                    .filterNot { it in present }
                    .toList()
            // Only the days that actually lost their data: clearing the span from the first to the
            // last empty day also deleted the non-empty days in between. For calories that removed
            // the previous row before `writeRows` read it, losing the stored active value.
            groupContiguousDays(empty, MAX_RANGE_DAYS).forEach { clear(it) }
            write(group, aggregates)
        }
    }

    companion object {
        const val MAX_RANGE_DAYS: Int = 31
    }
}
