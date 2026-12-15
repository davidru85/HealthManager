package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcMetric
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

/** The drain is the only path that turns a dirty day into a daily total; it must call the aggregate. */
class StepsDrainTest {
    private class Source(
        val rows: List<LocalDate>,
    ) : HealthConnectDataSource by FailingSource() {
        var aggregateCalls = 0
        var lastClasses: Set<HcRecordClass> = emptySet()

        override suspend fun aggregateDaily(
            type: HealthDataType,
            days: ClosedRange<LocalDate>,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDailyAggregate> {
            aggregateCalls += 1
            lastClasses = recordClasses
            return rows.filter { it in days }.map {
                HcDailyAggregate(it, mapOf(HcMetric.STEPS_COUNT to 1200.0))
            }
        }
    }

    @Test
    fun `given two dirty days when draining then one aggregate call covers both`() =
        runTest {
            val source = Source(listOf(LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 14)))
            val written = mutableListOf<Pair<ClosedRange<LocalDate>, List<HcDailyAggregate>>>()
            val days = listOf(LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 14))

            DailyAggregator(source).drain(
                HealthDataType.STEPS,
                days,
                setOf(HcRecordClass.STEPS),
                write = { range, rows -> written += range to rows },
                clear = { },
            )

            assertThat(source.aggregateCalls).isEqualTo(1)
            assertThat(source.lastClasses).isEqualTo(setOf(HcRecordClass.STEPS))
            assertThat(written.size).isEqualTo(1)
            val (range, rows) = written.single()
            assertThat(range.start).isEqualTo(days.first())
            assertThat(rows.map { it.date }).isEqualTo(days)
        }

    @Test
    fun `given a day with no data then the stored total for it is cleared`() =
        runTest {
            val source = Source(emptyList())
            val cleared = mutableListOf<ClosedRange<LocalDate>>()
            var written = 0

            DailyAggregator(source).drain(
                HealthDataType.STEPS,
                listOf(LocalDate.of(2026, 12, 14)),
                setOf(HcRecordClass.STEPS),
                write = { _, rows -> written += rows.size },
                clear = { group -> cleared += group },
            )

            // A day whose records were deleted must lose its total: keeping the old row would show
            // steps that no longer exist, which is worse than showing no data.
            assertThat(written).isEqualTo(0)
            assertThat(cleared.size).isEqualTo(1)
            assertThat(cleared.single().start).isEqualTo(LocalDate.of(2026, 12, 14))
        }

    @Test
    fun `given history is granted then the import window is the configured range`() {
        assertThat(StepsSyncer.effectiveWindow(java.time.Duration.ofDays(365), historyGranted = true))
            .isEqualTo(java.time.Duration.ofDays(365))
    }

    @Test
    fun `given history is denied then the import window is capped at thirty days`() {
        assertThat(StepsSyncer.effectiveWindow(java.time.Duration.ofDays(365), historyGranted = false))
            .isEqualTo(java.time.Duration.ofDays(30))
        assertThat(StepsSyncer.effectiveWindow(java.time.Duration.ofDays(7), historyGranted = false))
            .isEqualTo(java.time.Duration.ofDays(7))
    }
}
