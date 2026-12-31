package com.ruizurraca.healthmanager.core.ai.local

import com.ruizurraca.healthmanager.core.domain.ai.AiAvailability
import kotlinx.coroutines.flow.Flow

/** Room kept in the context for the answer. */
internal const val MAX_OUTPUT_TOKENS = 1_024

/** What the provider needs from the model on the phone, so that its tests need no device. */
internal interface OnDeviceModel {
    suspend fun status(): AiAvailability

    fun download(): Flow<AiAvailability>

    /** Tokens for the prompt and the answer together. */
    suspend fun tokenLimit(): Int

    suspend fun countTokens(prompt: String): Int

    suspend fun generate(prompt: String): String
}
