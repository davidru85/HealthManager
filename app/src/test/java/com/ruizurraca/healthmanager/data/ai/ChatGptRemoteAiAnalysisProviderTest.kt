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
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ChatGptRemoteAiAnalysisProviderTest {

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

    private fun config(apiKey: String = "gpt-key") = AiProviderConfig(
        baseUrl = "https://api.openai.com/v1/chat/completions",
        model = "gpt-4o-mini",
        apiKey = apiKey
    )

    @Test
    fun analyzePostsChatCompletionWithBearerAuthThenParsesChoice() = runTest {
        var authHeader: String? = null
        var capturedBody = ""
        val engine = MockEngine { req ->
            authHeader = req.headers[HttpHeaders.Authorization]
            capturedBody = (req.body as TextContent).text
            respond(
                content = ByteReadChannel(
                    """{"choices":[{"message":{"role":"assistant","content":"# Reporte\nHola ChatGPT"}}]}"""
                ),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = ChatGptRemoteAiAnalysisProvider(client(engine), config(), promptBuilder)
        val result = provider.analyzeHealthData(request)

        assertEquals("# Reporte\nHola ChatGPT", result.markdownReport)
        assertTrue(result.reportId.isNotBlank())
        Instant.parse(result.timestampIso)

        assertEquals("Bearer gpt-key", authHeader)
        assertTrue(capturedBody.contains("gpt-4o-mini"))
        assertTrue(capturedBody.contains("Spanish"))
    }

    @Test
    fun analyzeThrowsWhenNotConfigured() {
        val engine = MockEngine { error("HTTP must not be called when unconfigured") }
        val provider = ChatGptRemoteAiAnalysisProvider(client(engine), config(apiKey = ""), promptBuilder)

        assertThrows(IllegalStateException::class.java) {
            runBlocking { provider.analyzeHealthData(request) }
        }
    }

    @Test
    fun analyzeThrowsWhenResponseHasNoChoices() {
        val engine = MockEngine {
            respond(
                content = ByteReadChannel("""{"choices":[]}"""),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        val provider = ChatGptRemoteAiAnalysisProvider(client(engine), config(), promptBuilder)

        assertThrows(IllegalStateException::class.java) {
            runBlocking { provider.analyzeHealthData(request) }
        }
    }

    @Test
    fun analyzeThrowsOnApiErrorAndParsesMessage() = runTest {
        val engine = MockEngine {
            respond(
                content = ByteReadChannel(
                    """{"error":{"message":"Incorrect API key provided","type":"invalid_request_error"}}"""
                ),
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        val provider = ChatGptRemoteAiAnalysisProvider(client(engine), config(), promptBuilder)

        val exception = assertThrows(IllegalStateException::class.java) {
            runBlocking { provider.analyzeHealthData(request) }
        }
        assertEquals("Incorrect API key provided", exception.message)
    }
}
