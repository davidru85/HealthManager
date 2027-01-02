package com.ruizurraca.healthmanager.core.data.wipe

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.settings.SettingsRepositoryImpl
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncRunner
import com.ruizurraca.healthmanager.core.data.work.ReminderScheduler
import com.ruizurraca.healthmanager.core.data.work.RetentionScheduler
import com.ruizurraca.healthmanager.core.data.work.SyncScheduler
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.domain.repository.WipeResult
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The wipe is four separate stores, so the contract is an order, not an atomic transaction. These
 * tests pin the order, and what each failure leaves behind: Room empty but settings intact, or
 * settings reset but schedulers still running. There is no rollback to claim.
 */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
class DataWiperTest {
    private fun database(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(db: HealthDatabase): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { db })

    private class RecordingSyncScheduler : SyncScheduler {
        val log = mutableListOf<String>()
        var throwOnCancel = false

        override fun schedule(interval: Duration) = Unit

        override fun cancel() {
            log += "sync"
            if (throwOnCancel) error("sync cancel failed")
        }
    }

    private class RecordingReminderScheduler : ReminderScheduler {
        val log = mutableListOf<String>()
        var throwOnCancel = false

        override fun scheduleDaily() = Unit

        override fun cancel() {
            log += "reminder"
            if (throwOnCancel) error("reminder cancel failed")
        }
    }

    private class RecordingRetentionScheduler : RetentionScheduler {
        val log = mutableListOf<String>()
        var throwOnCancel = false

        override fun scheduleDaily() = Unit

        override fun cancel() {
            log += "retention"
            if (throwOnCancel) error("retention cancel failed")
        }
    }

    private fun coordinator() =
        SyncCoordinator(
            runner = SyncRunner { _, _ -> SyncReport(SyncTrigger.MANUAL, Instant.EPOCH, Instant.EPOCH, emptyMap()) },
            clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
            throttleWindow = Duration.ofMinutes(5),
            lastRunAtEpochMs = { null },
        )

    private fun settings(store: DataStore<Preferences>) = SettingsRepositoryImpl(store)

    private fun recentReads() =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeRecentReadStore()

    private fun fullHistory() =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeHistoryDepthStore()

    private fun memoryStore(initial: Preferences = emptyPreferences()): DataStore<Preferences> =
        object : DataStore<Preferences> {
            private val state = kotlinx.coroutines.flow.MutableStateFlow(initial)

