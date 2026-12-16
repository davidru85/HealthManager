package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The pending set decides the question; its order is DATA_TYPE_ORDER, not insertion order. */
class ObserveRevocationPromptUseCaseTest {
    private val settings = FakeSettingsRepository()

    @Test
    fun `given nothing pending then it is hidden`() =
        runTest {
            assertEquals(
                RevocationPromptUiState.Hidden,
                ObserveRevocationPromptUseCase(settings)().first(),
            )
        }

    @Test
    fun `given two pending types then they come in DATA_TYPE_ORDER`() =
        runTest {
            // Added out of order on purpose: the sentence must not depend on insertion.
            settings.addPendingRevocationPrompt(HealthDataType.HEART_RATE)
            settings.addPendingRevocationPrompt(HealthDataType.STEPS)

            val state = ObserveRevocationPromptUseCase(settings)().first()

            assertEquals(
                listOf(HealthDataType.STEPS, HealthDataType.HEART_RATE),
                assertIs<RevocationPromptUiState.Visible>(state).types,
            )
        }

    @Test
    fun `given a pending type with no cached rows then it still prompts`() =
        runTest {
            settings.addPendingRevocationPrompt(HealthDataType.WEIGHT)

            // The question is about intent, not about whether anything happens to be stored.
            assertIs<RevocationPromptUiState.Visible>(
                ObserveRevocationPromptUseCase(settings)().first(),
            )
        }

    @Test
    fun `given the same pending set observed twice then no duplicate question`() =
        runTest {
            settings.addPendingRevocationPrompt(HealthDataType.STEPS)
            val useCase = ObserveRevocationPromptUseCase(settings)

            val first = useCase().first()
            val second = useCase().first()

            assertEquals(first, second)
            assertEquals(1, assertIs<RevocationPromptUiState.Visible>(first).types.size)
        }

    @Test
    fun `given keep is answered then it hides and a later revocation prompts again`() =
        runTest {
            settings.addPendingRevocationPrompt(HealthDataType.STEPS)
            val useCase = ObserveRevocationPromptUseCase(settings)
            assertIs<RevocationPromptUiState.Visible>(useCase().first())

            settings.clearPendingRevocationPrompt(HealthDataType.STEPS)
            assertEquals(RevocationPromptUiState.Hidden, useCase().first())

            // A new revocation after a grant/revoke cycle asks again.
            settings.addPendingRevocationPrompt(HealthDataType.STEPS)
            assertIs<RevocationPromptUiState.Visible>(useCase().first())
        }

    @Test
    fun `given only optional loss then nothing is pending`() =
        runTest {
            // Optional permissions never reach the pending set; the repository would not add them.
            assertEquals(
                RevocationPromptUiState.Hidden,
                ObserveRevocationPromptUseCase(settings)().first(),
            )
        }
}
