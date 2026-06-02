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
    fun buildIncludesSpanishInstructionAndSerializedPayload() {
        val request = AiAnalysisRequest(
            userId = "user_42",
            syncRange = AiSyncRange("2026-04-01T00:00:00Z", "2026-05-01T00:00:00Z"),
            metrics = AiMetrics(steps = listOf(AiStepRecord("2026-04-10", 9000)))
        )

        val prompt = builder.build(request)

        assertTrue(prompt.contains("Spanish"))
        assertTrue(prompt.contains("Markdown"))
        assertTrue(prompt.contains("user_42"))
        assertTrue(prompt.contains("\"totalCount\":9000"))
    }
}
