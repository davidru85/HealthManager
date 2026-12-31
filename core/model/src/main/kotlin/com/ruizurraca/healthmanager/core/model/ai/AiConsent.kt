package com.ruizurraca.healthmanager.core.model.ai

import java.time.Instant

/** The cloud consent of ADR-040: which version of the text was accepted, and when. */
data class AiConsent(
    val version: Int,
    val grantedAt: Instant,
)
