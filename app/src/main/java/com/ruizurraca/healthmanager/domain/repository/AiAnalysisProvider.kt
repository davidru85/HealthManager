package com.ruizurraca.healthmanager.domain.repository

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse

interface AiAnalysisProvider {
    val id: String
    val displayName: String

    suspend fun analyzeHealthData(request: AiAnalysisRequest): AiAnalysisResponse
}
