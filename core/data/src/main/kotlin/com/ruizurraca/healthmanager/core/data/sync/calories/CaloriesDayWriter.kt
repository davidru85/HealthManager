package com.ruizurraca.healthmanager.core.data.sync.calories

import com.ruizurraca.healthmanager.core.data.sync.DailyAggregator
import com.ruizurraca.healthmanager.core.data.sync.HourlyDayWriter
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.DailyCaloriesEntity
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcMetric
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Clock
import java.time.LocalDate

/**
 * Writes one `daily_calories` row per dirty day. Total is required; active is optional and its
 * absence must not turn into a zero. A day with neither value is deleted, not stored as 0 kcal.
 */
class CaloriesDayWriter(
    private val aggregator: DailyAggregator,
    private val transactionRunner: TransactionRunner,
    private val database: HealthDatabase,
    private val clock: Clock,
    private val grantedPermissions: suspend () -> Set<String>,
    private val hourlyWriter: HourlyDayWriter,
) {
    suspend fun drain(pending: List<LocalDate>) {
        val granted = grantedPermissions()
        val activeGranted = CaloriesSyncer.PERMISSION_READ_ACTIVE in granted
        val classes =
            buildSet {
                add(HcRecordClass.CALORIES_TOTAL)
                if (activeGranted) add(HcRecordClass.CALORIES_ACTIVE)
            }
        aggregator.drain(
            type = HealthDataType.CALORIES,
            pending = pending,
            recordClasses = classes,
            clear = { range -> transactionRunner.run { database.caloriesDao().deleteDaily(daysOf(range)) } },
            write = { _, rows ->
                // Days inside the group that produced no aggregate are days without data; they are
                // cleared by `clear`, so only the rows that came back are written here.
                transactionRunner.run { writeRows(rows, activeGranted) }
            },
        )
        // Same rule as steps: the group's hours follow its daily rows, and a failure here leaves the
        // days queued so nothing is stored as half-recomputed.
        hourlyWriter.drainCalories(pending, classes)
    }

    private suspend fun writeRows(
        rows: List<com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate>,
        activeGranted: Boolean,
    ) {
        val dao = database.caloriesDao()
        val dates = rows.map { it.date }
        val previous = dao.observeDailySnapshot(dates).associateBy { it.localDate }
        val merged =
            rows.mapNotNull { row ->
                val stored = previous[row.date]
                val next =
                    CaloriesDayValues.combine(
                        previous = stored?.let { CaloriesDayValues(it.totalKcal, it.activeKcal) },
                        total = row.values[HcMetric.ENERGY_TOTAL_KCAL],
                        active = row.values[HcMetric.ENERGY_ACTIVE_KCAL],
                        activeGranted = activeGranted,
                    )
                next?.let {
                    DailyCaloriesEntity(
                        localDate = row.date,
                        totalKcal = it.totalKcal,
                        activeKcal = it.activeKcal,
                        computedAtEpochMs = clock.millis(),
                    )
                }
            }
        if (merged.isNotEmpty()) dao.upsertDaily(merged)
        // A row whose values both ended up null is a day that lost its data: drop the stored row.
        val dropped = dates - merged.map { it.localDate }.toSet()
        if (dropped.isNotEmpty()) dao.deleteDaily(dropped)
    }

    private fun daysOf(range: ClosedRange<LocalDate>): List<LocalDate> =
        generateSequence(range.start) { it.plusDays(1) }
            .takeWhile { it <= range.endInclusive }
            .toList()
}
