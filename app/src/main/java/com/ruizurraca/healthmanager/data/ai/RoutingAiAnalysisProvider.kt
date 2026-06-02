package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.LocalAiProvider
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Adaptive [AiAnalysisProvider] used by the app: it prefers the on-device provider when
 * the device supports it and falls back to the remote provider otherwise, or when
 * on-device inference fails at runtime.
 *
 * It depends only on the [LocalAiProvider] and [RemoteAiProvider] contracts, so the
 * concrete engines (AICore on-device, mock/real remote) can change via DI bindings
 * without touching this class.
 */
@Singleton
class RoutingAiAnalysisProvider @Inject constructor(
    private val localProvider: LocalAiProvider,
    private val remoteProvider: RemoteAiProvider
) : AiAnalysisProvider {

    override val id: String = "routing_ai_provider"
    override val displayName: String = "Adaptive AI (on-device with remote fallback)"

    override suspend fun analyzeHealthData(request: AiAnalysisRequest): AiAnalysisResponse {
        if (localProvider.isAvailable()) {
            runCatching { localProvider.analyzeHealthData(request) }
                .onSuccess { return it }
        }
        return remoteProvider.analyzeHealthData(request)
    }
}
