package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

enum class AiAvailability { AVAILABLE, DOWNLOADABLE, DOWNLOADING, UNAVAILABLE }

sealed interface AiOutcome {
    data class Success(
        val report: AiReport,
    ) : AiOutcome

    data class Failure(
        val failure: AiFailure,
    ) : AiOutcome
}

/** One model that can write a report. Implementations live outside the domain. */
interface AiProvider {
    val id: AiProviderId

    /** How large a payload this provider takes. */
    val budget: AiBudget

    suspend fun availability(): AiAvailability

    suspend fun generate(
        payload: AiPayload,
        language: AiLanguage,
    ): AiOutcome

    /** Only a provider with a model to fetch reports anything here. */
    fun download(): Flow<AiAvailability> = emptyFlow()
}
