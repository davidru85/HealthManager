package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.AiRoutingEvent
import com.ruizurraca.healthmanager.domain.repository.LocalAiProvider
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Adaptive [AiAnalysisProvider] used by the app: it prefers the on-device provider when
 * the device supports it, then falls back through an ordered chain of remote providers,
 * trying the next one whenever the previous fails. The first success wins.
 *
 * It depends only on the [LocalAiProvider] and [RemoteAiProvider] contracts, so the set
 * of remote engines (and their priority) is controlled entirely by DI: adding a second
 * vendor is just another entry in the injected [remoteProviders] list — this class does
 * not change.
 */
@Singleton
class RoutingAiAnalysisProvider @Inject constructor(
    private val localProvider: LocalAiProvider,
    private val remoteProviders: List<@JvmSuppressWildcards RemoteAiProvider>
) : AiAnalysisProvider {

    override val id: String = "routing_ai_provider"
    override val displayName: String = "Adaptive AI (on-device with remote fallback chain)"

    private val _events = MutableSharedFlow<AiRoutingEvent>(extraBufferCapacity = 64)
    override val events: Flow<AiRoutingEvent> = _events.asSharedFlow()

    override suspend fun analyzeHealthData(request: AiAnalysisRequest): AiAnalysisResponse {
        if (localProvider.isAvailable()) {
            _events.emit(AiRoutingEvent.Attempt(localProvider.id, localProvider.displayName))
            runCatching { localProvider.analyzeHealthData(request) }
                .onSuccess {
                    _events.emit(AiRoutingEvent.Success(localProvider.id, localProvider.displayName))
                    return it
                }
                .onFailure { error ->
                    _events.emit(AiRoutingEvent.Failure(localProvider.id, localProvider.displayName, error.message ?: error.toString()))
                }
        }

        var lastError: Throwable? = null
        for (remote in remoteProviders) {
            _events.emit(AiRoutingEvent.Attempt(remote.id, remote.displayName))
            runCatching { remote.analyzeHealthData(request) }
                .onSuccess {
                    _events.emit(AiRoutingEvent.Success(remote.id, remote.displayName))
                    return it
                }
                .onFailure { error ->
                    lastError = error
                    _events.emit(AiRoutingEvent.Failure(remote.id, remote.displayName, error.message ?: error.toString()))
                }
        }

        throw lastError
            ?: IllegalStateException("No AI provider was able to produce a report.")
    }
}
