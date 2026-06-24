package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import kotlinx.serialization.json.Json
import javax.inject.Inject

/**
 * Builds the analysis prompt shared by every real [AiAnalysisProvider] implementation
 * (on-device and remote), so both produce reports with the same structure and tone.
 */
class HealthAnalysisPromptBuilder @Inject constructor(
    private val json: Json
) {
    fun build(request: AiAnalysisRequest): String {
        val payload = json.encodeToString(AiAnalysisRequest.serializer(), request)
        return when {
            request.activityId != null -> AiPrompts.activityAnalysis(payload)
            request.category != null -> AiPrompts.categoryAnalysis(request.category, payload)
            else -> AiPrompts.dashboardAnalysis(payload)
        }
    }
}
