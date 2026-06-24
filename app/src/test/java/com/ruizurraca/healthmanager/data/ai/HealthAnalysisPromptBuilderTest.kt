package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiMetrics
import com.ruizurraca.healthmanager.domain.model.AiStepRecord
import com.ruizurraca.healthmanager.domain.model.AiSyncRange
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthAnalysisPromptBuilderTest {

    private val builder = HealthAnalysisPromptBuilder(Json { encodeDefaults = true })

    @Test
    fun buildSelectsDashboardPromptByDefault() {
        val request = AiAnalysisRequest(
            userId = "user_42",
            syncRange = AiSyncRange("2026-04-01T00:00:00Z", "2026-05-01T00:00:00Z"),
            metrics = AiMetrics(steps = listOf(AiStepRecord("2026-04-10", 9000))),
            category = null,
            activityId = null,
            language = "Spanish (Spain)"
        )

        val prompt = builder.build(request)

        assertTrue(prompt.contains("Spanish (Spain)"))
        assertTrue(prompt.contains("Executive Summary"))
        assertTrue(prompt.contains("Cross-Metric Insights"))
        assertTrue(prompt.contains("user_42"))
        assertTrue(prompt.contains("\"totalCount\":9000"))
    }

    @Test
    fun buildSelectsCategoryPromptWhenCategorySet() {
        val request = AiAnalysisRequest(
            userId = "user_42",
            syncRange = AiSyncRange("2026-04-01T00:00:00Z", "2026-05-01T00:00:00Z"),
            metrics = AiMetrics(steps = listOf(AiStepRecord("2026-04-10", 9000))),
            category = "steps",
            activityId = null,
            language = "French (France)"
        )

        val prompt = builder.build(request)

        assertTrue(prompt.contains("French (France)"))
        assertTrue(prompt.contains("steps"))
        assertTrue(prompt.contains("Trend Summary"))
        assertTrue(prompt.contains("user_42"))
        assertTrue(prompt.contains("\"totalCount\":9000"))
    }

    @Test
    fun buildSelectsActivityPromptWhenActivityIdSet() {
        val request = AiAnalysisRequest(
            userId = "user_42",
            syncRange = AiSyncRange("2026-04-01T00:00:00Z", "2026-05-01T00:00:00Z"),
            metrics = AiMetrics(),
            category = "activity",
            activityId = "run_session_99",
            language = "German (Germany)"
        )

        val prompt = builder.build(request)

        assertTrue(prompt.contains("German (Germany)"))
        assertTrue(prompt.contains("Workout Summary"))
        assertTrue(prompt.contains("user_42"))
    }
}
