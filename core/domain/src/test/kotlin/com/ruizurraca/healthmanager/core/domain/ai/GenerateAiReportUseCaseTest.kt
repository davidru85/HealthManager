package com.ruizurraca.healthmanager.core.domain.ai

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isTrue
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiConsent
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId.GEMINI
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId.ON_DEVICE
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId.OPENAI
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.testing.fakes.ENGLISH
import com.ruizurraca.healthmanager.core.testing.fakes.FakeAiConsentRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeAiProvider
import com.ruizurraca.healthmanager.core.testing.fakes.FakeLanguageDetector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import kotlin.test.assertFailsWith

class GenerateAiReportUseCaseTest {
    private val fixture = AiFixture()
    private val consent = FakeAiConsentRepository()
    private val device = FakeAiProvider(ON_DEVICE, AiBudget.COMPACT)
    private val gemini = FakeAiProvider(GEMINI)
    private val openAi = FakeAiProvider(OPENAI)

    // Deliberately out of order: the use case follows the order of AiProviderId.
    private val generate =
        GenerateAiReportUseCase(
            listOf(openAi, gemini, device),
            fixture.build,
            consent,
            ReportLanguageGuard(FakeLanguageDetector("en")),
        )

    private fun withData() {
        fixture.steps.data.value =
            (0L until 30).map { day ->
                DailySteps(LocalDate.of(2026, 12, 31).minusDays(day), 100, Instant.EPOCH)
            }
    }

    private suspend fun report(picked: AiProviderId? = null) = generate(AiScope.Dashboard, ENGLISH, picked)

    private fun AiOutcome.provider() = (this as AiOutcome.Success).report.provider

    private fun AiOutcome.failure() = (this as AiOutcome.Failure).failure

    @Test
    fun `given an on-device report then its facts are the full payload`() =
        runTest {
            withData()

            val facts = (report() as AiOutcome.Success).report.facts

            assertThat(facts.steps.size).isEqualTo(30)
        }

    @Test
    fun `given Unreadable in automatic mode then the next provider is tried`() =
        runTest {
            withData()
            consent.grant()
            device.failure = AiFailure.Unreadable

            assertThat(report().provider()).isEqualTo(GEMINI)
        }

    @Test
    fun `given automatic mode then the on-device provider goes first with its budget`() =
        runTest {
            withData()

            assertThat(report().provider()).isEqualTo(ON_DEVICE)
            assertThat(
                device.payloads
                    .single()
                    .steps.size,
            ).isEqualTo(7)
            assertThat(gemini.payloads).isEmpty()
        }

    @Test
    fun `given no consent then no cloud provider is ever called`() =
        runTest {
            withData()
            device.failure = AiFailure.TooLarge

            assertThat(report().failure()).isEqualTo(AiFailure.TooLarge)
            assertThat(gemini.payloads).isEmpty()
            assertThat(openAi.payloads).isEmpty()
        }

    @Test
    fun `given only consent stands in the way then the failure says so`() =
        runTest {
            withData()
            device.status = AiAvailability.UNAVAILABLE

            assertThat(report().failure()).isEqualTo(AiFailure.ConsentMissing)
        }

    @Test
    fun `given an outdated consent version then the cloud is skipped`() =
        runTest {
            withData()
            device.status = AiAvailability.UNAVAILABLE
            consent.state.value = AiConsent(AI_CONSENT_VERSION - 1, Instant.EPOCH)

            assertThat(report().failure()).isEqualTo(AiFailure.ConsentMissing)
            assertThat(gemini.payloads).isEmpty()
        }

    @Test
    fun `given the consent given before OpenRouter was named then the cloud is skipped`() =
        runTest {
            withData()
            device.status = AiAvailability.UNAVAILABLE
            consent.state.value = AiConsent(version = 2, Instant.EPOCH)

            assertThat(report().failure()).isEqualTo(AiFailure.ConsentMissing)
        }

    @Test
    fun `given a version 1 consent then no cloud provider is called`() =
        runTest {
            withData()
            device.status = AiAvailability.UNAVAILABLE
            consent.state.value = AiConsent(1, Instant.EPOCH)

            assertThat(report().failure()).isEqualTo(AiFailure.ConsentMissing)
            assertThat(gemini.payloads).isEmpty()
        }

