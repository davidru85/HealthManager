package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiMetrics
import com.ruizurraca.healthmanager.domain.model.AiStepRecord
import com.ruizurraca.healthmanager.domain.model.AiSyncRange
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class GeminiRemoteAiAnalysisProviderTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val promptBuilder = HealthAnalysisPromptBuilder(json)

    private val request = AiAnalysisRequest(
        userId = "user_1",
        syncRange = AiSyncRange("2026-04-01T00:00:00Z", "2026-05-01T00:00:00Z"),
        metrics = AiMetrics(steps = listOf(AiStepRecord("2026-04-10", 9000))),
        language = "Spanish (Spain)"
    )

    private fun client(engine: MockEngine) = HttpClient(engine) {
        install(ContentNegotiation) { json(json) }
    }

    private fun config(apiKey: String = "test-key") = AiProviderConfig(
        baseUrl = "https://generativelanguage.googleapis.com/v1beta/models",
        model = "gemini-test",
        apiKey = apiKey
    )

    @Test
    fun analyzePostsToGeminiEndpointWithKeyAndPromptThenParsesCandidate() = runTest {
        var capturedUrl = ""
        var capturedKey: String? = null
        var capturedBody = ""
        val engine = MockEngine { req ->
            capturedUrl = req.url.encodedPath
            capturedKey = req.url.parameters["key"]
            capturedBody = (req.body as TextContent).text
            respond(
                content = ByteReadChannel(
                    """{"candidates":[{"content":{"parts":[{"text":"# Reporte\nHola"}]}}]}"""
                ),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = GeminiRemoteAiAnalysisProvider(client(engine), config(), promptBuilder)
        val result = provider.analyzeHealthData(request)

        assertEquals("# Reporte\nHola", result.markdownReport)
        assertTrue(result.reportId.isNotBlank())
        Instant.parse(result.timestampIso)

        assertTrue(capturedUrl.endsWith("gemini-test:generateContent"))
        assertEquals("test-key", capturedKey)
        // The serialized request body must embed the analyst prompt.
        assertTrue(capturedBody.contains("Spanish"))
        assertTrue(capturedBody.contains("\\\"totalCount\\\":9000"))
    }

    @Test
    fun analyzeThrowsWhenNotConfigured() = runTest {
        val engine = MockEngine { error("HTTP must not be called when unconfigured") }
        val provider = GeminiRemoteAiAnalysisProvider(client(engine), config(apiKey = ""), promptBuilder)

        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking { provider.analyzeHealthData(request) }
        }
    }

    @Test
    fun analyzeThrowsWhenResponseHasNoCandidates() = runTest {
        val engine = MockEngine {
            respond(
                content = ByteReadChannel("""{"candidates":[]}"""),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        val provider = GeminiRemoteAiAnalysisProvider(client(engine), config(), promptBuilder)

        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking { provider.analyzeHealthData(request) }
        }
    }
}
