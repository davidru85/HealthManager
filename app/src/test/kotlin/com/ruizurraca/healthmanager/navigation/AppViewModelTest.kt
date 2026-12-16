package com.ruizurraca.healthmanager.navigation

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals as eq

class AppViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After fun tearDown() = Dispatchers.resetMain()

    private class FakeSettings(
        var completed: Boolean,
    ) : SettingsRepository {
        val state = MutableStateFlow(AppSettings(onboardingCompleted = completed))
        override val settings = state

        override suspend fun setSyncInterval(interval: Duration) = Unit

        override suspend fun setHistoryRange(range: Duration) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit

        override suspend fun addPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun clearPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun setLastReminderAt(at: Instant?) = Unit

        override suspend fun setUnitsOverride(units: UnitSystem?) = Unit

        override suspend fun resetToDefaults() = Unit
    }

    private class FakeAccess(
        var granted: Set<HealthDataType>,
    ) : HealthAccessRepository {
        override suspend fun availability() = HealthAvailability.AVAILABLE

        override fun observePermissionState(): Flow<PermissionState> =
            MutableStateFlow(PermissionState(granted, true, true, true, true))

        override suspend fun permissionState() = PermissionState(granted, true, true, true, true)

        override suspend fun refreshPermissionState() = Unit

        override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> = emptySet()

        override suspend fun revokeAllPermissions() = Unit
    }

    @Test fun `completed with grants lands on dashboard`() =
        runTest(dispatcher) {
            val vm = AppViewModel(FakeSettings(true), FakeAccess(setOf(HealthDataType.STEPS)))
            val value = vm.start.first { it != null }
            eq(com.ruizurraca.healthmanager.core.domain.navigation.StartDestination.DASHBOARD, value)
        }

    @Test fun `not completed lands on onboarding`() =
        runTest(dispatcher) {
            val vm = AppViewModel(FakeSettings(false), FakeAccess(emptySet()))
            val value = vm.start.first { it != null }
            eq(com.ruizurraca.healthmanager.core.domain.navigation.StartDestination.ONBOARDING, value)
        }

    @Test fun `reading permissions failing still resolves`() =
        runTest(dispatcher) {
            val failing =
                object : HealthAccessRepository by FakeAccess(emptySet()) {
                    override suspend fun permissionState(): PermissionState = error("no HC")
                }
            val vm = AppViewModel(FakeSettings(false), failing)
            val value = vm.start.first { it != null }
            eq(com.ruizurraca.healthmanager.core.domain.navigation.StartDestination.ONBOARDING, value)
        }
}
