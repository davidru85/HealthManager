package com.ruizurraca.healthmanager.core.ai.local

import com.google.mlkit.genai.common.GenAiException
import com.ruizurraca.healthmanager.core.ai.answer.AiAnswerParser
import com.ruizurraca.healthmanager.core.ai.prompt.AiPromptBuilder
import com.ruizurraca.healthmanager.core.domain.ai.AiAvailability
import com.ruizurraca.healthmanager.core.domain.ai.AiOutcome
import com.ruizurraca.healthmanager.core.domain.ai.AiProvider
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.time.Clock

private const val MODEL_NAME = "gemini-nano"

/**
 * The model on the phone (ADR-037). It never downloads on its own: only [download], behind a tap, does.
 * A busy model or a spent battery quota is reported at once, with no retry.
 */
class OnDeviceProvider internal constructor(
    private val model: OnDeviceModel,
    private val clock: Clock,
) : AiProvider {
    constructor(clock: Clock) : this(MlKitOnDeviceModel(), clock)

    private val prompts = AiPromptBuilder()

    override val id = AiProviderId.ON_DEVICE

    override val budget = AiBudget.COMPACT

    override suspend fun availability(): AiAvailability =
        runCatching { model.status() }.getOrElse {
            if (it is CancellationException || it is Error) throw it
            AiAvailability.UNAVAILABLE
        }

    override suspend fun generate(
        payload: AiPayload,
        language: String,
    ): AiOutcome {
        if (availability() != AiAvailability.AVAILABLE) return AiOutcome.Failure(AiFailure.NoProvider)
        return runCatching { answer(payload, language) }.getOrElse(::failed)
    }

    override fun download(): Flow<AiAvailability> = model.download()

    private suspend fun answer(
        facts: AiPayload,
        language: String,
    ): AiOutcome {
        val prompt = prompts.build(facts, language, compact = true)
        if (model.countTokens(prompt) + MAX_OUTPUT_TOKENS > model.tokenLimit()) {
            return AiOutcome.Failure(AiFailure.TooLarge)
        }
        return reportOf(model.generate(prompt), facts)
    }

    private fun reportOf(
        text: String,
        facts: AiPayload,
    ): AiOutcome {
        if (text.isBlank()) return AiOutcome.Failure(AiFailure.EmptyResponse)
        val content = AiAnswerParser.parse(text)
        return if (content == null) {
            AiOutcome.Failure(AiFailure.Unreadable)
        } else {
            AiOutcome.Success(AiReport(content, facts, id, MODEL_NAME, clock.instant()))
        }
    }

    private fun failed(error: Throwable): AiOutcome {
        if (error is CancellationException || error is Error) throw error
        val failure =
            when ((error as? GenAiException)?.errorCode) {
                GenAiException.ErrorCode.BUSY,
                GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED,
                -> AiFailure.QuotaExceeded
                GenAiException.ErrorCode.REQUEST_TOO_LARGE -> AiFailure.TooLarge
                else -> AiFailure.Unknown(error.javaClass.simpleName)
            }
        return AiOutcome.Failure(failure)
    }
}
