package com.ruizurraca.healthmanager.core.ai.cloud

import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import io.ktor.client.HttpClient
import java.time.Clock

class OpenAiProvider(
    client: HttpClient,
    keys: AiKeyProvider,
    clock: Clock,
) : ChatCompletionProvider(client, keys, clock) {
    override val id = AiProviderId.OPENAI

    override val model = AiModelsConfig.OPENAI

    override val url = "https://api.openai.com/v1/chat/completions"
}
