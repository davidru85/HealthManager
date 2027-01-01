package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.ai.AiConsent
import kotlinx.coroutines.flow.Flow

/** Bump it when the consent text changes what may be sent or to whom (ADR-040). */
const val AI_CONSENT_VERSION = 3

interface AiConsentRepository {
    val consent: Flow<AiConsent?>

    suspend fun grant()

    suspend fun revoke()
}
