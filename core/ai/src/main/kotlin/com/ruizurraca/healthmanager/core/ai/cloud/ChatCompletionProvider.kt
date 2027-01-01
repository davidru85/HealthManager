package com.ruizurraca.healthmanager.core.ai.cloud

import com.ruizurraca.healthmanager.core.ai.answer.AiAnswerSchema
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.time.Clock

/** The chat completions shape OpenAI and OpenRouter share. */
abstract class ChatCompletionProvider(
    client: HttpClient,
    keys: AiKeyProvider,
    clock: Clock,
) : CloudProvider(client, keys, clock) {
    /** OpenRouter's rules for choosing who runs the model; null sends none. */
    protected open val routing: JsonObject? = null

    /** How much the model thinks before answering; null leaves its default. */
    protected open val reasoning: JsonObject? = null

    override fun HttpRequestBuilder.authorizedBody(
        key: String,
        prompt: String,
    ): String {
        bearerAuth(key)
        val messages = listOf(ChatMessage("user", prompt))
        return aiJson.encodeToString(ChatRequest(model, messages, responseFormat(), routing, reasoning))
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
