package com.ruizurraca.healthmanager.core.data.work

import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncEngine
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.data.sync.SyncRunner
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.StepsChangeApplier
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.testing.TestDates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * The real controller wired to the real schedulers, against real WorkManager state. Only the
 * permission stream, the settings and the sync runner are fakes, so this is the test that proves
 * the pieces actually fit: a grant schedules, a revoke cancels and enables the reminder, and none of
 * them duplicates work.
 */
@RunWith(RobolectricTestRunner::class)
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class BackgroundWorkIntegrationTest {
    private lateinit var work: TestWorkManager

    private class FakeAccess(
        var state: PermissionState,
    ) : HealthAccessRepository {
        val flow = MutableStateFlow(state)

        override suspend fun availability(): HealthAvailability = HealthAvailability.AVAILABLE

        override fun observePermissionState(): Flow<PermissionState> = flow

        override suspend fun permissionState(): PermissionState = state

        override suspend fun refreshPermissionState() = Unit

        override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> = emptySet()

        override suspend fun revokeAllPermissions() = Unit
    }

    private class FakeSettings(
        initial: AppSettings,
    ) : SettingsRepository {
        val state = MutableStateFlow(initial)
        override val settings = state

        override suspend fun setSyncInterval(interval: Duration) = Unit

        override suspend fun setHistoryRange(range: Duration) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit

        override suspend fun addPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun clearPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun setLastReminderAt(at: Instant?) = Unit

        override suspend fun setUnitsOverride(units: UnitSystem?) = Unit

        override suspend fun setLastGrantedTypes(types: Set<HealthDataType>) = Unit

        override suspend fun lastGrantedTypes(): Set<HealthDataType> = emptySet()

        override suspend fun hourlyBackfillCursor(type: HealthDataType): LocalDate? = null

        override suspend fun setHourlyBackfillCursor(
            type: HealthDataType,
            date: LocalDate?,
        ) = Unit

        override suspend fun hourlyBackfillDone(): Boolean = false

        override suspend fun setHourlyBackfillDone(done: Boolean) = Unit

        override suspend fun resetToDefaults() = Unit
    }

    private val granted = PermissionState(setOf(HealthDataType.STEPS), true, false, true, true)
    private val revoked = PermissionState(setOf(HealthDataType.STEPS), false, false, true, true)

    @Before
    fun setUp() {
        work = TestWorkManager.create(ApplicationProvider.getApplicationContext())
    }

    private fun controller(
        access: FakeAccess,
        settings: FakeSettings,
        scope: kotlinx.coroutines.CoroutineScope,
    ) = BackgroundSyncController(
        healthAccess = access,
        settings = settings,
        scheduler = WorkManagerSyncScheduler(work.workManager),
        reminderScheduler = WorkManagerReminderScheduler(work.workManager),
        retentionScheduler = WorkManagerRetentionScheduler(work.workManager),
        scope = scope,
    )

    @Test
    fun `given background granted then one periodic work is enqueued and no reminder`() =
        runTest {
            val access = FakeAccess(granted)
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))

            val job = controller(access, settings, this).start()
            advanceUntilIdle()

            assertThat(work.state(WorkNames.PERIODIC_SYNC)).isEqualTo(WorkInfo.State.ENQUEUED)
            assertThat(work.infos(WorkManagerReminderScheduler.NAME).size).isEqualTo(0)
            job.cancel()
        }

    @Test
    fun `given background revoked then the periodic work is cancelled and the reminder enqueued`() =
        runTest {
            val access = FakeAccess(granted)
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val job = controller(access, settings, this).start()
            advanceUntilIdle()

            access.flow.value = revoked
            advanceUntilIdle()

            assertThat(work.state(WorkNames.PERIODIC_SYNC)).isEqualTo(WorkInfo.State.CANCELLED)
            assertThat(work.state(WorkManagerReminderScheduler.NAME)).isEqualTo(WorkInfo.State.ENQUEUED)
            job.cancel()
        }

    @Test
    fun `given a regrant then the periodic work returns and the reminder is cancelled`() =
        runTest {
            val access = FakeAccess(revoked)
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val job = controller(access, settings, this).start()
            advanceUntilIdle()
            assertThat(work.state(WorkManagerReminderScheduler.NAME)).isEqualTo(WorkInfo.State.ENQUEUED)

            access.flow.value = granted
            advanceUntilIdle()

            assertThat(work.state(WorkNames.PERIODIC_SYNC)).isEqualTo(WorkInfo.State.ENQUEUED)
            assertThat(work.state(WorkManagerReminderScheduler.NAME)).isEqualTo(WorkInfo.State.CANCELLED)
            job.cancel()
        }

    @Test
    fun `given duplicate permission emissions then no duplicate work is created`() =
        runTest {
            val access = FakeAccess(granted)
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val job = controller(access, settings, this).start()
            advanceUntilIdle()

            access.flow.value = granted
            access.flow.value = granted
            advanceUntilIdle()

            assertThat(work.infos(WorkNames.PERIODIC_SYNC).size).isEqualTo(1)
            job.cancel()
        }

    @Test
    fun `given onboarding incomplete then neither periodic work nor reminder is active`() =
        runTest {
            val access = FakeAccess(granted)
            val settings = FakeSettings(AppSettings(onboardingCompleted = false))

            val job = controller(access, settings, this).start()
            advanceUntilIdle()

            assertThat(work.state(WorkNames.PERIODIC_SYNC)).isNull()
            assertThat(work.state(WorkManagerReminderScheduler.NAME)).isNull()
            job.cancel()
        }

    /**
     * The worker is the only path that runs with the app closed. This test assembles the real
     * coordinator, the real engine, the real steps syncer and the real Room applier, and runs the
     * worker exactly as WorkManager would: if the background path were broken, the record would not
     * reach Room.
     */
    @Test
    fun `given a new record and no activity when the periodic worker runs then the record is in Room`() =
        runTest {
            val database =
                androidx.room3.Room
                    .inMemoryDatabaseBuilder<HealthDatabase>()
                    .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
                    .build()
            try {
                val access = InMemoryDatabaseAccess(database)
                val zone = ZoneId.of("UTC")
                val source = OneStepsRecordSource(zone)
                val store = SyncStateStore(access)
                val engine =
                    SyncEngine(
                        syncers =
                            listOf(
                                StepsSyncer(
                                    dataSource = source,
                                    store = store,
                                    applyPage = { page, cursor ->
                                        StepsChangeApplier(
                                            transactionRunner = RoomTransactionRunner(database),
                                            stepsDao = database.stepsDao(),
                                            dirtyDayDao = database.dirtyDayDao(),
                                            syncStateDao = database.syncStateDao(),
                                            nowEpochMs = { TestDates.NOW.toEpochMilli() },
                                        ).apply(page, cursor = cursor)
                                    },
                                    drainDays = { days ->
                                        database.dirtyDayDao().remove(HealthDataType.STEPS, days)
                                        days.size
                                    },
                                    mapper = SyncExceptionMapper(SyncLogger { }),
                                    clock = Clock.fixed(TestDates.NOW, ZoneOffset.UTC),
                                    zone = { zone },
                                ),
                            ),
                        clock = Clock.fixed(TestDates.NOW, ZoneOffset.UTC),
                        permissions = { setOf("android.permission.health.READ_STEPS") },
                        availability = { true },
                    )
                val coordinator =
                    SyncCoordinator(
                        runner =
                            SyncRunner { _, status ->
                                status(engine.registeredTypes)
                                engine.syncAll("periodic")
                            },
                        clock = Clock.fixed(TestDates.NOW, ZoneOffset.UTC),
                        throttleWindow = Duration.ofMinutes(5),
                        lastRunAtEpochMs = { null },
                    )
                val worker = workerFor(coordinator)

                val result = (worker as SyncWorker).doWork()

                assertThat(result).isEqualTo(ListenableWorker.Result.success())
                assertThat(database.stepsDao().countRecords()).isEqualTo(1)
            } finally {
                database.close()
            }
        }

    private fun workerFor(coordinator: SyncCoordinator): ListenableWorker {
        val factory =
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: android.content.Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker = SyncWorker(appContext, workerParameters, coordinator, SyncLogger { })
            }
        return TestListenableWorkerBuilder
            .from(ApplicationProvider.getApplicationContext(), SyncWorker::class.java)
            .setWorkerFactory(factory)
            .build()
    }

    private class InMemoryDatabaseAccess(
        private val database: HealthDatabase,
    ) : DatabaseAccess {
        override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

        override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

        override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
    }

    /** One steps record for today, returned by both the changes page and the range read. */
    private class OneStepsRecordSource(
        private val zone: ZoneId,
    ) : HealthConnectDataSource {
        private val record: HcRecord =
            HcStepsRecord(
                id = "steps-today",
                lastModified = TestDates.NOW,
                originPackage = "com.test.watch",
                start = TestDates.atDay(15, hour = 9),
                startOffsetSeconds = 0,
                end = TestDates.atDay(15, hour = 10),
                endOffsetSeconds = 0,
                count = 1200,
            )

        override suspend fun availability(): HcAvailability = HcAvailability.AVAILABLE

        override suspend fun grantedPermissions(): Set<String> = setOf("android.permission.health.READ_STEPS")

        override suspend fun isBackgroundReadAvailable(): Boolean = true

        override suspend fun isHistoryReadAvailable(): Boolean = false

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String = "token-1"

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage =
            HcChangesPage(
                upserts = listOf(record),
                deletedIds = emptyList(),
                nextToken = "token-2",
                hasMore = false,
                tokenExpired = false,
            )

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage = HcRecordsPage(listOf(record), null)

        override suspend fun aggregateDaily(
            type: HealthDataType,
            days: ClosedRange<java.time.LocalDate>,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDailyAggregate> = emptyList()

        override suspend fun aggregateHourly(
            type: HealthDataType,
            start: LocalDateTime,
            endExclusive: LocalDateTime,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDurationAggregate> = emptyList()

        override suspend fun revokeAllPermissions() = Unit
    }

    @Test
    fun `given a start then retention is scheduled once and survives a revoke`() =
        runTest {
            val access = FakeAccess(granted)
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val job = controller(access, settings, this).start()
            advanceUntilIdle()
            assertThat(work.infos(WorkManagerRetentionScheduler.NAME).size).isEqualTo(1)

            access.flow.value = revoked
            advanceUntilIdle()

            // Retention is local-only: the background permission has no bearing on it.
            assertThat(work.state(WorkManagerRetentionScheduler.NAME)).isEqualTo(WorkInfo.State.ENQUEUED)
            job.cancel()
        }
}
