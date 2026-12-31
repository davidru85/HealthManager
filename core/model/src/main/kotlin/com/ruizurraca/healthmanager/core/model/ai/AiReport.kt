package com.ruizurraca.healthmanager.core.model.ai

import java.time.Instant

data class AiReport(
    val markdown: String,
    val provider: AiProviderId,
    val model: String,
    val createdAt: Instant,
) {
    init {
        require(markdown.isNotBlank()) { "a report must not be blank" }
    }
}
