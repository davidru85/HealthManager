package com.ruizurraca.healthmanager.core.data.work

import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkInfo
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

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
