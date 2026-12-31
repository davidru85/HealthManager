package com.ruizurraca.healthmanager.feature.settings

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.ai.AI_CONSENT_VERSION
import com.ruizurraca.healthmanager.core.model.ai.AiConsent
import com.ruizurraca.healthmanager.core.testing.MainDispatcherRule
import com.ruizurraca.healthmanager.core.testing.fakes.FakeAiConsentRepository
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AiSettingsViewModelTest {
    @get:Rule
    val dispatcher = MainDispatcherRule()

    private val consent = FakeAiConsentRepository()

    // Lazy: its scope must be created after the rule installed the test main dispatcher.
    private val viewModel by lazy { AiSettingsViewModel(consent) }

    @Test
    fun `given the switch is turned on then only the dialog opens`() =
        runTest {
            viewModel.state.test {
                assertEquals(AiSettingsUiState(), awaitItem())

                viewModel.setCloudAi(true)

                assertEquals(AiSettingsUiState(dialogVisible = true), awaitItem())
                assertNull(consent.state.value)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given decline then the switch stays off and nothing is stored`() =
        runTest {
            viewModel.state.test {
                awaitItem()
                viewModel.setCloudAi(true)
                awaitItem()

                viewModel.declineCloudAi()

                assertEquals(AiSettingsUiState(), awaitItem())
                assertNull(consent.state.value)
            }
        }

    @Test
    fun `given allow then consent is granted and the switch is on`() =
        runTest {
            viewModel.state.test {
                awaitItem()
                viewModel.setCloudAi(true)
                awaitItem()

                viewModel.allowCloudAi()
                advanceUntilIdle()

                assertEquals(AiSettingsUiState(cloudAllowed = true), expectMostRecentItem())
                assertNotNull(consent.state.value)
            }
        }

    @Test
    fun `given the switch is turned off then consent is revoked at once`() =
        runTest {
            consent.grant()
            viewModel.state.test {
                advanceUntilIdle()
                assertEquals(AiSettingsUiState(cloudAllowed = true), expectMostRecentItem())

                viewModel.setCloudAi(false)

                assertEquals(AiSettingsUiState(), awaitItem())
                assertNull(consent.state.value)
            }
        }

    @Test
    fun `given a consent of an older text then the switch is off`() =
        runTest {
            consent.state.value = AiConsent(AI_CONSENT_VERSION - 1, Instant.EPOCH)

            viewModel.state.test {
                advanceUntilIdle()
                assertEquals(AiSettingsUiState(), expectMostRecentItem())
            }
        }
}
