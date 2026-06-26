package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remote [RemoteAiProvider] backed by the Google Gemini API (Google AI Studio).
 *
 * Gemini is the remote slot for now because it offers a free tier for pre-production
 * testing. The API key is supplied via [AiProviderConfig] (sourced from BuildConfig)
 * and passed as the `key` query parameter, as Gemini's `generateContent` endpoint
 * expects. The shared [HealthAnalysisPromptBuilder] keeps report tone/structure aligned
 * with the on-device provider.
 */
@Singleton
class GeminiRemoteAiAnalysisProvider @Inject constructor(
    private val httpClient: HttpClient,
    @GeminiConfig private val config: AiProviderConfig,
    private val promptBuilder: HealthAnalysisPromptBuilder
) : RemoteAiProvider {

    override val id: String = "gemini_remote_ai_provider"
    override val displayName: String = "Google Gemini"

    override suspend fun isAvailable(): Boolean = config.isConfigured

    override suspend fun analyzeHealthData(
        request: AiAnalysisRequest,
        aiChoice: AiChoice?
    ): AiAnalysisResponse {
        check(config.isConfigured) {
            "Remote AI provider is not configured. Set GEMINI_API_KEY (local.properties) and the model/baseUrl."
        }

        val prompt = promptBuilder.build(request)
        val httpResponse = httpClient.post("${config.baseUrl}/${config.model}:generateContent") {
            contentType(ContentType.Application.Json)
            parameter("key", config.apiKey)
            setBody(
                GeminiRequest(
                    contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                    generationConfig = GeminiGenerationConfig(
                        temperature = TEMPERATURE,
                        maxOutputTokens = MAX_OUTPUT_TOKENS,
                        // gemini-2.5-flash enables "thinking" by default and counts those
                        // tokens against maxOutputTokens. Without this, thinking eats the
                        // budget and the visible report is truncated (finishReason=MAX_TOKENS).
                        // Disable thinking for this structured report task.
                        thinkingConfig = GeminiThinkingConfig(thinkingBudget = 0)
                    )
                )
            )
        }

        if (!httpResponse.status.isSuccess()) {
            val errorBody = runCatching { httpResponse.bodyAsText() }.getOrElse { "" }
            val parsedMessage = runCatching {
                jsonParser.decodeFromString<GeminiErrorResponse>(errorBody)
                    .error?.message
            }.getOrNull()
            val finalMsg = parsedMessage ?: "HTTP ${httpResponse.status.value}"
            throw IllegalStateException(finalMsg)
        }

        val response: GeminiResponse = httpResponse.body()

        val markdown = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.joinToString(separator = "") { it.text }
            .orEmpty()

        check(markdown.isNotBlank()) { "Gemini returned an empty response." }

        return AiAnalysisResponse(
            reportId = UUID.randomUUID().toString(),
            timestampIso = Instant.now().toString(),
            markdownReport = markdown
        )
    }

    private companion object {
        const val TEMPERATURE = 0.2
        const val MAX_OUTPUT_TOKENS = 4096
        val jsonParser = Json { ignoreUnknownKeys = true }
    }
}

@Serializable
private data class GeminiErrorResponse(
    val error: GeminiErrorDetails? = null
)

@Serializable
private data class GeminiErrorDetails(
    val message: String? = null
)

@Serializable
private data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null
)

@Serializable
private data class GeminiContent(
    val parts: List<GeminiPart>
)

@Serializable
private data class GeminiPart(
    val text: String
)

@Serializable
private data class GeminiGenerationConfig(
    val temperature: Double,
    val maxOutputTokens: Int,
    val thinkingConfig: GeminiThinkingConfig? = null
)

@Serializable
private data class GeminiThinkingConfig(
    val thinkingBudget: Int
)

@Serializable
private data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList()
)

@Serializable
private data class GeminiCandidate(
    val content: GeminiContent? = null
)
