package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.model.AiMetrics
import com.ruizurraca.healthmanager.domain.model.AiSyncRange
import com.ruizurraca.healthmanager.domain.repository.LocalAiProvider
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutingAiAnalysisProviderTest {

    private val localProvider: LocalAiProvider = mockk(relaxed = true)
    private val remoteProvider: RemoteAiProvider = mockk(relaxed = true)

    private val router = RoutingAiAnalysisProvider(localProvider, remoteProvider)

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
        coEvery { remoteProvider.analyzeHealthData(request) } returns remoteResponse

        val result = router.analyzeHealthData(request)

        assertEquals(remoteResponse, result)
        coVerify(exactly = 1) { remoteProvider.analyzeHealthData(request) }
    }

    @Test
    fun analyzeUsesRemoteProviderWhenLocalNotAvailable() = runBlocking {
        val remoteResponse = response("remote")
        coEvery { localProvider.isAvailable() } returns false
        coEvery { remoteProvider.analyzeHealthData(request) } returns remoteResponse

        val result = router.analyzeHealthData(request)

        assertEquals(remoteResponse, result)
        coVerify(exactly = 0) { localProvider.analyzeHealthData(any()) }
        coVerify(exactly = 1) { remoteProvider.analyzeHealthData(request) }
    }

    private fun response(source: String): AiAnalysisResponse = AiAnalysisResponse(
        reportId = "report_$source",
        timestampIso = "2026-02-01T00:00:00Z",
        markdownReport = "# Report from $source"
    )
}
