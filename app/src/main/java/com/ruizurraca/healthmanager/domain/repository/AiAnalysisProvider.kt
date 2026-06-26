package com.ruizurraca.healthmanager.domain.repository

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

enum class AiChoice {
    LOCAL,
    GEMINI_REMOTE,
    CHATGPT_REMOTE,
    OPENROUTER_REMOTE
}

sealed interface AiRoutingEvent {
    data class Attempt(val providerId: String, val displayName: String) : AiRoutingEvent
    data class Success(val providerId: String, val displayName: String) : AiRoutingEvent
    data class Failure(val providerId: String, val displayName: String, val errorMessage: String) : AiRoutingEvent
}

interface AiAnalysisProvider {
    val id: String
    val displayName: String
    val events: Flow<AiRoutingEvent> get() = emptyFlow()

    suspend fun isAvailable(): Boolean

    suspend fun analyzeHealthData(
        request: AiAnalysisRequest,
        aiChoice: AiChoice? = null
    ): AiAnalysisResponse
}
