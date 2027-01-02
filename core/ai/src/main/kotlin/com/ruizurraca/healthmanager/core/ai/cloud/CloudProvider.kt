package com.ruizurraca.healthmanager.core.ai.cloud

import com.ruizurraca.healthmanager.core.ai.answer.AiAnswerParser
import com.ruizurraca.healthmanager.core.ai.prompt.AiPromptBuilder
import com.ruizurraca.healthmanager.core.domain.ai.AiAvailability
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.domain.ai.AiOutcome
import com.ruizurraca.healthmanager.core.domain.ai.AiProvider
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.time.Clock

/**
 * One request and one answer against a provider's API. A subclass only says where to send the prompt and where
 * the text is. No failure carries the key, the request or the response body.
 */
abstract class CloudProvider(
    private val client: HttpClient,
    private val keys: AiKeyProvider,
    private val clock: Clock,
) : AiProvider {
    private val prompts = AiPromptBuilder()

    override val budget = AiBudget.FULL

    protected abstract val model: String

    protected abstract val url: String

    /** Adds the key to the headers and returns the JSON body. */
    protected abstract fun HttpRequestBuilder.authorizedBody(
        key: String,
        prompt: String,
    ): String

    /** The report text in a successful response, or blank when there is none. */
    protected abstract fun textOf(body: String): String

    override suspend fun availability(): AiAvailability =
        if (key() == null) AiAvailability.UNAVAILABLE else AiAvailability.AVAILABLE

    override suspend fun generate(
        payload: AiPayload,
        language: AiLanguage,
    ): AiOutcome {
        val key = key() ?: return AiOutcome.Failure(AiFailure.NoProvider)
        return runCatching { send(key, payload, language) }.getOrElse(::failed)
    }

    private suspend fun key() = keys.key(id)?.takeIf { it.isNotBlank() }

    private suspend fun send(
        key: String,
        facts: AiPayload,
        language: AiLanguage,
    ): AiOutcome {
        val prompt = prompts.build(facts, language)
        val response =
            client.post(url) {
                contentType(ContentType.Application.Json)
                setBody(authorizedBody(key, prompt))
            }
        val body = response.bodyAsText()
        return if (response.status.isSuccess()) {
            reportOf(textOf(body), facts)
        } else {
            AiOutcome.Failure(failureOf(response.status, body))
        }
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
            AiOutcome.Success(AiReport(content, facts, id, model, clock.instant()))
        }
    }

    private fun failed(error: Throwable): AiOutcome =
        when (error) {
            is CancellationException, is Error -> throw error
            is IOException -> AiOutcome.Failure(AiFailure.Offline)
            else -> AiOutcome.Failure(AiFailure.Unknown(error.javaClass.simpleName))
        }
}
