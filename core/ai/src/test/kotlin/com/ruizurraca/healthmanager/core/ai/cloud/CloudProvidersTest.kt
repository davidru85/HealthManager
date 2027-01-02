package com.ruizurraca.healthmanager.core.ai.cloud

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.doesNotContain
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.domain.ai.AiAvailability
import com.ruizurraca.healthmanager.core.domain.ai.AiOutcome
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiSteps
import com.ruizurraca.healthmanager.core.model.ai.AiTopic
import com.ruizurraca.healthmanager.core.testing.fakes.ENGLISH
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertFailsWith

class CloudProvidersTest {
    private val day = LocalDate.of(2026, 12, 31)
    private val payload =
        AiPayload(AiScope.Dashboard, AiPeriod(day, day), steps = listOf(AiSteps(day, 498)))
    private val clock = Clock.fixed(Instant.parse("2026-12-31T12:00:00Z"), ZoneOffset.UTC)
    private val requests = mutableListOf<HttpRequestData>()

    private fun answering(
        status: HttpStatusCode,
        body: String,
    ) = MockEngine { request ->
        requests += request
        respond(body, status)
    }

    private fun gemini(
        engine: MockEngine,
        key: String? = "g-key",
    ) = GeminiProvider(aiHttpClient(engine), { key }, clock)

    private fun openAi(
        engine: MockEngine,
        key: String? = "o-key",
    ) = OpenAiProvider(aiHttpClient(engine), { key }, clock)

    private fun openRouter(
        engine: MockEngine,
        key: String? = "r-key",
    ) = OpenRouterProvider(aiHttpClient(engine), { key }, clock)

    private val answer =
        """{"headline":"H","summary":"S","assessment":"S",""" +
            """"findings":[{"topic":"steps","title":"T","text":"X","versusUsual":"same"}]}"""
    private val quoted = JsonPrimitive(answer).toString()

    // Gemini may split one answer into several parts.
    private val geminiOk =
        """{"candidates":[{"content":{"parts":[{"text":${JsonPrimitive(answer.take(20))}},""" +
            """{"text":${JsonPrimitive(answer.drop(20))}}]}}],"x":1}"""
    private val openAiOk = """{"choices":[{"message":{"role":"assistant","content":$quoted}}]}"""

    private val content =
        AiReportContent(
            "H",
            "S",
            "S",
            emptyList(),
            emptyList(),
            listOf(AiFinding(AiTopic.STEPS, "T", "X", AiComparison.SAME)),
            null,
            null,
        )

    private suspend fun AiOutcome.failure() = (this as AiOutcome.Failure).failure

    @Test
    fun `given a Gemini request then the key travels in a header and the prompt in the first part`() =
        runTest {
            gemini(answering(HttpStatusCode.OK, geminiOk)).generate(payload, ENGLISH)

            val request = requests.single()
            assertThat(request.url.toString()).isEqualTo(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent",
            )
            assertThat(request.headers["x-goog-api-key"]).isEqualTo("g-key")
            val body = request.body.toByteArray().decodeToString()
            assertThat(body).contains("{\"contents\":[{\"parts\":[{\"text\":\"You explain")
            assertThat(body).contains("\"responseMimeType\":\"application/json\"")
            assertThat(body).contains("\"responseJsonSchema\":{\"type\":\"object\"")
            assertThat(body).doesNotContain("g-key")
        }

    @Test
    fun `given an OpenAI request then it is a bearer chat completion`() =
        runTest {
            openAi(answering(HttpStatusCode.OK, openAiOk)).generate(payload, ENGLISH)

            val request = requests.single()
            assertThat(request.url.toString()).isEqualTo("https://api.openai.com/v1/chat/completions")
            assertThat(request.headers["Authorization"]).isEqualTo("Bearer o-key")
            val body = request.body.toByteArray().decodeToString()
            assertThat(body).contains("\"model\":\"gpt-6-luna\"")
            assertThat(body).contains("\"messages\":[{\"role\":\"user\",\"content\":\"You explain")
            assertThat(body).contains("\"response_format\":{\"type\":\"json_schema\"")
            assertThat(body).contains("\"strict\":true")
            // Strict mode wants every property required, the optional ones as a null union.
            assertThat(body).contains("\"type\":[\"string\",\"null\"]")
        }

    @Test
    fun `given an OpenRouter request then deny and zdr are set`() =
        runTest {
            openRouter(answering(HttpStatusCode.OK, openAiOk)).generate(payload, ENGLISH)

            val request = requests.single()
            assertThat(request.url.toString()).isEqualTo("https://openrouter.ai/api/v1/chat/completions")
            assertThat(request.headers["Authorization"]).isEqualTo("Bearer r-key")
            val body = request.body.toByteArray().decodeToString()
            assertThat(body).contains("\"model\":\"deepseek/deepseek-v4.1-flash-1214\"")
            assertThat(body).contains(
                "\"provider\":{\"data_collection\":\"deny\",\"zdr\":true,\"require_parameters\":true}",
            )
            assertThat(body).contains("\"reasoning\":{\"effort\":\"low\"}")
            assertThat(body).contains("\"response_format\":{\"type\":\"json_schema\"")
            assertThat(body).doesNotContain("r-key")
        }

    @Test
    fun `given an OpenAI request then it carries no routing rules of another provider`() =
        runTest {
            openAi(answering(HttpStatusCode.OK, openAiOk)).generate(payload, ENGLISH)

            val body =
                requests
                    .single()
                    .body
                    .toByteArray()
                    .decodeToString()
            assertThat(body).doesNotContain("\"provider\"")
            assertThat(body).doesNotContain("\"reasoning\"")
        }

