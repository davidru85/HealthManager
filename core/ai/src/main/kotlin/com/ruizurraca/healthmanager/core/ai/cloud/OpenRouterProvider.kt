package com.ruizurraca.healthmanager.core.ai.cloud

import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import io.ktor.client.HttpClient
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Clock

/**
 * OpenRouter passes the request to a company that runs the model. Every request demands one that collects no
 * data and keeps none (ADR-040); when there is none, OpenRouter refuses and the report fails.
 */
class OpenRouterProvider(
    client: HttpClient,
    keys: AiKeyProvider,
    clock: Clock,
) : ChatCompletionProvider(client, keys, clock) {
    override val id = AiProviderId.OPENROUTER

    override val model = AiModelsConfig.OPENROUTER

    override val url = "https://openrouter.ai/api/v1/chat/completions"

    override val routing =
        buildJsonObject {
            put("data_collection", "deny")
            put("zdr", true)
            // Only a host that honours the JSON schema and the reasoning effort.
            put("require_parameters", true)
        }

    /** The default, "high", can outlast the request's timeout. */
    override val reasoning = buildJsonObject { put("effort", "low") }
}
