package com.ruizurraca.healthmanager.feature.onboarding

import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHealthAccessRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

/** P7: the data step asks for the missing types only, and never for background reads. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class OnboardingRequestSetTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given steps already granted then the data request omits steps and background`() =
        runTest(dispatcher) {
            val requests = mutableListOf<HealthPermissionRequest>()
            val granted = PermissionState(setOf(HealthDataType.STEPS), false, false, true, true)
            val access =
                object : HealthAccessRepository by FakeHealthAccessRepository() {
                    override suspend fun permissionState(): PermissionState = granted

                    override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> {
                        requests += request
                        return emptySet()
                    }
                }
            val viewModel = OnboardingViewModel(access, FakeSettingsRepository())
            viewModel.initialize()
            advanceUntilIdle()

            viewModel.permissionsToRequest()

            assertEquals(HealthDataType.entries.toSet() - HealthDataType.STEPS, requests.single().types)
            assertEquals(false, requests.single().includeBackground)
        }
}
