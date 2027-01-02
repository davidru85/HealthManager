package com.ruizurraca.healthmanager.core.ai.local

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.ruizurraca.healthmanager.core.domain.ai.AiAvailability
import com.ruizurraca.healthmanager.core.domain.ai.AiOutcome
import com.ruizurraca.healthmanager.core.domain.ai.ReportLanguageGuard
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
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
import com.ruizurraca.healthmanager.core.testing.fakes.FakeLanguageDetector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertFailsWith

private class FakeOnDeviceModel : OnDeviceModel {
    var availability = AiAvailability.AVAILABLE
    var statusError: Throwable? = null
    var limit = 4_000
    var promptTokens = 1_000
    var answer =
        """{"headline":"H","summary":"S","assessment":"S",""" +
            """"findings":[{"topic":"steps","title":"T","text":"X","versusUsual":"same"}]}"""
    var error: Throwable? = null

    /** What it answers when asked to translate; null repeats [answer]. */
    var translation: String? = null
    var promptsSeen = mutableListOf<String>()
    var generations = 0
    var downloads = 0

    override suspend fun status(): AiAvailability = statusError?.let { throw it } ?: availability

    override fun download(): Flow<AiAvailability> =
        flow {
            downloads++
            emit(AiAvailability.DOWNLOADING)
            emit(AiAvailability.AVAILABLE)
        }

    override suspend fun tokenLimit() = limit

    override suspend fun countTokens(prompt: String) = promptTokens

    override suspend fun generate(prompt: String): String {
        generations++
        promptsSeen += prompt
        error?.let { throw it }
        return translation?.takeIf { generations > 1 } ?: answer
    }
}

class OnDeviceProviderTest {
    private val day = LocalDate.of(2026, 12, 31)
    private val payload = AiPayload(AiScope.Dashboard, AiPeriod(day, day), steps = listOf(AiSteps(day, 498)))
    private val clock = Clock.fixed(Instant.parse("2026-12-31T12:00:00Z"), ZoneOffset.UTC)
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
    private val model = FakeOnDeviceModel()
    private val provider = OnDeviceProvider(model, clock, ReportLanguageGuard(FakeLanguageDetector("en")))

    private suspend fun generate() = provider.generate(payload, ENGLISH)

    private suspend fun failure() = (generate() as AiOutcome.Failure).failure

    private fun genAi(code: Int) = GenAiException(RuntimeException("internal"), code)

    @Test
    fun `given the provider then it is on-device and compact`() {
        assertThat(provider.id).isEqualTo(AiProviderId.ON_DEVICE)
        assertThat(provider.budget).isEqualTo(AiBudget.COMPACT)
    }

    @Test
    fun `given each feature status then it maps one to one`() {
        assertThat(availabilityOf(FeatureStatus.AVAILABLE)).isEqualTo(AiAvailability.AVAILABLE)
        assertThat(availabilityOf(FeatureStatus.DOWNLOADABLE)).isEqualTo(AiAvailability.DOWNLOADABLE)
        assertThat(availabilityOf(FeatureStatus.DOWNLOADING)).isEqualTo(AiAvailability.DOWNLOADING)
        assertThat(availabilityOf(FeatureStatus.UNAVAILABLE)).isEqualTo(AiAvailability.UNAVAILABLE)
    }

    @Test
    fun `given an error from checkStatus then unavailable`() =
        runTest {
            model.statusError = genAi(GenAiException.ErrorCode.NOT_AVAILABLE)

            assertThat(provider.availability()).isEqualTo(AiAvailability.UNAVAILABLE)
        }

    @Test
    fun `given room in the context then a report`() =
        runTest {
            assertThat(generate()).isEqualTo(
                AiOutcome.Success(
                    AiReport(content, payload, AiProviderId.ON_DEVICE, "gemini-nano", clock.instant()),
                ),
            )
        }

    @Test
    fun `given an answer that is not a report then Unreadable`() =
        runTest {
            model.answer = "You slept well."

            assertThat(failure()).isEqualTo(AiFailure.Unreadable)
        }

    @Test
    fun `given a prompt that leaves no room for the answer then TooLarge without generating`() =
        runTest {
            model.promptTokens = model.limit - 1_023

            assertThat(failure()).isEqualTo(AiFailure.TooLarge)
            assertThat(model.generations).isEqualTo(0)
        }

    @Test
    fun `given busy or the battery quota then QuotaExceeded with one attempt`() =
        runTest {
            listOf(GenAiException.ErrorCode.BUSY, GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED)
                .forEach {
                    model.error = genAi(it)
                    assertThat(failure()).isEqualTo(AiFailure.QuotaExceeded)
                }
            assertThat(model.generations).isEqualTo(2)
        }

    @Test
    fun `given the library rejects the size then TooLarge and other errors carry no message`() =
        runTest {
            model.error = genAi(GenAiException.ErrorCode.REQUEST_TOO_LARGE)
            assertThat(failure()).isEqualTo(AiFailure.TooLarge)

            model.error = IllegalStateException("secret")
            assertThat(failure()).isEqualTo(AiFailure.Unknown("IllegalStateException"))
        }

    @Test
    fun `given a blank answer then EmptyResponse`() =
        runTest {
            model.answer = " "

            assertThat(failure()).isEqualTo(AiFailure.EmptyResponse)
        }

    @Test
    fun `given cancellation then it propagates`() =
        runTest {
            model.error = CancellationException("left")

            assertFailsWith<CancellationException> { generate() }
        }

    @Test
    fun `given a downloadable model then generate never downloads`() =
        runTest {
            model.availability = AiAvailability.DOWNLOADABLE

            assertThat(failure()).isEqualTo(AiFailure.NoProvider)
            assertThat(model.downloads).isEqualTo(0)
            assertThat(model.generations).isEqualTo(0)
        }

    @Test
    fun `given download then its progress is reported`() =
        runTest {
            provider.download().test {
                assertThat(awaitItem()).isEqualTo(AiAvailability.DOWNLOADING)
                assertThat(awaitItem()).isEqualTo(AiAvailability.AVAILABLE)
                awaitComplete()
            }
        }

    @Test
    fun `given the request then it asks for 1024 tokens at a low temperature`() {
        val request = onDeviceRequest("hello")

        assertThat(request.maxOutputTokens).isEqualTo(1_024)
        assertThat(request.temperature).isEqualTo(0.2f)
    }

    @Test
    fun `given an answer in another language then it is translated and that report is kept`() =
        runTest {
            model.translation = model.answer
            model.answer = model.answer.replace("\"H\"", "\"es: H\"")

            val report = (generate() as AiOutcome.Success).report

            assertThat(report.content).isEqualTo(content)
            assertThat(model.generations).isEqualTo(2)
            assertThat(model.promptsSeen.last()).contains("Translate every text value")
            assertThat(model.promptsSeen.last()).contains("es: H")
        }

    @Test
    fun `given the translation is still in another language then WrongLanguage`() =
        runTest {
            model.answer = model.answer.replace("\"H\"", "\"es: H\"")

            assertThat(failure()).isEqualTo(AiFailure.WrongLanguage)
            assertThat(model.generations).isEqualTo(2)
        }

    @Test
    fun `given an answer in the language then there is no second pass`() =
        runTest {
            generate()

            assertThat(model.generations).isEqualTo(1)
        }
}
