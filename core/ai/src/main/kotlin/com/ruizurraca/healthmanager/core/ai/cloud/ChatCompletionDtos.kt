package com.ruizurraca.healthmanager.core.ai.cloud

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

internal val aiJson = Json { ignoreUnknownKeys = true }

@Serializable
internal data class ChatMessage(
    val role: String = "",
    val content: String? = null,
)

@Serializable
internal data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    @SerialName("response_format") val responseFormat: JsonObject,
    val provider: JsonObject? = null,
    val reasoning: JsonObject? = null,
)

@Serializable
internal data class ChatChoice(
    val message: ChatMessage = ChatMessage(),
)

@Serializable
internal data class ChatResponse(
    val choices: List<ChatChoice> = emptyList(),
)
