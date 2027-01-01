package com.ruizurraca.healthmanager.core.ai.answer

import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import com.ruizurraca.healthmanager.core.model.ai.AiTone
import com.ruizurraca.healthmanager.core.model.ai.AiTopic

/** The Markdown of the v1 prompts as one finding, until P19-29 asks for JSON and [AiAnswerParser] reads it. */
internal fun plainContent(text: String): AiReportContent =
    AiReportContent(
        headline = text.lineSequence().first { it.isNotBlank() }.trim(),
        summary = "",
        findings = listOf(AiFinding(AiTopic.ROUTINE, "", text, AiComparison.UNKNOWN, AiTone.NEUTRAL)),
        actions = emptyList(),
        reference = null,
        missing = null,
    )
