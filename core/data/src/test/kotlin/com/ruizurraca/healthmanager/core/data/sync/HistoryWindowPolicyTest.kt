package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.domain.DomainConstants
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

/**
 * ADR-032: the import range is the requested depth, and a stored window longer than 30 days is
 * remembered as the depth it already covers, so an install coming from ADR-030 keeps what it imported.
 */
@RunWith(RobolectricTestRunner::class)
class HistoryWindowPolicyTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")

    private fun database(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(db: HealthDatabase): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { db })

    private fun policy(
        db: HealthDatabase,
        depths: FakeHistoryDepthStore = FakeHistoryDepthStore(),
    ) = HistoryWindowPolicy(depths, SyncStateStore(access(db)))

    @Test
    fun `given no depth stored when asked then the range is thirty days`() =
        runTest {
            val db = database()
            val policy = policy(db)

            assertEquals(DomainConstants.INITIAL_IMPORT_RANGE, policy.rangeFor(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a stored depth of three months then the range is ninety days`() =
        runTest {
            val db = database()
            val depths = FakeHistoryDepthStore()
            depths.setRequested(HealthDataType.STEPS, HistoryDepth.THREE_MONTHS)

            assertEquals(Duration.ofDays(90), policy(db, depths).rangeFor(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a stored window of ninety days when asked then three months is remembered`() =
        runTest {
            val db = database()
            val depths = FakeHistoryDepthStore()
            val store = SyncStateStore(access(db))
            store.saveImportProgress(HealthDataType.STEPS, now.minus(Duration.ofDays(90)), now, 0, 1, null)

            assertEquals(Duration.ofDays(90), policy(db, depths).rangeFor(HealthDataType.STEPS))
            assertEquals(HistoryDepth.THREE_MONTHS, depths.get(HealthDataType.STEPS).requested)
            assertEquals(HistoryDepth.THREE_MONTHS, depths.get(HealthDataType.STEPS).loaded)
            db.close()
        }

    @Test
    fun `given a stored window of exactly thirty days then the depth stays thirty days`() =
        runTest {
            val db = database()
            val depths = FakeHistoryDepthStore()
            val store = SyncStateStore(access(db))
            store.saveImportProgress(HealthDataType.STEPS, now.minus(Duration.ofDays(30)), now, 0, 1, null)

            assertEquals(DomainConstants.INITIAL_IMPORT_RANGE, policy(db, depths).rangeFor(HealthDataType.STEPS))
            assertEquals(HistoryDepth.THIRTY_DAYS, depths.get(HealthDataType.STEPS).loaded)
            db.close()
        }
}
