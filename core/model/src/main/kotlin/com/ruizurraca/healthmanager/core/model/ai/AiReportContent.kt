package com.ruizurraca.healthmanager.core.model.ai

enum class AiTopic { STEPS, CALORIES, SLEEP, STAGES, HEART_RATE, EXERCISE, WEIGHT, ROUTINE, CONNECTION }

enum class AiComparison { HIGHER, SAME, LOWER, UNKNOWN }

enum class AiTone { POSITIVE, NEUTRAL, IMPROVE }

data class AiFinding(
    val topic: AiTopic,
    val title: String,
    val text: String,
    val versusUsual: AiComparison,
    val tone: AiTone,
)

data class AiAction(
    val title: String,
    val detail: String,
)

/** What the model wrote, in the reader's language. The figures shown with it come from [AiReport.facts]. */
data class AiReportContent(
    val headline: String,
    val summary: String,
    val findings: List<AiFinding>,
    val actions: List<AiAction>,
    val reference: String?,
    val missing: String?,
) {
    init {
        require(headline.isNotBlank()) { "a report needs a headline" }
        require(findings.isNotEmpty()) { "a report needs a finding" }
    }
}
