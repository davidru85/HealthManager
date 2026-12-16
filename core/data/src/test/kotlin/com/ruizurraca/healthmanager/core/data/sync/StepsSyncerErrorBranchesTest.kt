package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** The two failure classes that used to escape unmapped: a remote binder error and a full disk. */
@RunWith(RobolectricTestRunner::class)
class StepsSyncerErrorBranchesTest {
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

    private fun syncerThatFailsWith(
        store: SyncStateStore,
        error: Throwable,
    ) = StepsSyncer(
        dataSource =
            object : HealthConnectDataSource by FailingSource() {
                override suspend fun changesToken(
                    type: HealthDataType,
                    recordClasses: Set<HcRecordClass>,
                ): String = throw error
            },
        store = store,
        applyPage = { _, _ -> applied() },
        drainDays = { dayCount(it) },
        mapper = SyncExceptionMapper { SyncFailure.Unexpected("mapped") },
        clock = Clock.fixed(now, ZoneOffset.UTC),
    )

    @Test
    fun `given a remote exception then it is recorded as a failure`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            val syncer = syncerThatFailsWith(store, android.os.RemoteException("binder"))

            runCatching { syncer.sync("manual") }

            assertThat(store.get(HealthDataType.STEPS)?.consecutiveFailures).isEqualTo(1)
            database.close()
        }

    @Test
    fun `given a full database then it is recorded as a failure`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            val syncer = syncerThatFailsWith(store, android.database.sqlite.SQLiteFullException("disk full"))

            runCatching { syncer.sync("manual") }

            assertThat(store.get(HealthDataType.STEPS)?.consecutiveFailures).isEqualTo(1)
            database.close()
        }
}
