package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.StepsChangeApplier
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertIs

@RunWith(RobolectricTestRunner::class)
class ReopenThenNarrowWindowTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    private class Source : HealthConnectDataSource by FailingSource() {
        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage = HcRecordsPage(records = emptyList(), nextPageToken = null)
    }

    @Test
    fun `given a reopened import with no block committed when the window narrows then it still imports`() =
        runTest {
            val database =
                Room
                    .inMemoryDatabaseBuilder<HealthDatabase>()
                    .setDriver(AndroidSQLiteDriver())
                    .build()
            val store = SyncStateStore(access(database))
            val type = HealthDataType.STEPS
            store.saveToken(type, "token", now, setOf(HcRecordClass.STEPS))
            store.saveImportProgress(type, now.minus(Duration.ofDays(30)), now, 5, 5, now)
            store.markInitialCompleted(type, now)
            // The history grant widens the window, and the process stops before the first block commits.
            store.reopenImportIfWindowWidened(type, Duration.ofDays(365))

            val syncer =
                StepsSyncer(
                    dataSource = Source(),
                    store = store,
                    applyPage = { page, cursor ->
                        StepsChangeApplier(
                            RoomTransactionRunner(database),
                            database.stepsDao(),
                            database.dirtyDayDao(),
                            database.syncStateDao(),
                            nowEpochMs = { now.toEpochMilli() },
                        ).apply(page, cursor = cursor)
                    },
                    drainDays = { 0 },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    historyRange = { Duration.ofDays(365) },
                    historyGranted = { false },
                )

            assertIs<TypeSyncResult.Synced>(syncer.sync("manual"))
            database.close()
        }
}
