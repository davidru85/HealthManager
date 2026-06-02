package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * HTTP-based [RemoteAiProvider] template for a future real cloud provider.
 *
 * Not bound in this approach (the remote slot currently resolves to a mock). It is kept
 * vendor-neutral: everything provider-specific is isolated in the three private seams
 * ([applyAuth], [buildRequestBody], [extractMarkdown]) and in [AiProviderConfig], so
 * adopting Anthropic, OpenAI or Gemini only touches those points plus the DI binding.
 *
 * The DTOs below use an OpenAI-style chat schema as a neutral default.
 */
@Singleton
class HttpRemoteAiAnalysisProvider @Inject constructor(
    private val httpClient: HttpClient,
    private val config: AiProviderConfig,
    private val promptBuilder: HealthAnalysisPromptBuilder
) : RemoteAiProvider {

    override val id: String = "http_remote_ai_provider"
    override val displayName: String = "Remote AI Provider"

    override suspend fun analyzeHealthData(request: AiAnalysisRequest): AiAnalysisResponse {
        check(config.isConfigured) {
            "Remote AI provider is not configured. Set baseUrl, model and apiKey in AiProviderConfig."
        }

        val prompt = promptBuilder.build(request)
        val response: GenericChatResponse = httpClient.post(config.baseUrl) {
            contentType(ContentType.Application.Json)
            applyAuth()
            setBody(buildRequestBody(prompt))
        }.body()

        return AiAnalysisResponse(
            reportId = UUID.randomUUID().toString(),
            timestampIso = Instant.now().toString(),
            markdownReport = extractMarkdown(response)
        )
    }

    // --- Vendor-specific seams: adapt these when the concrete provider is chosen ---

    // TODO(provider): Anthropic uses `x-api-key` + `anthropic-version`; OpenAI uses
    // `Authorization: Bearer`; Gemini passes the key as a `?key=` query parameter.
    private fun HttpRequestBuilder.applyAuth() {
        header(HttpHeaders.Authorization, "Bearer ${config.apiKey}")
    }

    // TODO(provider): map the prompt to the chosen vendor's request schema.
    private fun buildRequestBody(prompt: String): GenericChatRequest =
        GenericChatRequest(
            model = config.model,
            messages = listOf(GenericMessage(role = "user", content = prompt))
        )

    // TODO(provider): extract the assistant text from the chosen vendor's response schema.
    private fun extractMarkdown(response: GenericChatResponse): String =
        response.choices.firstOrNull()?.message?.content.orEmpty()
}

@Serializable
private data class GenericChatRequest(
    val model: String,
    val messages: List<GenericMessage>
)

@Serializable
private data class GenericMessage(
    val role: String,
    val content: String
)

@Serializable
private data class GenericChatResponse(
    val choices: List<GenericChoice> = emptyList()
)

@Serializable
private data class GenericChoice(
    val message: GenericMessage
)
