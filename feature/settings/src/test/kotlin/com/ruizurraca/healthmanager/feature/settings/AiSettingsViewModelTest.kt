package com.ruizurraca.healthmanager.feature.settings

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.ai.AI_CONSENT_VERSION
import com.ruizurraca.healthmanager.core.model.ai.AiConsent
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.testing.MainDispatcherRule
import com.ruizurraca.healthmanager.core.testing.fakes.FakeAiConsentRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeAiKeyStore
import kotlinx.coroutines.flow.first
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
    private val keys = FakeAiKeyStore()

    private val viewModel by lazy { AiSettingsViewModel(consent, keys) }

    @Test
    fun `given a typed key then saving it reaches the store and the field clears`() =
        runTest {
            viewModel.state.test {
                awaitItem()
                viewModel.typeKey(AiProviderId.GEMINI, "  AIza-typed-key-9001  ")
                advanceUntilIdle()
                assertEquals("  AIza-typed-key-9001  ", expectMostRecentItem().keyInputs[AiProviderId.GEMINI])

                viewModel.saveKey(AiProviderId.GEMINI, "  AIza-typed-key-9001  ")
                advanceUntilIdle()

                assertEquals("AIza-typed-key-9001", keys.savedText.first().getValue(AiProviderId.GEMINI))
                assertEquals("", expectMostRecentItem().keyInputs[AiProviderId.GEMINI].orEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a saved key then Settings shows only its last four characters`() =
        runTest {
            keys.store(AiProviderId.OPENAI, "sk-a-long-secret-4321")

            assertEquals(
                "4321",
                viewModel.state
                    .first { it.keyPreviews[AiProviderId.OPENAI] != null }
                    .keyPreviews
                    .getValue(AiProviderId.OPENAI)
                    .lastFour,
            )
        }

    @Test
    fun `given a delete then the provider has no key afterwards`() =
        runTest {
            keys.store(AiProviderId.OPENROUTER, "or-key-7777")
            viewModel.deleteKey(AiProviderId.OPENROUTER)
            advanceUntilIdle()

            assertEquals(emptyMap(), keys.savedText.first())
        }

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
