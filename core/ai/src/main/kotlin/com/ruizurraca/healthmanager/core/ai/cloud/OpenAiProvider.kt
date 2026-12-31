package com.ruizurraca.healthmanager.core.ai.cloud

import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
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
        return aiJson.encodeToString(ChatRequest(model, listOf(ChatMessage("user", prompt))))
    }

    override fun textOf(body: String): String =
        aiJson
            .decodeFromString<ChatResponse>(body)
            .choices
            .firstOrNull()
            ?.message
            ?.content
            .orEmpty()
}
