package com.ruizurraca.healthmanager.core.data.sync

import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.testing.TestDates
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class SyncStateStoreTest {
    private fun store(): Pair<SyncStateStore, HealthDatabase> {
        val db =
            androidx.room3.Room
                .inMemoryDatabaseBuilder<HealthDatabase>()
                .setDriver(AndroidSQLiteDriver())
                .build()
        return SyncStateStore(LazyDatabaseAccess(DatabaseOpener { db })) to db
    }

    @Test
    fun `given no row when marking success then a row is created with the timestamp`() =
        runTest {
            val (store, db) = store()

            store.markSuccess(HealthDataType.STEPS, TestDates.NOW)

            val state = db.syncStateDao().get(HealthDataType.STEPS)
            assertEquals(TestDates.NOW.toEpochMilli(), state?.lastSuccessAtEpochMs)
            assertEquals(0, state?.consecutiveFailures)
            db.close()
        }

    @Test
    fun `given failures when marking then the counter increments`() =
        runTest {
            val (store, db) = store()

            store.markFailure(HealthDataType.STEPS, SyncFailure.Transient)
            store.markFailure(HealthDataType.STEPS, SyncFailure.QuotaExceeded)

            val state = db.syncStateDao().get(HealthDataType.STEPS)
            assertEquals(2, state?.consecutiveFailures)
            assertEquals("QuotaExceeded", state?.lastError)
            db.close()
        }

    @Test
    fun `given a non counting failure then the counter stays`() =
        runTest {
            val (store, db) = store()

            store.markFailure(HealthDataType.STEPS, SyncFailure.PermissionMissing, countAsFailure = false)

            val state = db.syncStateDao().get(HealthDataType.STEPS)

            assertEquals(0, state?.consecutiveFailures)
            assertEquals("PermissionMissing", state?.lastError)
            db.close()
        }

    @Test
    fun `given a failure then a success clears the error and the counter`() =
        runTest {
            val (store, db) = store()
            store.markFailure(HealthDataType.STEPS, SyncFailure.Transient)

            store.markSuccess(HealthDataType.STEPS, TestDates.NOW)

            val state = db.syncStateDao().get(HealthDataType.STEPS)
            assertNull(state?.lastError)
            assertEquals(0, state?.consecutiveFailures)
            db.close()
        }

    @Test
    fun `given unexpected failures then the code carries the class name`() =
        runTest {
            val (store, db) = store()

            store.markFailure(HealthDataType.STEPS, SyncFailure.Unexpected("IOException"))

            val state = db.syncStateDao().get(HealthDataType.STEPS)

            assertEquals("Unexpected:IOException", state?.lastError)
            db.close()
        }

    @Test
    fun `given the permission flag when setting then success clears it`() =
        runTest {
            val (store, db) = store()

            store.markPermissionMissing(HealthDataType.STEPS, true)
            assertEquals(true, db.syncStateDao().get(HealthDataType.STEPS)?.permissionMissing)

            store.markSuccess(HealthDataType.STEPS, TestDates.NOW)
            assertEquals(false, db.syncStateDao().get(HealthDataType.STEPS)?.permissionMissing)
            db.close()
        }

    @Test
    fun `given initial completion then only that timestamp changes`() =
        runTest {
            val (store, db) = store()
            store.markSuccess(HealthDataType.STEPS, TestDates.NOW)

            store.markInitialCompleted(HealthDataType.STEPS, TestDates.NOW)

            val state = db.syncStateDao().get(HealthDataType.STEPS)
            assertEquals(TestDates.NOW.toEpochMilli(), state?.initialSyncCompletedAtEpochMs)
            assertEquals(TestDates.NOW.toEpochMilli(), state?.lastSuccessAtEpochMs)
            db.close()
        }

    @Test
    fun `given a stored type when clearing then only that type is removed`() =
        runTest {
            val (store, db) = store()
            store.markSuccess(HealthDataType.STEPS, TestDates.NOW)
            store.markSuccess(HealthDataType.SLEEP, TestDates.NOW)

            store.clear(HealthDataType.STEPS)

            assertNull(db.syncStateDao().get(HealthDataType.STEPS))
            val sleep = db.syncStateDao().get(HealthDataType.SLEEP)

            assertEquals(TestDates.NOW.toEpochMilli(), sleep?.lastSuccessAtEpochMs)
            db.close()
        }
}
