package com.ruizurraca.healthmanager.core.data.repository

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HistoryDepth
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHistoryDepthStore
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * ADR-032: `loaded` moves only once the requested depth has actually been imported. A failure or an
 * interrupted import leaves it where it was, which is what keeps the list's rows and brings the
 * button back.
 */
@RunWith(RobolectricTestRunner::class)
class HistorySettleTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")

    private fun database(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(db: HealthDatabase): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { db })

    private suspend fun storeWithWindow(
        db: HealthDatabase,
        days: Long,
        completed: Boolean,
    ): SyncStateStore {
        val store = SyncStateStore(access(db))
        store.saveImportProgress(HealthDataType.STEPS, now.minus(Duration.ofDays(days)), now, 0, 1, null)
        if (completed) store.markInitialCompleted(HealthDataType.STEPS, now)
        return store
    }

    @Test
    fun `given an import still running then loaded does not move`() =
        runTest {
            val db = database()
            val depths = FakeHistoryDepthStore()
            depths.setRequested(HealthDataType.STEPS, HistoryDepth.THREE_MONTHS)
            val store = storeWithWindow(db, days = 90, completed = false)

            val done = HistorySettle(depths, store).settle(HealthDataType.STEPS)

            assertFalse(done)
            assertEquals(HistoryDepth.THIRTY_DAYS, depths.get(HealthDataType.STEPS).loaded)
            db.close()
        }

    @Test
    fun `given ninety days covered then loaded becomes three months`() =
        runTest {
            val db = database()
            val depths = FakeHistoryDepthStore()
            depths.setRequested(HealthDataType.STEPS, HistoryDepth.THREE_MONTHS)
            val store = storeWithWindow(db, days = 90, completed = true)

            val done = HistorySettle(depths, store).settle(HealthDataType.STEPS)

            assertTrue(done)
            assertEquals(HistoryDepth.THREE_MONTHS, depths.get(HealthDataType.STEPS).loaded)
            db.close()
        }

    @Test
    fun `given the requested depth already loaded then there is nothing pending`() =
        runTest {
            val db = database()
            val depths = FakeHistoryDepthStore()

            assertTrue(HistorySettle(depths, SyncStateStore(access(db))).settle(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a stored window short of the request then loaded stays`() =
        runTest {
            val db = database()
            val depths = FakeHistoryDepthStore()
            depths.setRequested(HealthDataType.STEPS, HistoryDepth.ONE_YEAR)
            val store = storeWithWindow(db, days = 90, completed = true)

            assertFalse(HistorySettle(depths, store).settle(HealthDataType.STEPS))
            assertEquals(HistoryDepth.THIRTY_DAYS, depths.get(HealthDataType.STEPS).loaded)
            db.close()
        }
}
