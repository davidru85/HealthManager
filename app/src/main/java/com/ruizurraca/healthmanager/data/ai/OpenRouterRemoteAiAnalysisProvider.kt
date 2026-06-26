package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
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
 * Remote [RemoteAiProvider] backed by OpenRouter, the second link in the fallback chain.
 *
 * OpenRouter exposes an OpenAI-compatible Chat Completions API (Bearer auth), which lets a
 * single schema target many underlying models — including free ones for pre-production
 * testing. The API key comes from [AiProviderConfig] (sourced from BuildConfig), and the
 * shared [HealthAnalysisPromptBuilder] keeps the report consistent with the other providers.
 */
@Singleton
class OpenRouterRemoteAiAnalysisProvider @Inject constructor(
    private val httpClient: HttpClient,
    @OpenRouterConfig private val config: AiProviderConfig,
    private val promptBuilder: HealthAnalysisPromptBuilder
) : RemoteAiProvider {

    override val id: String = "openrouter_remote_ai_provider"
    override val displayName: String = "OpenRouter"

    override suspend fun isAvailable(): Boolean = config.isConfigured

    override suspend fun analyzeHealthData(
        request: AiAnalysisRequest,
        aiChoice: AiChoice?
    ): AiAnalysisResponse {
        check(config.isConfigured) {
            "Remote AI provider is not configured. Set OPENROUTER_API_KEY (local.properties) and the model/baseUrl."
        }

        val prompt = promptBuilder.build(request)
        val httpResponse = httpClient.post(config.baseUrl) {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer ${config.apiKey}")
            // Optional OpenRouter attribution headers.
            header("X-Title", "HealthManager")
            setBody(
                ChatCompletionRequest(
                    model = config.model,
                    // OpenRouter routes through this list in order, skipping models whose
                    // upstream is unavailable/rate-limited. Capped at 3 (OpenRouter limit)
                    // and deduped so config.model stays the primary.
                    models = (listOf(config.model) + FALLBACK_MODELS).distinct().take(3),
                    messages = listOf(ChatMessage(role = "user", content = prompt))
                )
            )
        }

        if (!httpResponse.status.isSuccess()) {
            val errorBody = runCatching { httpResponse.bodyAsText() }.getOrElse { "" }
            val parsedMessage = runCatching {
                jsonParser.decodeFromString<OpenRouterErrorResponse>(errorBody)
                    .error?.message
            }.getOrNull()
            val finalMsg = parsedMessage ?: "HTTP ${httpResponse.status.value}"
            throw IllegalStateException(finalMsg)
        }

        val response: ChatCompletionResponse = httpResponse.body()

        val markdown = response.choices
            .firstOrNull()
            ?.message
            ?.content
            .orEmpty()

        check(markdown.isNotBlank()) { "OpenRouter returned an empty response." }

        return AiAnalysisResponse(
            reportId = UUID.randomUUID().toString(),
            timestampIso = Instant.now().toString(),
            markdownReport = markdown
        )
    }

    private companion object {
        val jsonParser = Json { ignoreUnknownKeys = true }

        // Server-side fallbacks tried (in order) when the primary model's upstream is
        // throttled/unavailable. Combined with the primary and capped at 3 by OpenRouter.
        // Kept to currently-reliable free models; adjust as availability changes.
        val FALLBACK_MODELS = listOf(
            "z-ai/glm-4.5-air:free",
            "nvidia/nemotron-3-super-120b-a12b:free"
        )
    }
}

@Serializable
private data class OpenRouterErrorResponse(
    val error: OpenRouterErrorDetails? = null
)

@Serializable
private data class OpenRouterErrorDetails(
    val message: String? = null
)

@Serializable
private data class ChatCompletionRequest(
    val model: String,
    val models: List<String>? = null,
    val messages: List<ChatMessage>
)

@Serializable
private data class ChatMessage(
    val role: String,
    val content: String
)

@Serializable
private data class ChatCompletionResponse(
    val choices: List<ChatChoice> = emptyList()
)

@Serializable
private data class ChatChoice(
    val message: ChatMessage? = null
)
