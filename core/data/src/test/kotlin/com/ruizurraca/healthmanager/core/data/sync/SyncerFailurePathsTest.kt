package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer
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
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Every syncer maps a failure to the state row instead of leaving a half-written success. */
@RunWith(RobolectricTestRunner::class)
class SyncerFailurePathsTest {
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

    private fun failingToken() =
        object : HealthConnectDataSource by FailingSource() {
            override suspend fun changesToken(
                type: HealthDataType,
                recordClasses: Set<HcRecordClass>,
            ): String = throw IOException("offline")
        }

    @Test
    fun `given an io failure then calories records it and does not mark success`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            val syncer =
                CaloriesSyncer(
                    dataSource = failingToken(),
                    store = store,
                    applyPage = { _, _ -> applied() },
                    drainDays = { dayCount(it) },
                    mapper = SyncExceptionMapper { SyncFailure.Transient },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                )

            runCatching { syncer.sync("manual") }

            val state = store.get(HealthDataType.CALORIES)
            assertThat(state?.lastSuccessAtEpochMs).isEqualTo(null)
            assertThat(state?.consecutiveFailures).isEqualTo(1)
            database.close()
        }

    @Test
    fun `given an io failure then weight records it`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            val syncer =
                com.ruizurraca.healthmanager.core.data.sync.weight.WeightSyncer(
                    dataSource = failingToken(),
                    store = store,
                    applyPage = { _, _ -> applied() },
                    resolveDuplicates = { },
                    mapper = SyncExceptionMapper { SyncFailure.Transient },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                )

            runCatching { syncer.sync("manual") }

            assertThat(store.get(HealthDataType.WEIGHT)?.consecutiveFailures).isEqualTo(1)
            database.close()
        }

    @Test
    fun `given an io failure then sleep records it`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            val syncer =
                com.ruizurraca.healthmanager.core.data.sync.sleep.SleepSyncer(
                    dataSource = failingToken(),
                    store = store,
                    applyPage = { _, _ -> applied() },
                    resolveDuplicates = { },
                    mapper = SyncExceptionMapper { SyncFailure.Transient },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                )

            runCatching { syncer.sync("manual") }

            assertThat(store.get(HealthDataType.SLEEP)?.consecutiveFailures).isEqualTo(1)
            database.close()
        }

    @Test
    fun `given an io failure then heart rate records it`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            val syncer =
                com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer(
                    dataSource = failingToken(),
                    store = store,
                    applySamples = { applied() },
                    resolveDays = { },
                    mapper = SyncExceptionMapper { SyncFailure.Transient },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                )

            runCatching { syncer.sync("manual") }

            assertThat(store.get(HealthDataType.HEART_RATE)?.consecutiveFailures).isEqualTo(1)
            database.close()
        }
}