    @Test
    fun `given nothing available then NoProvider`() =
        runTest {
            consent.grant()
            listOf(device, gemini, openAi).forEach { it.status = AiAvailability.UNAVAILABLE }

            assertThat(report().failure()).isEqualTo(AiFailure.NoProvider)
        }

    @Test
    fun `given no data then NoData and nobody is called`() =
        runTest {
            consent.grant()

            assertThat(report().failure()).isEqualTo(AiFailure.NoData)
            assertThat(device.payloads + gemini.payloads + openAi.payloads).isEmpty()
        }

    @Test
    fun `given a failure in automatic mode then the next provider answers with the full budget`() =
        runTest {
            withData()
            consent.grant()
            device.failure = AiFailure.TooLarge

            assertThat(report().provider()).isEqualTo(GEMINI)
            assertThat(
                gemini.payloads
                    .single()
                    .steps.size,
            ).isEqualTo(30)
            assertThat(openAi.payloads).isEmpty()
        }

    @Test
    fun `given every provider fails then the last failure is returned`() =
        runTest {
            withData()
            consent.grant()
            device.failure = AiFailure.TooLarge
            gemini.failure = AiFailure.Offline
            openAi.failure = AiFailure.QuotaExceeded

            assertThat(report().failure()).isEqualTo(AiFailure.QuotaExceeded)
        }

    @Test
    fun `given a picked provider that fails then no other is called`() =
        runTest {
            withData()
            consent.grant()
            gemini.failure = AiFailure.KeyRejected

            assertThat(report(picked = GEMINI).failure()).isEqualTo(AiFailure.KeyRejected)
            assertThat(device.payloads + openAi.payloads).isEmpty()
        }

    @Test
    fun `given cancellation then it propagates`() =
        runTest {
            withData()
            device.thrown = CancellationException("left the screen")

            assertFailsWith<CancellationException> { report() }
        }

    @Test
    fun `given revoked consent after a previous success then the next call skips the cloud`() =
        runTest {
            withData()
            consent.grant()
            device.status = AiAvailability.UNAVAILABLE
            assertThat(report().provider()).isEqualTo(GEMINI)

            consent.revoke()

            assertThat(report().failure()).isEqualTo(AiFailure.ConsentMissing)
            assertThat(gemini.payloads.size).isEqualTo(1)
        }

    @Test
    fun `given the providers then they are listed in order with their consent need`() =
        runTest {
            gemini.status = AiAvailability.UNAVAILABLE

            assertThat(generate.providers()).containsExactly(
                AiProviderStatus(ON_DEVICE, AiAvailability.AVAILABLE, needsConsent = false),
                AiProviderStatus(GEMINI, AiAvailability.UNAVAILABLE, needsConsent = true),
                AiProviderStatus(OPENAI, AiAvailability.AVAILABLE, needsConsent = true),
            )
        }

    @Test
    fun `given data or none then hasData follows`() =
        runTest {
            assertThat(generate.hasData(AiScope.Dashboard)).isFalse()
            withData()
            assertThat(generate.hasData(AiScope.Dashboard)).isTrue()
        }

    @Test
    fun `given download then the on-device provider reports it`() =
        runTest {
            device.downloads = listOf(AiAvailability.DOWNLOADING, AiAvailability.AVAILABLE)

            generate.download().test {
                assertThat(awaitItem()).isEqualTo(AiAvailability.DOWNLOADING)
                assertThat(awaitItem()).isEqualTo(AiAvailability.AVAILABLE)
                awaitComplete()
            }
            assertThat(generate.invoke(AiScope.Dashboard, ENGLISH)).isInstanceOf<AiOutcome.Failure>()
        }

    @Test
    fun `given a provider writes another language then it is WrongLanguage`() =
        runTest {
            fixture.steps.data.value = listOf(DailySteps(LocalDate.of(2026, 12, 31), 100, Instant.EPOCH))
            consent.grant()
            gemini.written = "es"

            assertThat(report(picked = GEMINI).failure()).isEqualTo(AiFailure.WrongLanguage)
        }

    @Test
    fun `given automatic mode and the phone writes another language then the next provider answers`() =
        runTest {
            fixture.steps.data.value = listOf(DailySteps(LocalDate.of(2026, 12, 31), 100, Instant.EPOCH))
            consent.grant()
            device.written = "es"

            assertThat(report().provider()).isEqualTo(GEMINI)
        }
}
