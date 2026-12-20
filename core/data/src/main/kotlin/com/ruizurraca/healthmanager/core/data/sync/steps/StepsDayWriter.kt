package com.ruizurraca.healthmanager.core.data.sync.steps

import com.ruizurraca.healthmanager.core.data.sync.DailyAggregator
import com.ruizurraca.healthmanager.core.data.sync.HourlyDayWriter
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcMetric
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Clock
import java.time.LocalDate

/**
 * Turns a dirty day into a stored total. One aggregate call per contiguous group; a day whose
 * records are gone loses its row, so the screen never shows steps that no longer exist.
 */
class StepsDayWriter(
    private val aggregator: DailyAggregator,
    private val transactionRunner: TransactionRunner,
    private val database: HealthDatabase,
    private val clock: Clock,
    private val hourlyWriter: HourlyDayWriter,
) {
    suspend fun drain(pending: List<LocalDate>) {
        aggregator.drain(
            type = HealthDataType.STEPS,
            pending = pending,
            recordClasses = setOf(HcRecordClass.STEPS),
            clear = { range -> transactionRunner.run { database.stepsDao().deleteDaily(daysOf(range)) } },
            write = { _, rows ->
                transactionRunner.run {
                    // "No data" is not zero: a day whose aggregate has no step metric must have no
                    // row at all, or the card shows 0 steps for a day the user never walked.
                    database.stepsDao().upsertDaily(
                        rows.mapNotNull { row ->
                            row.values[HcMetric.STEPS_COUNT]?.let {
                                DailyStepsEntity(
                                    localDate = row.date,
                                    total = it.toLong(),
                                    computedAtEpochMs = clock.millis(),
                                )
                            }
                        },
                    )
                    val withoutCount = rows.filterNot { HcMetric.STEPS_COUNT in it.values }.map { it.date }
                    if (withoutCount.isNotEmpty()) database.stepsDao().deleteDaily(withoutCount)
                }
            },
        )
        // The hours follow the daily row of the same group: if this call fails, the syncer's drain
        // throws before `clearDirtyDays`, so the day stays queued and both tables recompute again.
        hourlyWriter.drainSteps(pending)
    }

    private fun daysOf(range: ClosedRange<LocalDate>): List<LocalDate> =
        generateSequence(range.start) { it.plusDays(1) }
            .takeWhile { it <= range.endInclusive }
            .toList()
}
