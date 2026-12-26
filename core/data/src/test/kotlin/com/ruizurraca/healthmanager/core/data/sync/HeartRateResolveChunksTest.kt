package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * POT-003: the day resolver loads every sample of the days it is given, so a year of dense heart rate
 * asked it for 365 days at once and the process died with `OutOfMemoryError` (206,736 KB against a
 * 196,608 KB heap, measured on a seeded fixture). The syncer now hands it at most a month per call; the
 * dirty days still all clear, so chunking changes memory, not the result.
 */
@RunWith(RobolectricTestRunner::class)
class HeartRateResolveChunksTest {
    private val now = Instant.parse("2026-12-15T00:00:00Z")

    private fun db(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    private class Source : HealthConnectDataSource by FailingSource() {
        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String = "token"

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage = HcRecordsPage(emptyList(), null)

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage = HcChangesPage(emptyList(), emptyList(), "t2", false, false)
    }

    @Test
    fun `given a year of dirty days then the resolver is called with at most a month each time`() =
        runTest {
            val database = db()
            val dirty = (0 until 365).map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }.toSet()
            val calls = mutableListOf<List<LocalDate>>()
            // One page touches every day once, as a real page does; the per-block drain of ADR-030
            // then resolves each day exactly once instead of re-resolving it for every block.
            var firstPage = true

            HeartRateSyncer(
                dataSource = Source(),
                store = SyncStateStore(access(database)),
                applySamples = {
                    ApplyResult(
                        written = 0,
                        skippedStale = 0,
                        deleted = 0,
                        dirtyDays = if (firstPage) dirty.also { firstPage = false } else emptySet(),
                    )
                },
                resolveDays = { calls += it.toList() },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
            ).sync("manual")

            // 365 days over a 30-day cap is twelve full passes and a five-day remainder.
            assertThat(calls.map { it.size }).containsExactly(30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 5)
            // No day is dropped or resolved twice, and each pass is handed the sorted slice.
            assertThat(calls.flatten().toSet()).isEqualTo(dirty)
            assertThat(calls.flatten().size).isEqualTo(dirty.size)
            assertThat(calls.all { it == it.sorted() }).isEqualTo(true)
            database.close()
        }
}
