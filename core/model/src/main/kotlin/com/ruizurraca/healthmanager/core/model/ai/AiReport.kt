package com.ruizurraca.healthmanager.core.model.ai

import java.time.Instant

data class AiReport(
    val content: AiReportContent,
    /** What the app knows about the item: every number in a figure or chart is read from here. */
    val facts: AiPayload,
    val provider: AiProviderId,
    val model: String,
    val createdAt: Instant,
)
