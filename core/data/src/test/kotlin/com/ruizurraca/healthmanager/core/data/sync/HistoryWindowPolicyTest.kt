package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.testing.fakes.FakeFullHistoryStore
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * ADR-030: 30 days until the type's list is opened, then the configured range. A type whose stored
 * window already spans more than 30 days counts as deep and is flagged, so an existing install keeps
 * its depth; a window of exactly 30 days does not.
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
        settings: FakeSettingsRepository = FakeSettingsRepository(),
        flags: FakeFullHistoryStore = FakeFullHistoryStore(),
    ) = HistoryWindowPolicy(settings, flags, SyncStateStore(access(db)))

    @Test
    fun `given an unflagged type with no import then the range is thirty days`() =
        runTest {
            val db = database()
            val policy = policy(db)

            assertEquals(DomainConstants.INITIAL_IMPORT_RANGE, policy.rangeFor(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a flagged type then the range is the configured one`() =
        runTest {
            val db = database()
            val flags = FakeFullHistoryStore()
            flags.addFullHistoryType(HealthDataType.STEPS)

            assertEquals(Duration.ofDays(365), policy(db, flags = flags).rangeFor(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a configured range under thirty days then it wins for a flagged and an unflagged type`() =
        runTest {
            val db = database()
            val settings = FakeSettingsRepository()
            settings.state.value = settings.state.value.copy(historyRange = Duration.ofDays(10))
            val flags = FakeFullHistoryStore()
            val policy = policy(db, settings, flags)

            assertEquals(Duration.ofDays(10), policy.rangeFor(HealthDataType.STEPS))

            flags.addFullHistoryType(HealthDataType.STEPS)

            assertEquals(Duration.ofDays(10), policy.rangeFor(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given a stored window of 365 days then the type is deep and becomes flagged`() =
        runTest {
            val db = database()
            val flags = FakeFullHistoryStore()
            val store = SyncStateStore(access(db))
            store.saveToken(HealthDataType.STEPS, "token", now, emptySet())
            store.saveImportProgress(
                HealthDataType.STEPS,
                now.minus(Duration.ofDays(365)),
                now,
                52,
                52,
                now,
            )
            store.markInitialCompleted(HealthDataType.STEPS, now)
            val policy = HistoryWindowPolicy(FakeSettingsRepository(), flags, store)

            assertEquals(Duration.ofDays(365), policy.rangeFor(HealthDataType.STEPS))
            assertTrue(HealthDataType.STEPS in flags.types)
            db.close()
        }

    @Test
    fun `given a stored window of exactly thirty days then the type is not flagged`() =
        runTest {
            val db = database()
            val flags = FakeFullHistoryStore()
            val store = SyncStateStore(access(db))
            store.saveToken(HealthDataType.STEPS, "token", now, emptySet())
            store.saveImportProgress(
                HealthDataType.STEPS,
                now.minus(DomainConstants.INITIAL_IMPORT_RANGE),
                now,
                5,
                5,
                now,
            )
            store.markInitialCompleted(HealthDataType.STEPS, now)
            val policy = HistoryWindowPolicy(FakeSettingsRepository(), flags, store)

            assertEquals(DomainConstants.INITIAL_IMPORT_RANGE, policy.rangeFor(HealthDataType.STEPS))
            assertTrue(flags.types.isEmpty())
            db.close()
        }
}
