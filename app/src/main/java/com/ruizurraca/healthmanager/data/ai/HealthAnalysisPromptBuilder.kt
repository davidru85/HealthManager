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
        return """
            You are a health and wellness analyst for a personal Health Connect app.
            Analyze the user's aggregated health metrics provided as JSON below and
            produce a concise, encouraging report.

            Output requirements:
            - Write the report in Spanish (Spain).
            - Use GitHub-flavored Markdown: headings (#, ##, ###), bullet points and
              "---" dividers. You may add one "> [!TIP]" callout for the weekly focus.
            - Structure: an executive summary, one section per available metric with
              concrete findings, and an actionable plan.
            - Base every statement strictly on the provided data; never invent values.
            - End with a short disclaimer that this is not medical advice.

            Health data (JSON):
            $payload
        """.trimIndent()
    }
}
