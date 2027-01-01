package com.ruizurraca.healthmanager.core.ai.cloud

import com.ruizurraca.healthmanager.core.ai.answer.AiAnswerSchema
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.time.Clock

class OpenAiProvider(
    client: HttpClient,
    keys: AiKeyProvider,
    clock: Clock,
) : CloudProvider(client, keys, clock) {
    override val id = AiProviderId.OPENAI

    override val model = AiModelsConfig.OPENAI

    override val url = "https://api.openai.com/v1/chat/completions"

    override fun HttpRequestBuilder.authorizedBody(
        key: String,
        prompt: String,
    ): String {
        bearerAuth(key)
        return aiJson.encodeToString(ChatRequest(model, listOf(ChatMessage("user", prompt)), responseFormat()))
    }

    override fun textOf(body: String): String =
        aiJson
            .decodeFromString<ChatResponse>(body)
            .choices
            .firstOrNull()
            ?.message
            ?.content
            .orEmpty()

    private fun responseFormat() =
        buildJsonObject {
            put("type", "json_schema")
            putJsonObject("json_schema") {
                put("name", "health_report")
                put("strict", true)
                put("schema", AiAnswerSchema.of(strict = true))
            }
        }
}
