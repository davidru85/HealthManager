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
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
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

    @Test fun `completed onboarding lands on dashboard`() =
        runTest(dispatcher) {
            val vm = AppViewModel(FakeSettings(true))
            val value = vm.start.first { it != null }
            eq(com.ruizurraca.healthmanager.core.domain.navigation.StartDestination.DASHBOARD, value)
        }

    @Test fun `completed onboarding with zero grants still lands on dashboard`() =
        runTest(dispatcher) {
            // P9-07: after an unlink the grants are gone but the cached rows are not, so gating on a
            // permission count would hide data the user still owns.
            val vm = AppViewModel(FakeSettings(true))
            val value = vm.start.first { it != null }
            eq(com.ruizurraca.healthmanager.core.domain.navigation.StartDestination.DASHBOARD, value)
        }

    @Test fun `not completed lands on onboarding`() =
        runTest(dispatcher) {
            val vm = AppViewModel(FakeSettings(false))
            val value = vm.start.first { it != null }
            eq(com.ruizurraca.healthmanager.core.domain.navigation.StartDestination.ONBOARDING, value)
        }

    @Test fun `settings failing still resolves to onboarding`() =
        runTest(dispatcher) {
            val failing =
                object : SettingsRepository by FakeSettings(false) {
                    override val settings:
                        kotlinx.coroutines.flow.Flow<com.ruizurraca.healthmanager.core.model.AppSettings> =
                        kotlinx.coroutines.flow.flow { error("no datastore") }
                }
            val vm = AppViewModel(failing)
            val value = vm.start.first { it != null }
            eq(com.ruizurraca.healthmanager.core.domain.navigation.StartDestination.ONBOARDING, value)
        }

    @Test fun `start destination does not change while the view model lives`() =
        runTest(dispatcher) {
            val settings = FakeSettings(false)
            val vm = AppViewModel(settings)
            val first = vm.start.first { it != null }
            settings.state.value = settings.state.value.copy(onboardingCompleted = true)
            testScheduler.advanceTimeBy(6_000)
            // A second subscriber after the timeout, which is what coming back to the app is.
            backgroundScope.launch { vm.start.collect {} }
            testScheduler.runCurrent()

            eq(first, vm.start.value)
        }
}
