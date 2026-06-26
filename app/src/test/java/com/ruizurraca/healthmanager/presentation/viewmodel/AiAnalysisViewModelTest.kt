package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.domain.repository.LocalAiProvider
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import com.ruizurraca.healthmanager.domain.usecase.RequestAiAnalysisUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AiAnalysisViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val useCase: RequestAiAnalysisUseCase = mockk()
    private val localAiProvider: LocalAiProvider = mockk {
        every { id } returns "aicore_local_provider"
        every { displayName } returns "On-device AICore"
    }
    private val remoteProvider: RemoteAiProvider = mockk {
        every { id } returns "gemini_remote_ai_provider"
        every { displayName } returns "Google Gemini"
        coEvery { isAvailable() } returns true
    }
    private val aiAnalysisProvider: AiAnalysisProvider = mockk(relaxed = true) {
        every { events } returns emptyFlow()
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initEmitsSuccessWhenUseCaseSucceeds() {
        val response = AiAnalysisResponse("r1", "2026-05-16T00:00:00Z", "# Report")
        coEvery { localAiProvider.isAvailable() } returns false
        coEvery { useCase.execute("test_user_id", null, null, null, null, AiChoice.GEMINI_REMOTE) } returns Result.success(response)

        val viewModel = AiAnalysisViewModel(SavedStateHandle(), useCase, localAiProvider, listOf(remoteProvider), aiAnalysisProvider)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is AiAnalysisUiState.Success)
        assertEquals(response, (state as AiAnalysisUiState.Success).response)
    }

    @Test
    fun initPassesCategoryFromSavedStateHandle() {
        val response = AiAnalysisResponse("r1", "2026-05-16T00:00:00Z", "# Report")
        coEvery { localAiProvider.isAvailable() } returns false
        coEvery { useCase.execute("test_user_id", "steps", null, null, null, AiChoice.GEMINI_REMOTE) } returns Result.success(response)

        val viewModel = AiAnalysisViewModel(SavedStateHandle(mapOf("category" to "steps")), useCase, localAiProvider, listOf(remoteProvider), aiAnalysisProvider)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("steps", viewModel.category)
        coVerify { useCase.execute("test_user_id", "steps", null, null, null, AiChoice.GEMINI_REMOTE) }
    }

    @Test
    fun initPassesDateAndSessionIdFromSavedStateHandle() {
        val response = AiAnalysisResponse("r1", "2026-05-16T00:00:00Z", "# Report")
        coEvery { localAiProvider.isAvailable() } returns false
        coEvery { useCase.execute("test_user_id", "steps", null, "2026-05-10", "sess_42", AiChoice.GEMINI_REMOTE) } returns Result.success(response)

        val viewModel = AiAnalysisViewModel(
            SavedStateHandle(mapOf("category" to "steps", "date" to "2026-05-10", "sessionId" to "sess_42")),
            useCase,
            localAiProvider,
            listOf(remoteProvider),
            aiAnalysisProvider
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("steps", viewModel.category)
        assertEquals("2026-05-10", viewModel.date)
        assertEquals("sess_42", viewModel.sessionId)
        coVerify { useCase.execute("test_user_id", "steps", null, "2026-05-10", "sess_42", AiChoice.GEMINI_REMOTE) }
    }

    @Test
    fun initEmitsErrorWhenUseCaseFails() {
        coEvery { localAiProvider.isAvailable() } returns false
        coEvery { useCase.execute(any(), any(), any(), any(), any(), any()) } returns Result.failure(RuntimeException("boom"))

        val viewModel = AiAnalysisViewModel(SavedStateHandle(), useCase, localAiProvider, listOf(remoteProvider), aiAnalysisProvider)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is AiAnalysisUiState.Error)
        assertEquals("boom", (state as AiAnalysisUiState.Error).message)
    }

    @Test
    fun initWhenLocalAiAvailableTransitionsToShowProviderSelection() {
        coEvery { localAiProvider.isAvailable() } returns true

        val viewModel = AiAnalysisViewModel(SavedStateHandle(), useCase, localAiProvider, listOf(remoteProvider), aiAnalysisProvider)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is AiAnalysisUiState.ShowProviderSelection)
        assertEquals(2, (state as AiAnalysisUiState.ShowProviderSelection).providers.size)
    }

    @Test
    fun runAnalysisTriggersUseCaseWithSelectedChoice() {
        coEvery { localAiProvider.isAvailable() } returns true
        val response = AiAnalysisResponse("r1", "2026-05-16T00:00:00Z", "# Report")
        coEvery { useCase.execute("test_user_id", null, null, null, null, AiChoice.LOCAL) } returns Result.success(response)

        val viewModel = AiAnalysisViewModel(SavedStateHandle(), useCase, localAiProvider, listOf(remoteProvider), aiAnalysisProvider)
        viewModel.runAnalysis(AiChoice.LOCAL)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is AiAnalysisUiState.Success)
        assertEquals(response, (state as AiAnalysisUiState.Success).response)
    }
}
