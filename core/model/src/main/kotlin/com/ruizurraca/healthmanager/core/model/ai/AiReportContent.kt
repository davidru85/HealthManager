package com.ruizurraca.healthmanager.core.model.ai

enum class AiTopic { STEPS, CALORIES, SLEEP, STAGES, HEART_RATE, EXERCISE, WEIGHT, ROUTINE, CONNECTION }

enum class AiComparison { HIGHER, SAME, LOWER, UNKNOWN }

data class AiFinding(
    val topic: AiTopic,
    val title: String,
    val text: String,
    val versusUsual: AiComparison,
)

/** Something the data shows went well. */
data class AiPoint(
    val title: String,
    val text: String,
)

/** Something that could be better, and the habit that may help. */
data class AiImprovement(
    val title: String,
    val text: String,
    val advice: String,
)

/**
 * What the model wrote, in the reader's language. The figures shown with it come from [AiReport.facts].
 *
 * [summary] and [assessment] are two separate texts, never one cut from the other (ADR-045): the screen shows
 * [summary] whole and the detail on demand, and an export always carries both.
 */
data class AiReportContent(
    val headline: String,
    val summary: String,
    val assessment: String,
    val wentWell: List<AiPoint>,
    val toImprove: List<AiImprovement>,
    val findings: List<AiFinding>,
    val reference: String?,
    val missing: String?,
) {
    init {
        require(headline.isNotBlank()) { "a report needs a headline" }
        require(summary.isNotBlank()) { "a report needs a summary" }
        require(assessment.isNotBlank()) { "a report needs an assessment" }
    }
}
