package com.ruizurraca.healthmanager.data.ai

/**
 * Vendor-neutral configuration for the remote AI provider.
 *
 * The concrete vendor (Anthropic, OpenAI, Gemini, ...) is intentionally left open:
 * only the endpoint, model id and api key change here, while the request/response
 * mapping lives in [RemoteAiAnalysisProvider].
 */
data class AiProviderConfig(
    val baseUrl: String,
    val model: String,
    val apiKey: String
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && model.isNotBlank() && apiKey.isNotBlank()
}
