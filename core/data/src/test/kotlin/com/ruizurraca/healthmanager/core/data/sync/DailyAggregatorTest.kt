package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcMetric
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.testing.TestDates
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DailyAggregatorTest {
    private companion object {
        val CLASSES = setOf(HcRecordClass.STEPS)
    }

    private class RecordingDataSource : HealthConnectDataSource {
        val calls = mutableListOf<ClosedRange<LocalDate>>()
        var failOnSecond = false

        override suspend fun availability() = HcAvailability.AVAILABLE

        override suspend fun grantedPermissions() = emptySet<String>()

        override suspend fun isBackgroundReadAvailable() = false

        override suspend fun isHistoryReadAvailable() = false

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ) = "t"

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ) = HcChangesPage(emptyList(), emptyList(), token, hasMore = false, tokenExpired = false)

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ) = HcRecordsPage(emptyList(), null)

        /** Only these days come back from the aggregate call; the rest are days without data. */
        var presentDays: Set<LocalDate>? = null

        override suspend fun aggregateDaily(
            type: HealthDataType,
            days: ClosedRange<LocalDate>,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDailyAggregate> {
            calls += days
            if (failOnSecond && calls.size == 2) error("aggregate failed")
            val present =
                presentDays ?: return listOf(HcDailyAggregate(days.start, mapOf(HcMetric.STEPS_COUNT to 10.0)))
            return present
                .filter { it in days }
                .map { HcDailyAggregate(it, mapOf(HcMetric.STEPS_COUNT to 10.0)) }
        }

        override suspend fun aggregateHourly(
            type: HealthDataType,
            start: LocalDateTime,
            endExclusive: LocalDateTime,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDurationAggregate> = emptyList()

        override suspend fun revokeAllPermissions() = Unit
    }

    @Test
    fun `given one contiguous group then one aggregate call and one write`() =
        runTest {
            val dataSource = RecordingDataSource()
            val aggregator = DailyAggregator(dataSource)
            val written = mutableListOf<ClosedRange<LocalDate>>()

            aggregator.drain(HealthDataType.STEPS, listOf(TestDates.day(13), TestDates.day(14)), CLASSES) { group, _ ->
                written += group
            }

            assertEquals(1, dataSource.calls.size)
            assertEquals(listOf(TestDates.day(13)..TestDates.day(14)), written)
        }

    @Test
    fun `given forty days then the groups are at most thirty one days`() =
        runTest {
            val dataSource = RecordingDataSource()
            val aggregator = DailyAggregator(dataSource)
            val days = (0 until 40).map { TestDates.day(1).plusDays(it.toLong()) }

            aggregator.drain(HealthDataType.STEPS, days, CLASSES) { _, _ -> }

            assertEquals(2, dataSource.calls.size)
            val firstGroup = dataSource.calls.first()
            assertEquals(31, firstGroup.endInclusive.toEpochDay() - firstGroup.start.toEpochDay() + 1)
        }

    @Test
    fun `given no pending days then no aggregate call`() =
        runTest {
            val dataSource = RecordingDataSource()
            val aggregator = DailyAggregator(dataSource)

            aggregator.drain(HealthDataType.STEPS, emptyList(), CLASSES) { _, _ -> }

            assertTrue(dataSource.calls.isEmpty())
        }

    @Test
    fun `given the second group fails then the first write was already committed`() =
        runTest {
            val dataSource = RecordingDataSource().apply { failOnSecond = true }
            val aggregator = DailyAggregator(dataSource)
            val days = (0 until 40).map { TestDates.day(1).plusDays(it.toLong()) }
            val written = mutableListOf<ClosedRange<LocalDate>>()

            val failure =
                runCatching {
                    aggregator.drain(HealthDataType.STEPS, days, CLASSES) { group, _ -> written += group }
                }

            assertTrue(failure.isFailure)
            assertEquals(1, written.size)
        }

    @Test
    fun `given days 1 and 3 empty and day 2 with data then clear receives only 1 and 3`() =
        runTest {
            val dataSource = RecordingDataSource().apply { presentDays = setOf(TestDates.day(2)) }
            val aggregator = DailyAggregator(dataSource)
            val cleared = mutableListOf<ClosedRange<LocalDate>>()

            aggregator.drain(
                HealthDataType.STEPS,
                listOf(TestDates.day(1), TestDates.day(2), TestDates.day(3)),
                CLASSES,
                clear = { cleared += it },
            ) { _, _ -> }

            // `clear(first..last)` used to include day 2 and delete the row that still had data.
            assertEquals(listOf(TestDates.day(1)..TestDates.day(1), TestDates.day(3)..TestDates.day(3)), cleared)
        }

    @Test
    fun `given non contiguous days then each run is a separate call`() =
        runTest {
            val dataSource = RecordingDataSource()
            val aggregator = DailyAggregator(dataSource)

            aggregator.drain(
                HealthDataType.STEPS,
                listOf(TestDates.day(13), TestDates.day(14), TestDates.day(20)),
                CLASSES,
            ) { _, _ -> }

            assertEquals(2, dataSource.calls.size)
        }
}
