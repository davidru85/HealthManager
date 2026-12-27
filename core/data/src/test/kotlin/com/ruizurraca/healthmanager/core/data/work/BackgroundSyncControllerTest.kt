package com.ruizurraca.healthmanager.core.data.work

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * The controller is the only place that decides whether background sync is even possible. The
 * danger it guards against is a permission change silently leaving periodic work running.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class BackgroundSyncControllerTest {
    private class FakeAccess(
        var state: PermissionState = PermissionState(emptySet(), false, false, true, true),
    ) : HealthAccessRepository {
        val flow = MutableStateFlow(state)
        var refreshCalls = 0

        override suspend fun availability(): HealthAvailability = HealthAvailability.AVAILABLE

        override fun observePermissionState(): Flow<PermissionState> = flow

        override suspend fun permissionState(): PermissionState = state

        override suspend fun refreshPermissionState() {
            refreshCalls += 1
        }

        override fun permissionsToRequest(
            request: com.ruizurraca.healthmanager.core.model.HealthPermissionRequest,
        ): Set<String> = emptySet()

        override suspend fun revokeAllPermissions() = Unit
    }

    private class FakeSettings(
        initial: AppSettings = AppSettings(),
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

    private class RecordingScheduler : SyncScheduler {
        val scheduled = mutableListOf<Duration>()
        var cancelled = 0

        override fun schedule(interval: Duration) {
            scheduled += interval
        }

        override fun cancel() {
            cancelled += 1
        }
    }

    private class RecordingReminder : ReminderScheduler {
        var scheduled = 0
        var cancelled = 0

        override fun scheduleDaily() {
            scheduled += 1
        }

        override fun cancel() {
            cancelled += 1
        }
    }

    private class RecordingRetention : RetentionScheduler {
        var scheduled = 0
        var cancelled = 0

        override fun scheduleDaily() {
            scheduled += 1
        }

        override fun cancel() {
            cancelled += 1
        }
    }

    private fun controller(
        access: FakeAccess,
        settings: FakeSettings,
        sync: RecordingScheduler,
        reminder: RecordingReminder,
        scope: TestScope,
        retention: RecordingRetention = RecordingRetention(),
    ) = BackgroundSyncController(access, settings, sync, reminder, retention, scope)

    @Test
    fun `given background granted then the periodic sync is scheduled once`() =
        runTest {
            val access = FakeAccess(PermissionState(setOf(HealthDataType.STEPS), true, false, true, true))
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val sync = RecordingScheduler()

            val c = controller(access, settings, sync, RecordingReminder(), this)
            val job = c.start()
            advanceUntilIdle()

            assertThat(sync.scheduled.size).isEqualTo(1)
            job.cancel()
        }

    @Test
    fun `given background revoked then the periodic sync is cancelled and the reminder scheduled`() =
        runTest {
            val access = FakeAccess(PermissionState(setOf(HealthDataType.STEPS), true, false, true, true))
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val sync = RecordingScheduler()
            val reminder = RecordingReminder()
            val c = controller(access, settings, sync, reminder, this)
            val job = c.start()
            advanceUntilIdle()

            access.flow.value = PermissionState(setOf(HealthDataType.STEPS), false, false, true, true)
            advanceUntilIdle()

            assertThat(sync.cancelled).isEqualTo(1)
            assertThat(reminder.scheduled).isEqualTo(1)
            job.cancel()
        }

    @Test
    fun `given the feature is unavailable then the periodic sync is not scheduled`() =
        runTest {
            val access = FakeAccess(PermissionState(setOf(HealthDataType.STEPS), true, false, false, true))
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val sync = RecordingScheduler()

            val job = controller(access, settings, sync, RecordingReminder(), this).start()
            advanceUntilIdle()

            assertThat(sync.scheduled.size).isEqualTo(0)
            job.cancel()
        }

    @Test
    fun `given onboarding is incomplete then neither is active`() =
        runTest {
            val access = FakeAccess(PermissionState(setOf(HealthDataType.STEPS), true, false, true, true))
            val settings = FakeSettings(AppSettings(onboardingCompleted = false))
            val sync = RecordingScheduler()
            val reminder = RecordingReminder()

            val job = controller(access, settings, sync, reminder, this).start()
            advanceUntilIdle()

            assertThat(sync.scheduled.size).isEqualTo(0)
            assertThat(reminder.scheduled).isEqualTo(0)
            job.cancel()
        }

    @Test
    fun `given an unchanged tuple then no second call happens`() =
        runTest {
            val access = FakeAccess(PermissionState(setOf(HealthDataType.STEPS), true, false, true, true))
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val sync = RecordingScheduler()
            val c = controller(access, settings, sync, RecordingReminder(), this)
            val job = c.start()
            advanceUntilIdle()

            access.flow.value = PermissionState(setOf(HealthDataType.STEPS), true, false, true, true)
            advanceUntilIdle()

            assertThat(sync.scheduled.size).isEqualTo(1)
            job.cancel()
        }

    @Test
    fun `given default settings when scheduled then the period is four hours`() =
        runTest {
            val access = FakeAccess(PermissionState(setOf(HealthDataType.STEPS), true, false, true, true))
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val sync = RecordingScheduler()

            val job = controller(access, settings, sync, RecordingReminder(), this).start()
            advanceUntilIdle()

            assertThat(sync.scheduled.single()).isEqualTo(Duration.ofHours(4))
            job.cancel()
        }

    @Test
    fun `given an interval change then the schedule is updated`() =
        runTest {
            val access = FakeAccess(PermissionState(setOf(HealthDataType.STEPS), true, false, true, true))
            val settings = FakeSettings(AppSettings(onboardingCompleted = true, syncInterval = Duration.ofHours(1)))
            val sync = RecordingScheduler()
            val c = controller(access, settings, sync, RecordingReminder(), this)
            val job = c.start()
            advanceUntilIdle()

            settings.state.value = settings.state.value.copy(syncInterval = Duration.ofHours(2))
            advanceUntilIdle()

            assertThat(sync.scheduled.last()).isEqualTo(Duration.ofHours(2))
            job.cancel()
        }

    @Test
    fun `given a regrant then the reminder is cancelled`() =
        runTest {
            val access = FakeAccess(PermissionState(setOf(HealthDataType.STEPS), false, false, true, true))
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val reminder = RecordingReminder()
            val c = controller(access, settings, RecordingScheduler(), reminder, this)
            val job = c.start()
            advanceUntilIdle()
            assertThat(reminder.scheduled).isEqualTo(1)

            access.flow.value = PermissionState(setOf(HealthDataType.STEPS), true, false, true, true)
            advanceUntilIdle()

            assertThat(reminder.cancelled).isEqualTo(1)
            job.cancel()
        }

    @Test
    fun `given only optional permission changes then scheduling is untouched`() =
        runTest {
            val access =
                FakeAccess(PermissionState(setOf(HealthDataType.STEPS, HealthDataType.SLEEP), true, true, true, true))
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val sync = RecordingScheduler()
            val c = controller(access, settings, sync, RecordingReminder(), this)
            val job = c.start()
            advanceUntilIdle()

            access.flow.value = PermissionState(setOf(HealthDataType.STEPS), true, false, true, true)
            advanceUntilIdle()

            // History/active/resting changes must not churn the periodic work.
            assertThat(sync.scheduled.size).isEqualTo(1)
            assertThat(sync.cancelled).isEqualTo(0)
            job.cancel()
        }

    @Test
    fun `given a returning user with background granted then the schedule is created without onboarding`() =
        runTest {
            // The defect: observePermissionState never emitted for a returning user, so a cold start
            // scheduled nothing. The controller must react to the seeded emission alone.
            val access = FakeAccess(PermissionState(setOf(HealthDataType.STEPS), true, false, true, true))
            val settings = FakeSettings(AppSettings(onboardingCompleted = true))
            val sync = RecordingScheduler()

            val job = controller(access, settings, sync, RecordingReminder(), this).start()
            advanceUntilIdle()

            assertThat(sync.scheduled.size).isEqualTo(1)
            job.cancel()
        }
}
