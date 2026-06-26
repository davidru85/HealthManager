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
 * Remote [RemoteAiProvider] backed by the OpenAI ChatGPT API.
 *
 * The API key comes from [AiProviderConfig] (sourced from BuildConfig qualified with
 * [ChatGptConfig]), and the shared [HealthAnalysisPromptBuilder] keeps the report consistent.
 */
@Singleton
class ChatGptRemoteAiAnalysisProvider @Inject constructor(
    private val httpClient: HttpClient,
    @ChatGptConfig private val config: AiProviderConfig,
    private val promptBuilder: HealthAnalysisPromptBuilder
) : RemoteAiProvider {

    override val id: String = "chatgpt_remote_ai_provider"
    override val displayName: String = "ChatGPT"

    override suspend fun isAvailable(): Boolean = config.isConfigured

    override suspend fun analyzeHealthData(
        request: AiAnalysisRequest,
        aiChoice: AiChoice?
    ): AiAnalysisResponse {
        check(config.isConfigured) {
            "Remote AI provider is not configured. Set CHATGPT_API_KEY (local.properties) and the model/baseUrl."
        }

        val prompt = promptBuilder.build(request)
        val httpResponse = httpClient.post(config.baseUrl) {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer ${config.apiKey}")
            setBody(
                ChatGptChatCompletionRequest(
                    model = config.model,
                    messages = listOf(ChatGptChatMessage(role = "user", content = prompt))
                )
            )
        }

        if (!httpResponse.status.isSuccess()) {
            val errorBody = runCatching { httpResponse.bodyAsText() }.getOrElse { "" }
            val parsedMessage = runCatching {
                jsonParser.decodeFromString<ChatGptErrorResponse>(errorBody)
                    .error?.message
            }.getOrNull()
            val finalMsg = parsedMessage ?: "HTTP ${httpResponse.status.value}"
            throw IllegalStateException(finalMsg)
        }

        val response: ChatGptChatCompletionResponse = httpResponse.body()

        val markdown = response.choices
            .firstOrNull()
            ?.message
            ?.content
            .orEmpty()

        check(markdown.isNotBlank()) { "ChatGPT returned an empty response." }

        return AiAnalysisResponse(
            reportId = UUID.randomUUID().toString(),
            timestampIso = Instant.now().toString(),
            markdownReport = markdown
        )
    }

    private companion object {
        val jsonParser = Json { ignoreUnknownKeys = true }
    }
}

@Serializable
private data class ChatGptErrorResponse(
    val error: ChatGptErrorDetails? = null
)

@Serializable
private data class ChatGptErrorDetails(
    val message: String? = null
)

@Serializable
private data class ChatGptChatCompletionRequest(
    val model: String,
    val messages: List<ChatGptChatMessage>
)

@Serializable
private data class ChatGptChatMessage(
    val role: String,
    val content: String
)

@Serializable
private data class ChatGptChatCompletionResponse(
    val choices: List<ChatGptChatChoice> = emptyList()
)

@Serializable
private data class ChatGptChatChoice(
    val message: ChatGptChatMessage? = null
)
