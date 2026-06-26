package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.model.AiMetrics
import com.ruizurraca.healthmanager.domain.model.AiSyncRange
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.domain.repository.AiRoutingEvent
import com.ruizurraca.healthmanager.domain.repository.LocalAiProvider
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutingAiAnalysisProviderTest {

    private val localProvider: LocalAiProvider = mockk(relaxed = true) {
        every { id } returns "local"
        every { displayName } returns "Local AI"
    }
    private val remoteProvider: RemoteAiProvider = mockk(relaxed = true) {
        every { id } returns "gemini_remote_ai_provider"
        every { displayName } returns "Remote AI"
        coEvery { isAvailable() } returns true
    }

    private val router = RoutingAiAnalysisProvider(localProvider, listOf(remoteProvider))

    private val request = AiAnalysisRequest(
        userId = "test_user_id",
        syncRange = AiSyncRange(startIso = "2026-01-01T00:00:00Z", endIso = "2026-01-31T00:00:00Z"),
        metrics = AiMetrics()
    )

    @Test
    fun analyzeUsesLocalProviderWhenAvailable() = runBlocking {
        val localResponse = response("local")
        coEvery { localProvider.isAvailable() } returns true
        coEvery { localProvider.analyzeHealthData(request) } returns localResponse

        val result = router.analyzeHealthData(request)

        assertEquals(localResponse, result)
        coVerify(exactly = 0) { remoteProvider.analyzeHealthData(any()) }
    }

    @Test
    fun analyzeFallsBackToRemoteWhenLocalInferenceFails() = runBlocking {
        val remoteResponse = response("remote")
        coEvery { localProvider.isAvailable() } returns true
        coEvery { localProvider.analyzeHealthData(request) } throws RuntimeException("on-device failure")
        coEvery { remoteProvider.isAvailable() } returns true
        coEvery { remoteProvider.analyzeHealthData(request) } returns remoteResponse

        val result = router.analyzeHealthData(request)

        assertEquals(remoteResponse, result)
        coVerify(exactly = 1) { remoteProvider.analyzeHealthData(request) }
    }

    @Test
    fun analyzeUsesRemoteProviderWhenLocalNotAvailable() = runBlocking {
        val remoteResponse = response("remote")
        coEvery { localProvider.isAvailable() } returns false
        coEvery { remoteProvider.isAvailable() } returns true
        coEvery { remoteProvider.analyzeHealthData(request) } returns remoteResponse

        val result = router.analyzeHealthData(request)

        assertEquals(remoteResponse, result)
        coVerify(exactly = 0) { localProvider.analyzeHealthData(any()) }
        coVerify(exactly = 1) { remoteProvider.analyzeHealthData(request) }
    }

    @Test
    fun analyzeTriesNextRemoteWhenEarlierRemoteFails() = runBlocking {
        val primary: RemoteAiProvider = mockk(relaxed = true) {
            every { id } returns "primary"
            coEvery { isAvailable() } returns true
        }
        val secondary: RemoteAiProvider = mockk(relaxed = true) {
            every { id } returns "secondary"
            coEvery { isAvailable() } returns true
        }
        val secondaryResponse = response("secondary")
        coEvery { localProvider.isAvailable() } returns false
        coEvery { primary.analyzeHealthData(request) } throws RuntimeException("primary down")
        coEvery { secondary.analyzeHealthData(request) } returns secondaryResponse

        val chainRouter = RoutingAiAnalysisProvider(localProvider, listOf(primary, secondary))
        val result = chainRouter.analyzeHealthData(request)

        assertEquals(secondaryResponse, result)
        coVerify(exactly = 1) { primary.analyzeHealthData(request) }
        coVerify(exactly = 1) { secondary.analyzeHealthData(request) }
    }

    @Test
    fun analyzeStopsAtFirstSuccessfulRemote() = runBlocking {
        val primary: RemoteAiProvider = mockk(relaxed = true) {
            every { id } returns "primary"
            coEvery { isAvailable() } returns true
        }
        val secondary: RemoteAiProvider = mockk(relaxed = true) {
            every { id } returns "secondary"
            coEvery { isAvailable() } returns true
        }
        val primaryResponse = response("primary")
        coEvery { localProvider.isAvailable() } returns false
        coEvery { primary.analyzeHealthData(request) } returns primaryResponse

        val chainRouter = RoutingAiAnalysisProvider(localProvider, listOf(primary, secondary))
        val result = chainRouter.analyzeHealthData(request)

        assertEquals(primaryResponse, result)
        coVerify(exactly = 0) { secondary.analyzeHealthData(any()) }
    }

    @Test
    fun analyzeThrowsWhenLocalUnavailableAndAllRemotesFail() {
        val primary: RemoteAiProvider = mockk(relaxed = true) {
            every { id } returns "primary"
            coEvery { isAvailable() } returns true
        }
        val secondary: RemoteAiProvider = mockk(relaxed = true) {
            every { id } returns "secondary"
            coEvery { isAvailable() } returns true
        }
        coEvery { localProvider.isAvailable() } returns false
        coEvery { primary.analyzeHealthData(request) } throws RuntimeException("primary down")
        coEvery { secondary.analyzeHealthData(request) } throws RuntimeException("secondary down")

        val chainRouter = RoutingAiAnalysisProvider(localProvider, listOf(primary, secondary))

        assertThrows(RuntimeException::class.java) {
            runBlocking { chainRouter.analyzeHealthData(request) }
        }
    }

    @Test
    fun analyzeThrowsWhenLocalUnavailableAndNoRemotesConfigured() {
        coEvery { localProvider.isAvailable() } returns false
        val chainRouter = RoutingAiAnalysisProvider(localProvider, emptyList())

        assertThrows(IllegalStateException::class.java) {
            runBlocking { chainRouter.analyzeHealthData(request) }
        }
    }

    @Test
    fun analyzeEmitsAttemptAndSuccessEvents() = runBlocking {
        val localResponse = response("local")
        coEvery { localProvider.isAvailable() } returns true
        coEvery { localProvider.analyzeHealthData(request) } returns localResponse

        val emittedEvents = mutableListOf<AiRoutingEvent>()
        val collectJob = launch(Dispatchers.Unconfined) {
            router.events.collect { emittedEvents.add(it) }
        }

        router.analyzeHealthData(request)
        collectJob.cancel()

        assertEquals(2, emittedEvents.size)
        assertTrue(emittedEvents[0] is AiRoutingEvent.Attempt)
        assertEquals("local", (emittedEvents[0] as AiRoutingEvent.Attempt).providerId)
        assertTrue(emittedEvents[1] is AiRoutingEvent.Success)
        assertEquals("local", (emittedEvents[1] as AiRoutingEvent.Success).providerId)
    }

    @Test
    fun analyzeEmitsAttemptFailureAndFallbackEvents() = runBlocking {
        val remoteResponse = response("remote")
        coEvery { localProvider.isAvailable() } returns true
        coEvery { localProvider.analyzeHealthData(request) } throws RuntimeException("local failure")
        coEvery { remoteProvider.isAvailable() } returns true
        coEvery { remoteProvider.analyzeHealthData(request) } returns remoteResponse

        val emittedEvents = mutableListOf<AiRoutingEvent>()
        val collectJob = launch(Dispatchers.Unconfined) {
            router.events.collect { emittedEvents.add(it) }
        }

        router.analyzeHealthData(request)
        collectJob.cancel()

        assertEquals(4, emittedEvents.size)
        // Local Attempt
        assertTrue(emittedEvents[0] is AiRoutingEvent.Attempt)
        assertEquals("local", (emittedEvents[0] as AiRoutingEvent.Attempt).providerId)
        // Local Failure
        assertTrue(emittedEvents[1] is AiRoutingEvent.Failure)
        assertEquals("local", (emittedEvents[1] as AiRoutingEvent.Failure).providerId)
        assertEquals("local failure", (emittedEvents[1] as AiRoutingEvent.Failure).errorMessage)
        // Remote Attempt
        assertTrue(emittedEvents[2] is AiRoutingEvent.Attempt)
        assertEquals("gemini_remote_ai_provider", (emittedEvents[2] as AiRoutingEvent.Attempt).providerId)
        // Remote Success
        assertTrue(emittedEvents[3] is AiRoutingEvent.Success)
        assertEquals("gemini_remote_ai_provider", (emittedEvents[3] as AiRoutingEvent.Success).providerId)
    }

    @Test
    fun analyzeForcedLocalUsesLocal() = runBlocking {
        val localResponse = response("local")
        coEvery { localProvider.isAvailable() } returns true
        coEvery { localProvider.analyzeHealthData(request, any()) } returns localResponse

        val result = router.analyzeHealthData(request, AiChoice.LOCAL)

        assertEquals(localResponse, result)
        coVerify(exactly = 0) { remoteProvider.analyzeHealthData(any(), any()) }
    }

    @Test
    fun analyzeForcedLocalThrowsOnLocalFailureAndDoesNotFallback() = runBlocking {
        coEvery { localProvider.isAvailable() } returns true
        coEvery { localProvider.analyzeHealthData(request, any()) } throws RuntimeException("local failure")

        assertThrows(RuntimeException::class.java) {
            runBlocking { router.analyzeHealthData(request, AiChoice.LOCAL) }
        }
        coVerify(exactly = 0) { remoteProvider.analyzeHealthData(any(), any()) }
    }

    @Test
    fun analyzeForcedRemoteSkipsLocalAndUsesRemote() = runBlocking {
        val remoteResponse = response("remote")
        coEvery { localProvider.isAvailable() } returns true
        coEvery { remoteProvider.analyzeHealthData(request, any()) } returns remoteResponse

        val result = router.analyzeHealthData(request, AiChoice.GEMINI_REMOTE)

        assertEquals(remoteResponse, result)
        coVerify(exactly = 0) { localProvider.analyzeHealthData(any(), any()) }
        coVerify(exactly = 1) { remoteProvider.analyzeHealthData(request, any()) }
    }

    private fun response(source: String): AiAnalysisResponse = AiAnalysisResponse(
        reportId = "report_$source",
        timestampIso = "2026-02-01T00:00:00Z",
        markdownReport = "# Report from $source"
    )
}
