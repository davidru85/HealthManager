package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import kotlinx.coroutines.delay
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mock [RemoteAiProvider] used as the remote slot in the first approach: it simulates
 * network latency and returns hardcoded Markdown reports, so the full flow works
 * end-to-end without a real cloud provider. Replace its binding with a real
 * [HttpRemoteAiAnalysisProvider]-based implementation when a vendor is chosen.
 */
@Singleton
class MockRemoteAiAnalysisProvider @Inject constructor() : RemoteAiProvider {
    override val id: String = "mock_remote_ai_provider"
    override val displayName: String = "Mock Remote AI Provider"

    override suspend fun analyzeHealthData(request: AiAnalysisRequest): AiAnalysisResponse {
        // Simulate network latency (1.5 seconds)
        delay(1500)

        // Determine request type based on payload
        val metrics = request.metrics
        val category = when {
            metrics.steps.isNotEmpty() && metrics.weight.isEmpty() && metrics.sleep.isEmpty() && metrics.heartRateSummary.isEmpty() && metrics.calories.isEmpty() && metrics.activities.isEmpty() -> "steps"
            metrics.weight.isNotEmpty() && metrics.steps.isEmpty() && metrics.sleep.isEmpty() && metrics.heartRateSummary.isEmpty() && metrics.calories.isEmpty() && metrics.activities.isEmpty() -> "weight"
            metrics.sleep.isNotEmpty() && metrics.steps.isEmpty() && metrics.weight.isEmpty() && metrics.heartRateSummary.isEmpty() && metrics.calories.isEmpty() && metrics.activities.isEmpty() -> "sleep"
            metrics.heartRateSummary.isNotEmpty() && metrics.steps.isEmpty() && metrics.weight.isEmpty() && metrics.sleep.isEmpty() && metrics.calories.isEmpty() && metrics.activities.isEmpty() -> "heart_rate"
            metrics.calories.isNotEmpty() && metrics.steps.isEmpty() && metrics.weight.isEmpty() && metrics.sleep.isEmpty() && metrics.heartRateSummary.isEmpty() && metrics.activities.isEmpty() -> "calories"
            metrics.activities.isNotEmpty() && metrics.steps.isEmpty() && metrics.weight.isEmpty() && metrics.sleep.isEmpty() && metrics.heartRateSummary.isEmpty() && metrics.calories.isEmpty() -> "activity"
            else -> null // General Dashboard Analysis
        }

        val markdown = if (category != null) {
            AiPrompts.MockReports.category(category)
        } else {
            AiPrompts.MockReports.general(
                startDate = request.syncRange.startIso.substring(0, 10),
                endDate = request.syncRange.endIso.substring(0, 10)
            )
        }

        return AiAnalysisResponse(
            reportId = UUID.randomUUID().toString(),
            timestampIso = Instant.now().toString(),
            markdownReport = markdown
        )
    }
}
