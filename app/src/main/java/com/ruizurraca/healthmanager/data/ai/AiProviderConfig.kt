package com.ruizurraca.healthmanager.data.ai

/**
 * Configuration for the remote AI provider.
 *
 * Holds the endpoint, model id and api key; the request/response mapping lives in the
 * concrete [com.ruizurraca.healthmanager.data.ai.GeminiRemoteAiAnalysisProvider]. Kept as
 * a small data class so swapping vendors only touches the provider and this config's values.
 */
data class AiProviderConfig(
    val baseUrl: String,
    val model: String,
    val apiKey: String
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && model.isNotBlank() && apiKey.isNotBlank()
}