    @Test
    fun `given OpenRouter answers then its report, and its failures, read like the others`() =
        runTest {
            val report = openRouter(answering(HttpStatusCode.OK, openAiOk)).generate(payload, ENGLISH)

            assertThat(report).isEqualTo(
                AiOutcome.Success(
                    AiReport(
                        content,
                        payload,
                        AiProviderId.OPENROUTER,
                        "deepseek/deepseek-v4.1-flash-1214",
                        clock.instant(),
                    ),
                ),
            )
            assertThat(
                openRouter(answering(HttpStatusCode.TooManyRequests, "{}")).generate(payload, ENGLISH).failure(),
            ).isEqualTo(AiFailure.QuotaExceeded)
            assertThat(openRouter(answering(HttpStatusCode.OK, "{}"), key = "").availability())
                .isEqualTo(AiAvailability.UNAVAILABLE)
        }

    @Test
    fun `given a successful answer then each client returns its report`() =
        runTest {
            val fromGemini = gemini(answering(HttpStatusCode.OK, geminiOk)).generate(payload, ENGLISH)
            val fromOpenAi = openAi(answering(HttpStatusCode.OK, openAiOk)).generate(payload, ENGLISH)

            assertThat(fromGemini).isEqualTo(
                AiOutcome.Success(
                    AiReport(content, payload, AiProviderId.GEMINI, "gemini-3.5-flash-lite", clock.instant()),
                ),
            )
            assertThat(fromOpenAi).isEqualTo(
                AiOutcome.Success(AiReport(content, payload, AiProviderId.OPENAI, "gpt-6-luna", clock.instant())),
            )
        }

    @Test
    fun `given an answer that is not a report then Unreadable`() =
        runTest {
            val prose = """{"choices":[{"message":{"content":"You slept well."}}]}"""

            val outcome = openAi(answering(HttpStatusCode.OK, prose)).generate(payload, ENGLISH)

            assertThat(outcome.failure()).isEqualTo(AiFailure.Unreadable)
        }

    @Test
    fun `given each error status then it maps to its failure`() =
        runTest {
            val cases =
                mapOf(
                    (HttpStatusCode.Unauthorized to "{}") to AiFailure.KeyRejected,
                    (HttpStatusCode.Forbidden to "{}") to AiFailure.KeyRejected,
                    (HttpStatusCode.TooManyRequests to "{}") to AiFailure.QuotaExceeded,
                    (HttpStatusCode.PaymentRequired to "{}") to AiFailure.QuotaExceeded,
                    (HttpStatusCode.PayloadTooLarge to "{}") to AiFailure.TooLarge,
                    (HttpStatusCode.BadRequest to """{"error":{"code":"context_length_exceeded"}}""")
                        to AiFailure.TooLarge,
                    (HttpStatusCode.BadRequest to "{}") to AiFailure.Unknown("HTTP 400"),
                    (HttpStatusCode.InternalServerError to "oops") to AiFailure.Unknown("HTTP 500"),
                )

            cases.forEach { (answer, expected) ->
                val (status, body) = answer
                assertThat(gemini(answering(status, body)).generate(payload, ENGLISH).failure()).isEqualTo(expected)
                assertThat(openAi(answering(status, body)).generate(payload, ENGLISH).failure()).isEqualTo(expected)
            }
        }

    @Test
    fun `given no network then Offline`() =
        runTest {
            val engine = MockEngine { throw IOException("unreachable") }

            assertThat(gemini(engine).generate(payload, ENGLISH).failure()).isEqualTo(AiFailure.Offline)
        }

    @Test
    fun `given a blank or missing text then EmptyResponse`() =
        runTest {
            val blank = """{"choices":[{"message":{"content":"  "}}]}"""

            assertThat(openAi(answering(HttpStatusCode.OK, blank)).generate(payload, ENGLISH).failure())
                .isEqualTo(AiFailure.EmptyResponse)
            assertThat(gemini(answering(HttpStatusCode.OK, "{}")).generate(payload, ENGLISH).failure())
                .isEqualTo(AiFailure.EmptyResponse)
        }

    @Test
    fun `given an unreadable body then Unknown carries only the error class`() =
        runTest {
            val outcome = openAi(answering(HttpStatusCode.OK, "secret not json")).generate(payload, ENGLISH)

            assertThat(outcome.toString()).doesNotContain("secret")
            assertThat(outcome.toString()).doesNotContain("o-key")
            assertThat(outcome.failure() is AiFailure.Unknown).isEqualTo(true)
        }

    @Test
    fun `given no key then unavailable and no request`() =
        runTest {
            val provider = gemini(answering(HttpStatusCode.OK, geminiOk), key = " ")

            assertThat(provider.availability()).isEqualTo(AiAvailability.UNAVAILABLE)
            assertThat(provider.generate(payload, ENGLISH).failure()).isEqualTo(AiFailure.NoProvider)
            assertThat(requests).isEmpty()
            assertThat(openAi(answering(HttpStatusCode.OK, openAiOk)).availability())
                .isEqualTo(AiAvailability.AVAILABLE)
        }

    @Test
    fun `given cancellation then it propagates`() =
        runTest {
            val engine = MockEngine { throw CancellationException("left") }

            assertFailsWith<CancellationException> { openAi(engine).generate(payload, ENGLISH) }
        }
}
