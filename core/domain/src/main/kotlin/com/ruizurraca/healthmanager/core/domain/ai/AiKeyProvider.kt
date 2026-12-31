package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.ai.AiProviderId

/** The API key of a cloud provider, or null when none is configured. */
fun interface AiKeyProvider {
    fun key(provider: AiProviderId): String?
}
