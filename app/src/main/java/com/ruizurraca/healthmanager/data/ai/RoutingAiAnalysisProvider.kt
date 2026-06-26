package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.AiChoice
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

    override suspend fun isAvailable(): Boolean {
        return localProvider.isAvailable() || remoteProviders.any { it.isAvailable() }
    }

    override suspend fun analyzeHealthData(
        request: AiAnalysisRequest,
        aiChoice: AiChoice?
    ): AiAnalysisResponse {
        return if (aiChoice != null) {
            analyzeWithChoice(request, aiChoice)
        } else {
            analyzeWithFallback(request)
        }
    }

    private suspend fun analyzeWithChoice(
        request: AiAnalysisRequest,
        aiChoice: AiChoice
    ): AiAnalysisResponse {
        val targetId = when (aiChoice) {
            AiChoice.LOCAL -> localProvider.id
            AiChoice.GEMINI_REMOTE -> "gemini_remote_ai_provider"
            AiChoice.CHATGPT_REMOTE -> "chatgpt_remote_ai_provider"
            AiChoice.OPENROUTER_REMOTE -> "openrouter_remote_ai_provider"
        }

        return if (targetId == localProvider.id) {
            executeLocal(request, aiChoice)
        } else {
            executeRemote(request, targetId, aiChoice)
        }
    }

    private suspend fun executeLocal(
        request: AiAnalysisRequest,
        aiChoice: AiChoice
    ): AiAnalysisResponse {
        _events.emit(AiRoutingEvent.Attempt(localProvider.id, localProvider.displayName))
        try {
            val result = localProvider.analyzeHealthData(request, aiChoice)
            _events.emit(AiRoutingEvent.Success(localProvider.id, localProvider.displayName))
            return result
        } catch (error: Throwable) {
            _events.emit(AiRoutingEvent.Failure(localProvider.id, localProvider.displayName, error.message ?: error.toString()))
            throw error
        }
    }

    private suspend fun executeRemote(
        request: AiAnalysisRequest,
        targetId: String,
        aiChoice: AiChoice
    ): AiAnalysisResponse {
        val remote = remoteProviders.firstOrNull { it.id == targetId }
            ?: throw IllegalArgumentException("Requested provider $targetId is not available.")
        _events.emit(AiRoutingEvent.Attempt(remote.id, remote.displayName))
        try {
            val result = remote.analyzeHealthData(request, aiChoice)
            _events.emit(AiRoutingEvent.Success(remote.id, remote.displayName))
            return result
        } catch (error: Throwable) {
            _events.emit(AiRoutingEvent.Failure(remote.id, remote.displayName, error.message ?: error.toString()))
            throw error
        }
    }

    private suspend fun analyzeWithFallback(
        request: AiAnalysisRequest
    ): AiAnalysisResponse {
        val tryLocal = localProvider.isAvailable()

        if (tryLocal) {
            _events.emit(AiRoutingEvent.Attempt(localProvider.id, localProvider.displayName))
            try {
                val result = localProvider.analyzeHealthData(request)
                _events.emit(AiRoutingEvent.Success(localProvider.id, localProvider.displayName))
                return result
            } catch (error: Throwable) {
                _events.emit(AiRoutingEvent.Failure(localProvider.id, localProvider.displayName, error.message ?: error.toString()))
            }
        }

        var lastError: Throwable? = null
        for (remote in remoteProviders) {
            if (!remote.isAvailable()) continue
            _events.emit(AiRoutingEvent.Attempt(remote.id, remote.displayName))
            try {
                val result = remote.analyzeHealthData(request)
                _events.emit(AiRoutingEvent.Success(remote.id, remote.displayName))
                return result
            } catch (error: Throwable) {
                lastError = error
                _events.emit(AiRoutingEvent.Failure(remote.id, remote.displayName, error.message ?: error.toString()))
            }
        }

        throw lastError
            ?: IllegalStateException("No AI provider was able to produce a report.")
    }
}
