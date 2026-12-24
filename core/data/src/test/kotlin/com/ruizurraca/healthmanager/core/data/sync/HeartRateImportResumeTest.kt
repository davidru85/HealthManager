package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateApplier
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class HeartRateImportResumeTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")

    private class Source : HealthConnectDataSource by FailingSource() {
        var tokenRequests = 0
        var reads = 0
        var failOnRead = 2

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String = "token-${++tokenRequests}"

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage {
            reads++
            if (reads == failOnRead) throw IOException("interrupted")
            return HcRecordsPage(emptyList(), null)
        }
    }

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    @Test
    fun `given an interrupted import when resumed then the first token is kept`() =
        runTest {
            val database =
                Room
                    .inMemoryDatabaseBuilder<HealthDatabase>()
                    .setDriver(AndroidSQLiteDriver())
                    .build()
            val source = Source()
            val store = SyncStateStore(access(database))
            val applier =
                HeartRateApplier(access(database), nowEpochMs = { now.toEpochMilli() }) { ZoneId.of("UTC") }
            val syncer =
                HeartRateSyncer(
                    dataSource = source,
                    store = store,
                    applySamples = { page -> applier.apply(page) },
                    resolveDays = { },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                )

            runCatching { syncer.sync("manual") }
            assertEquals("token-1", store.get(HealthDataType.HEART_RATE)?.changesToken)

            syncer.sync("manual")

            assertEquals("token-1", store.get(HealthDataType.HEART_RATE)?.changesToken)
            assertEquals(1, source.tokenRequests)
            database.close()
        }
}
