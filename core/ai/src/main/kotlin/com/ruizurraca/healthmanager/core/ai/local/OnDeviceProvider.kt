package com.ruizurraca.healthmanager.core.ai.local

import com.google.mlkit.genai.common.GenAiException
import com.ruizurraca.healthmanager.core.ai.answer.AiAnswerParser
import com.ruizurraca.healthmanager.core.ai.prompt.AiPromptBuilder
import com.ruizurraca.healthmanager.core.domain.ai.AiAvailability
import com.ruizurraca.healthmanager.core.domain.ai.AiOutcome
import com.ruizurraca.healthmanager.core.domain.ai.AiProvider
import com.ruizurraca.healthmanager.core.domain.ai.ReportLanguageGuard
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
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
    private val guard: ReportLanguageGuard,
) : AiProvider {
    constructor(clock: Clock, guard: ReportLanguageGuard) : this(MlKitOnDeviceModel(), clock, guard)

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
        language: AiLanguage,
    ): AiOutcome {
        if (availability() != AiAvailability.AVAILABLE) return AiOutcome.Failure(AiFailure.NoProvider)
        return runCatching { answer(payload, language) }.getOrElse(::failed)
    }

    override fun download(): Flow<AiAvailability> = model.download()

    private suspend fun answer(
        facts: AiPayload,
        language: AiLanguage,
    ): AiOutcome {
        val prompt = prompts.build(facts, language, compact = true)
        if (!fits(prompt)) return AiOutcome.Failure(AiFailure.TooLarge)
        val text = model.generate(prompt)
        val content = AiAnswerParser.parse(text)
        return when {
            text.isBlank() -> AiOutcome.Failure(AiFailure.EmptyResponse)
            content == null -> AiOutcome.Failure(AiFailure.Unreadable)
            guard.accepts(content, language) -> success(content, facts)
            else -> translated(text, facts, language)
        }
    }

    /** The small model tends to answer in the prompt's English; translating its own answer is one more chance. */
    private suspend fun translated(
        answer: String,
        facts: AiPayload,
        language: AiLanguage,
    ): AiOutcome {
        val prompt = prompts.translation(answer, language)
        val content = if (fits(prompt)) AiAnswerParser.parse(model.generate(prompt)) else null
        return if (content != null && guard.accepts(content, language)) {
            success(content, facts)
        } else {
            AiOutcome.Failure(AiFailure.WrongLanguage)
        }
    }

    private suspend fun fits(prompt: String) = model.countTokens(prompt) + MAX_OUTPUT_TOKENS <= model.tokenLimit()

    private fun success(
        content: AiReportContent,
        facts: AiPayload,
    ) = AiOutcome.Success(AiReport(content, facts, id, MODEL_NAME, clock.instant()))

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