            override val data: Flow<Preferences> = state

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                val next = transform(state.value)
                state.value = next
                return next
            }
        }

    @Test
    fun `given data then the wipe empties every table and returns SUCCESS`() =
        runTest {
            val db = database()
            val sync = RecordingSyncScheduler()
            val reminder = RecordingReminderScheduler()
            val retention = RecordingRetentionScheduler()
            val wiper =
                DataWiper(
                    coordinator(),
                    access(db),
                    settings(memoryStore()),
                    sync,
                    reminder,
                    retention,
                    fullHistory(),
                    recentReads(),
                )

            db.syncStateDao().upsert(syncStateRow())

            assertEquals(WipeResult.SUCCESS, wiper.wipeAllLocalData())
            assertTrue(
                db
                    .syncStateDao()
                    .observeAll()
                    .first()
                    .isEmpty(),
            )
            assertEquals(listOf("sync", "reminder", "retention"), sync.log + reminder.log + retention.log)
        }

    @Test
    fun `given a clear failure then settings and schedulers are untouched`() =
        runTest {
            val sync = RecordingSyncScheduler()
            val reminder = RecordingReminderScheduler()
            val retention = RecordingRetentionScheduler()
            val failing =
                object : DatabaseAccess {
                    override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T =
                        throw IOException("read should not be used")

                    override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T =
                        throw IOException("disk full")

                    override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = flowOf()
                }
            val store = memoryStore()
            val settings = settings(store)
            val wiper =
                DataWiper(coordinator(), failing, settings, sync, reminder, retention, fullHistory(), recentReads())

            assertEquals(WipeResult.FAILURE, wiper.wipeAllLocalData())
            assertTrue(sync.log.isEmpty() && reminder.log.isEmpty() && retention.log.isEmpty())
            // The settings were never reset: nothing wrote an interval, so the default is read.
            assertEquals(
                Duration.ofHours(1),
                settings.settings.first().syncInterval,
            )
        }

    @Test
    fun `given a settings failure after a successful clear then no scheduler is cancelled`() =
        runTest {
            val db = database()
            val sync = RecordingSyncScheduler()
            val reminder = RecordingReminderScheduler()
            val retention = RecordingRetentionScheduler()
            val exploding =
                object : DataStore<Preferences> {
                    override val data: Flow<Preferences> = flowOf(emptyPreferences())

                    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                        throw IOException("datastore unavailable")
                }
            val wiper =
                DataWiper(
                    coordinator(),
                    access(db),
                    settings(exploding),
                    sync,
                    reminder,
                    retention,
                    fullHistory(),
                    recentReads(),
                )

            db.syncStateDao().upsert(syncStateRow())

            assertEquals(WipeResult.FAILURE, wiper.wipeAllLocalData())
            assertTrue(sync.log.isEmpty() && reminder.log.isEmpty() && retention.log.isEmpty())
            // The clear already happened; the documented order has no rollback.
            assertTrue(
                db
                    .syncStateDao()
                    .observeAll()
                    .first()
                    .isEmpty(),
            )
        }

    @Test
    fun `given a scheduler failure then the result is FAILURE and later steps still do not run`() =
        runTest {
            val db = database()
            val sync = RecordingSyncScheduler().apply { throwOnCancel = true }
            val reminder = RecordingReminderScheduler()
            val retention = RecordingRetentionScheduler()
            val wiper =
                DataWiper(
                    coordinator(),
                    access(db),
                    settings(memoryStore()),
                    sync,
                    reminder,
                    retention,
                    fullHistory(),
                    recentReads(),
                )

            assertEquals(WipeResult.FAILURE, wiper.wipeAllLocalData())
            // Sync failed, so nothing after it ran; earlier work is not rolled back.
            assertEquals(listOf("sync"), sync.log)
            assertTrue(reminder.log.isEmpty() && retention.log.isEmpty())
        }

    @Test
    fun `given a second invocation then it succeeds again and stays empty`() =
        runTest {
            val db = database()
            val sync = RecordingSyncScheduler()
            val reminder = RecordingReminderScheduler()
            val retention = RecordingRetentionScheduler()
            val wiper =
                DataWiper(
                    coordinator(),
                    access(db),
                    settings(memoryStore()),
                    sync,
                    reminder,
                    retention,
                    fullHistory(),
                    recentReads(),
                )

            assertEquals(WipeResult.SUCCESS, wiper.wipeAllLocalData())
            assertEquals(WipeResult.SUCCESS, wiper.wipeAllLocalData())
            assertTrue(
                db
                    .syncStateDao()
                    .observeAll()
                    .first()
                    .isEmpty(),
            )
        }

    @Test
    fun `given a type deletion then only that type's rows and state go`() =
        runTest {
            val db = database()
            val wiper =
                DataWiper(
                    coordinator(),
                    access(db),
                    settings(memoryStore()),
                    RecordingSyncScheduler(),
                    RecordingReminderScheduler(),
                    RecordingRetentionScheduler(),
                    fullHistory(),
                    recentReads(),
                )

            db.syncStateDao().upsert(syncStateRow())
            db.syncStateDao().upsert(syncStateRow(com.ruizurraca.healthmanager.core.model.HealthDataType.CALORIES))

            wiper.deleteLocalData(com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS)

            val remaining = db.syncStateDao().observeAll().first()
            // The other type's row survives: a single-type delete is not a wipe.
            assertEquals(
                listOf(com.ruizurraca.healthmanager.core.model.HealthDataType.CALORIES),
                remaining.map { it.dataType },
            )
        }

    @Test
    fun `given a type deleted then its recent read date is cleared`() =
        runTest {
            val db = database()
            val recent = recentReads()
            val wiper =
                DataWiper(
                    coordinator(),
                    access(db),
                    settings(memoryStore()),
                    RecordingSyncScheduler(),
                    RecordingReminderScheduler(),
                    RecordingRetentionScheduler(),
                    fullHistory(),
                    recent,
                )
            recent.setLastReadOn(
                com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS,
                java.time.LocalDate.of(2026, 12, 15),
            )
            recent.setLastReadOn(
                com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP,
                java.time.LocalDate.of(2026, 12, 15),
            )

            wiper.deleteLocalData(com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS)

            // Without this the next run of the day would skip the re-read of a type that now has no rows.
            assertNull(recent.lastReadOn(com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS))
            assertTrue(recent.lastReadOn(com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP) != null)
        }

    @Test
    fun `given a depth asked for when its data is deleted then the depth is cleared and others stay`() =
        runTest {
            val db = database()
            val flags = fullHistory()
            val wiper =
                DataWiper(
                    coordinator(),
                    access(db),
                    settings(memoryStore()),
                    RecordingSyncScheduler(),
                    RecordingReminderScheduler(),
                    RecordingRetentionScheduler(),
                    flags,
                    recentReads(),
                )

            flags.setRequested(
                com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS,
                com.ruizurraca.healthmanager.core.model.HistoryDepth.THREE_MONTHS,
            )
            flags.setRequested(
                com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT,
                com.ruizurraca.healthmanager.core.model.HistoryDepth.ONE_YEAR,
            )

            wiper.deleteLocalData(com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS)

            // A wiped type starts again at the default; the other type keeps the depth it asked for.
            assertEquals(
                com.ruizurraca.healthmanager.core.model.HistoryDepth.THIRTY_DAYS,
                flags.get(com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS).requested,
            )
            assertEquals(
                com.ruizurraca.healthmanager.core.model.HistoryDepth.ONE_YEAR,
                flags.get(com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT).requested,
            )
        }

    private fun syncStateRow(
        type: com.ruizurraca.healthmanager.core.model.HealthDataType =
            com.ruizurraca.healthmanager.core.model.HealthDataType.STEPS,
    ) = com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity(
        dataType = type,
        changesToken = null,
        tokenObtainedAtEpochMs = null,
        lastSuccessAtEpochMs = 1_000L,
        initialSyncCompletedAtEpochMs = null,
        importCursorEpochMs = null,
        importWindowStartEpochMs = null,
        importWindowEndEpochMs = null,
        importTotalBlocks = null,
        importCompletedBlocks = null,
        permissionMissing = false,
        tokenRecordClasses = null,
        lastError = null,
        consecutiveFailures = 0,
    )
}
