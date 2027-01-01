package com.ruizurraca.healthmanager.core.ai.cloud

import com.ruizurraca.healthmanager.core.ai.answer.AiAnswerSchema
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import java.time.Clock

@Serializable
private data class GeminiPart(
    val text: String = "",
)

@Serializable
private data class GeminiContent(
    val parts: List<GeminiPart> = emptyList(),
)

@Serializable
private data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig,
)

@Serializable
private data class GeminiGenerationConfig(
    val responseMimeType: String,
    val responseJsonSchema: JsonObject,
)

@Serializable
private data class GeminiCandidate(
    val content: GeminiContent = GeminiContent(),
)

@Serializable
private data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
)

class GeminiProvider(
    client: HttpClient,
    keys: AiKeyProvider,
    clock: Clock,
) : CloudProvider(client, keys, clock) {
    override val id = AiProviderId.GEMINI

    override val model = AiModelsConfig.GEMINI

    override val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"

    // The key goes in a header: a query parameter would end up in proxy and server logs.
    override fun HttpRequestBuilder.authorizedBody(
        key: String,
        prompt: String,
    ): String {
        header("x-goog-api-key", key)
        val config = GeminiGenerationConfig("application/json", AiAnswerSchema.of(strict = false))
        return aiJson.encodeToString(GeminiRequest(listOf(GeminiContent(listOf(GeminiPart(prompt)))), config))
    }

    override fun textOf(body: String): String =
        aiJson
            .decodeFromString<GeminiResponse>(body)
            .candidates
            .firstOrNull()
            ?.content
            ?.parts
            .orEmpty()
            .joinToString("") { it.text }
}
