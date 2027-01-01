package com.ruizurraca.healthmanager.ai

import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId

/**
 * The keys built into the app while its only user is the owner (ADR-038).
 */
class BuildConfigAiKeyProvider(
    private val gemini: String,
    private val openAi: String,
    private val openRouter: String,
) : AiKeyProvider {
    override fun key(provider: AiProviderId): String? =
        when (provider) {
            AiProviderId.GEMINI -> gemini
            AiProviderId.OPENAI -> openAi
            AiProviderId.OPENROUTER -> openRouter
            AiProviderId.ON_DEVICE -> null
        }?.takeIf { it.isNotBlank() }
}
