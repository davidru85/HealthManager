package com.ruizurraca.healthmanager.core.data.repository

import androidx.sqlite.driver.AndroidSQLiteDriver
import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.TypePhase
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class TypeSyncStateReaderTest {
    private fun database(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(db: HealthDatabase): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { db })

    private fun state(
        type: HealthDataType = HealthDataType.STEPS,
        token: String? = null,
        initialCompleted: Long? = null,
        permissionMissing: Boolean = false,
        completedBlocks: Int? = null,
        totalBlocks: Int? = null,
        failures: Int = 0,
        error: String? = null,
    ) = SyncStateEntity(
        dataType = type,
        changesToken = token,
        tokenObtainedAtEpochMs = token?.let { 1L },
        lastSuccessAtEpochMs = null,
        initialSyncCompletedAtEpochMs = initialCompleted,
        importCursorEpochMs = null,
        importWindowStartEpochMs = null,
        importWindowEndEpochMs = null,
        importTotalBlocks = totalBlocks,
        importCompletedBlocks = completedBlocks,
        permissionMissing = permissionMissing,
        tokenRecordClasses = null,
        lastError = error,
        consecutiveFailures = failures,
    )

    private suspend fun read(
        entity: SyncStateEntity,
    ): Map<HealthDataType, com.ruizurraca.healthmanager.core.model.TypeSyncState> {
        val db = database()
        db.syncStateDao().upsert(entity)
        return TypeSyncStateReader(access(db)).observe().let { flow ->
            var result: Map<HealthDataType, com.ruizurraca.healthmanager.core.model.TypeSyncState> = emptyMap()
            flow.test {
                result = awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
            result
        }
    }

    @Test
    fun `given no row then the map is empty`() =
        runTest {
            val db = database()

            TypeSyncStateReader(access(db)).observe().test {
                assertEquals(emptyMap(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given permission missing then that phase wins over importing`() =
        runTest {
            val states = read(state(token = "t", permissionMissing = true, completedBlocks = 1, totalBlocks = 5))

            assertEquals(TypePhase.PERMISSION_MISSING, states.getValue(HealthDataType.STEPS).phase)
        }

    @Test
    fun `given no token and no completion then never synced`() =
        runTest {
            val states = read(state())

            assertEquals(TypePhase.NEVER_SYNCED, states.getValue(HealthDataType.STEPS).phase)
        }

    @Test
    fun `given a token and both counters then importing with progress`() =
        runTest {
            val states = read(state(token = "t", completedBlocks = 2, totalBlocks = 5))

            val steps = states.getValue(HealthDataType.STEPS)
            assertEquals(TypePhase.IMPORTING, steps.phase)
            assertEquals(2, steps.importProgress?.completedBlocks)
            assertEquals(5, steps.importProgress?.totalBlocks)
        }

    @Test
    fun `given a token without counters then never synced rather than fabricated progress`() =
        runTest {
            val states = read(state(token = "t"))

            assertEquals(TypePhase.NEVER_SYNCED, states.getValue(HealthDataType.STEPS).phase)
        }

    @Test
    fun `given failures after completion then failed with the parsed error`() =
        runTest {
            val states = read(state(token = "t", initialCompleted = 1, failures = 2, error = "Transient"))

            val steps = states.getValue(HealthDataType.STEPS)
            assertEquals(TypePhase.FAILED, steps.phase)
            assertEquals(SyncFailure.Transient, steps.lastError)
        }

    @Test
    fun `given an unexpected stored error then it is parsed with its class name`() =
        runTest {
            val states = read(state(token = "t", initialCompleted = 1, failures = 1, error = "Unexpected:IOException"))

            assertEquals(SyncFailure.Unexpected("IOException"), states.getValue(HealthDataType.STEPS).lastError)
        }

    @Test
    fun `given an unknown stored error then it maps to the invalid marker`() =
        runTest {
            val states = read(state(token = "t", initialCompleted = 1, failures = 1, error = "Nope"))

            assertEquals(
                SyncFailure.Unexpected("InvalidStoredFailure"),
                states.getValue(HealthDataType.STEPS).lastError,
            )
        }

    @Test
    fun `given a completed sync then up to date`() =
        runTest {
            val states = read(state(token = "t", initialCompleted = 1))

            assertEquals(TypePhase.UP_TO_DATE, states.getValue(HealthDataType.STEPS).phase)
        }

    @Test
    fun `given two rows then the map has one entry per type`() =
        runTest {
            val db = database()
            db.syncStateDao().upsert(state(type = HealthDataType.STEPS, token = "a", initialCompleted = 1))
            db.syncStateDao().upsert(state(type = HealthDataType.SLEEP, token = "b", initialCompleted = 1))

            TypeSyncStateReader(access(db)).observe().test {
                assertEquals(setOf(HealthDataType.STEPS, HealthDataType.SLEEP), awaitItem().keys)
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given a failed first import then the phase is FAILED, not NEVER_SYNCED`() =
        runTest {
            // A failed first import used to read as "loading", so the card spun forever.
            val state = read(state(failures = 1, error = "Transient"))[HealthDataType.STEPS]

            assertEquals(TypePhase.FAILED, state?.phase)
        }
}
