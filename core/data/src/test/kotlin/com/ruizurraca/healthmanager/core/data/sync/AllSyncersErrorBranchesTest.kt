package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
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

/**
 * Every syncer maps the same three failure classes. Written once as a table so a new runner that
 * forgets one of the catches fails here instead of only losing coverage.
 */
@RunWith(RobolectricTestRunner::class)
class AllSyncersErrorBranchesTest {
    private val now = Instant.parse("2026-12-15T00:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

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

    private fun sourceFailingWith(error: Throwable) =
        object : HealthConnectDataSource by FailingSource() {
            override suspend fun changesToken(
                type: HealthDataType,
                recordClasses: Set<HcRecordClass>,
            ): String = throw error
        }

    private val mapper = SyncExceptionMapper { SyncFailure.Transient }

    private suspend fun runAndReadFailures(
        type: HealthDataType,
        error: Throwable,
        build: (HealthConnectDataSource, SyncStateStore) -> TypeSyncer,
    ): Int? {
        val database = db()
        val store = SyncStateStore(access(database))
        val syncer = build(sourceFailingWith(error), store)
        runCatching { syncer.sync("manual") }
        val failures = store.get(type)?.consecutiveFailures
        database.close()
        return failures
    }

    private fun builders(): Map<HealthDataType, (HealthConnectDataSource, SyncStateStore) -> TypeSyncer> =
        mapOf(
            HealthDataType.CALORIES to
                { s, st ->
                    com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer(
                        s,
                        st,
                        { _, _ -> applied() },
                        { dayCount(it.toList()) },
                        mapper,
                        clock,
                    )
                },
            HealthDataType.WEIGHT to
                { s, st ->
                    com.ruizurraca.healthmanager.core.data.sync.weight.WeightSyncer(
                        s,
                        st,
                        { _, _ -> applied() },
                        { dayCount(it.toList()) },
                        mapper,
                        clock,
                    )
                },
            HealthDataType.SLEEP to
                { s, st ->
                    com.ruizurraca.healthmanager.core.data.sync.sleep.SleepSyncer(
                        s,
                        st,
                        { _, _ -> applied() },
                        { dayCount(it.toList()) },
                        mapper,
                        clock,
                    )
                },
            HealthDataType.EXERCISE to
                { s, st ->
                    com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseSyncer(
                        s,
                        st,
                        { _, _ -> applied() },
                        { dayCount(it.toList()) },
                        mapper,
                        clock,
                    )
                },
            HealthDataType.HEART_RATE to
                { s, st ->
                    com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer(
                        s,
                        st,
                        { applied() },
                        applyChanges = { applied() },
                        resolveDays = { dayCount(it.toList()) },
                        mapper = mapper,
                        clock = clock,
                    )
                },
        )

    private suspend fun assertAllRecord(error: Throwable) {
        builders().forEach { (type, build) ->
            assertThat(runAndReadFailures(type, error, build)).isEqualTo(1)
        }
    }

    @Test
    fun `given a remote exception then every syncer records it`() =
        runTest {
            assertAllRecord(android.os.RemoteException("binder"))
        }

    @Test
    fun `given a full database then every syncer records it`() =
        runTest {
            assertAllRecord(android.database.sqlite.SQLiteFullException("disk full"))
        }

    @Test
    fun `given an io failure then every syncer records it`() =
        runTest {
            assertAllRecord(java.io.IOException("offline"))
        }

    @Test
    fun `given a security exception then every syncer marks the permission missing`() =
        runTest {
            builders().forEach { (type, build) ->
                val database = db()
                val store = SyncStateStore(access(database))
                val syncer = build(sourceFailingWith(SecurityException("revoked")), store)
                runCatching { syncer.sync("manual") }
                assertThat(store.get(type)?.permissionMissing).isEqualTo(true)
                database.close()
            }
        }
}
