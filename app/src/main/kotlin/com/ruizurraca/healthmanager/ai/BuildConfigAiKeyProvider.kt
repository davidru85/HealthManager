package com.ruizurraca.healthmanager.ai

import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId

/**
 * The keys built into the app while its only user is the owner (ADR-038). OpenRouter has none because it is
 * not wired: a key that nothing uses does not belong in the artifact.
 */
class BuildConfigAiKeyProvider(
    private val gemini: String,
    private val openAi: String,
) : AiKeyProvider {
    override fun key(provider: AiProviderId): String? =
        when (provider) {
            AiProviderId.GEMINI -> gemini
            AiProviderId.OPENAI -> openAi
            AiProviderId.ON_DEVICE, AiProviderId.OPENROUTER -> null
        }?.takeIf { it.isNotBlank() }
}
