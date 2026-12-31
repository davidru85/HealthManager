package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.ai.AI_CONSENT_VERSION
import com.ruizurraca.healthmanager.core.domain.ai.AiConsentRepository
import com.ruizurraca.healthmanager.core.model.ai.AiConsent
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant

class FakeAiConsentRepository : AiConsentRepository {
    val state = MutableStateFlow<AiConsent?>(null)

    override val consent = state

    override suspend fun grant() {
        state.value = AiConsent(AI_CONSENT_VERSION, Instant.EPOCH)
    }

    override suspend fun revoke() {
        state.value = null
    }
}
