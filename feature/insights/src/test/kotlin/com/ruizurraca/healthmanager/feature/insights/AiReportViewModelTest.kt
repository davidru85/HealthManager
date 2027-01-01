package com.ruizurraca.healthmanager.feature.insights

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.ruizurraca.healthmanager.core.domain.ai.AiAvailability
import com.ruizurraca.healthmanager.core.domain.ai.AiDataSources
import com.ruizurraca.healthmanager.core.domain.ai.AiOutcome
import com.ruizurraca.healthmanager.core.domain.ai.AiProvider
import com.ruizurraca.healthmanager.core.domain.ai.BuildAiPayloadUseCase
import com.ruizurraca.healthmanager.core.domain.ai.GenerateAiReportUseCase
import com.ruizurraca.healthmanager.core.domain.ai.ReportLanguageGuard
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiConsent
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId.GEMINI
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId.ON_DEVICE
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.testing.MainDispatcherRule
import com.ruizurraca.healthmanager.core.testing.fakes.FakeAiConsentRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeAiProvider
import com.ruizurraca.healthmanager.core.testing.fakes.FakeCaloriesRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeExerciseRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeLanguageDetector
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSleepRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import com.ruizurraca.healthmanager.feature.insights.export.ReportDocument
import com.ruizurraca.healthmanager.feature.insights.export.ReportExporter
import com.ruizurraca.healthmanager.feature.insights.export.ReportFiles
import com.ruizurraca.healthmanager.feature.insights.export.ReportFormat
import com.ruizurraca.healthmanager.feature.insights.export.ReportWords
import com.ruizurraca.healthmanager.feature.insights.export.SharedReport
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** A provider that never answers, to observe what happens while a request is in flight. */
private class HangingProvider : AiProvider {
    var calls = 0
    var cancelled = false

    override val id = ON_DEVICE
    override val budget = AiBudget.COMPACT

    override suspend fun availability() = AiAvailability.AVAILABLE

    override suspend fun generate(
        payload: AiPayload,
        language: AiLanguage,
    ): AiOutcome {
        calls++
        try {
            awaitCancellation()
        } finally {
            cancelled = true
        }
    }
}

private class FakeReportFiles : ReportFiles {
    val written = mutableListOf<Triple<ReportDocument, ReportFormat, LocalDate>>()
    var failure: IOException? = null

    override suspend fun write(
        document: ReportDocument,
        format: ReportFormat,
        date: LocalDate,
    ): String {
        failure?.let { throw it }
        written += Triple(document, format, date)
        return "content://report.${format.extension}"
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AiReportViewModelTest {
    @get:Rule
    val dispatcher = MainDispatcherRule()

    private val steps = FakeStepsRepository()
    private val consent = FakeAiConsentRepository()
    private val device = FakeAiProvider(ON_DEVICE, AiBudget.COMPACT)
    private val gemini = FakeAiProvider(GEMINI)

    private val spanish =
        object : LocaleProvider {
            override fun locale(): Locale = Locale.forLanguageTag("es-ES")

            // A French phone: the app has no French, so its own labels fall back to another language.
            override fun deviceLocale(): Locale = Locale.forLanguageTag("fr-FR")

            override fun region(): String = "ES"
        }

    private val files = FakeReportFiles()

    private val words =
        object : ReportWords {
            override fun text(
                id: Int,
                vararg args: Any,
            ) = "s$id"

            override fun exercise(type: ExerciseType) = type.name
        }

    private fun withData() {
        steps.data.value = listOf(DailySteps(LocalDate.of(2026, 12, 31), 100, Instant.EPOCH))
    }

    private fun viewModel(
        providers: List<AiProvider> = listOf(device, gemini),
        kind: String = "dashboard",
    ): AiReportViewModel {
        val build =
            BuildAiPayloadUseCase(
                AiDataSources(
                    steps,
                    FakeCaloriesRepository(),
                    FakeWeightRepository(),
                    FakeHeartRateRepository(),
                    FakeSleepRepository(),
                    FakeExerciseRepository(),
                ),
                FakeSettingsRepository(),
                UnitSystemResolver(),
                spanish,
                Clock.fixed(Instant.parse("2026-12-31T12:00:00Z"), ZoneOffset.UTC),
                { ZoneOffset.UTC },
            )
        return AiReportViewModel(
            GenerateAiReportUseCase(providers, build, consent, ReportLanguageGuard(FakeLanguageDetector("fr"))),
            consent,
            spanish,
            Formatters(spanish) { ZoneOffset.UTC },
            ReportExporter(words, files, spanish) { ZoneOffset.UTC },
            SavedStateHandle(mapOf("kind" to kind)),
        )
    }

    private suspend fun TestScope.reported(): AiReportViewModel {
        withData()
        consent.grant()
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.generate(GEMINI)
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `given a report when exported then its file is shared`() =
        runTest {
            val viewModel = reported()
            val shared = async { viewModel.shares.first() }

            viewModel.export(ReportFormat.MARKDOWN)
            advanceUntilIdle()

            assertEquals(SharedReport("content://report.md", ReportFormat.MARKDOWN), shared.await())
            assertEquals(LocalDate.EPOCH, files.written.single().third)
        }

    @Test
    fun `given the file cannot be written then the report stays and says so`() =
        runTest {
            files.failure = IOException("disk")
            val viewModel = reported()

            viewModel.export(ReportFormat.PDF)
            advanceUntilIdle()

            assertTrue(assertIs<AiReportUiState.Report>(viewModel.now()).exportFailed)
        }

    @Test
    fun `given no report on screen then nothing is written`() =
        runTest {
            withData()
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.export(ReportFormat.PDF)
            advanceUntilIdle()

            assertTrue(files.written.isEmpty())
        }

    private fun AiReportViewModel.now() = state.value

    private fun choose(
        vararg providers: AiProviderId,
        canDownload: Boolean = false,
    ) = AiReportUiState.Choose(providers.toList(), canDownload)

    @Test
    fun `given a new screen then it is checking and init never generates`() =
        runTest {
            withData()
            consent.grant()

            val viewModel = viewModel()
            assertEquals(AiReportUiState.Checking, viewModel.now())
            advanceUntilIdle()

            assertEquals(choose(ON_DEVICE, GEMINI), viewModel.now())
            assertTrue(device.payloads.isEmpty() && gemini.payloads.isEmpty())
        }

    @Test
    fun `given no data then it fails with NoData`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()

            assertEquals(AiReportUiState.Failed(AiFailure.NoData), viewModel.now())
        }

    @Test
    fun `given an unknown screen then it fails with NoData`() =
        runTest {
            withData()
            val viewModel = viewModel(kind = "nonsense")
            advanceUntilIdle()

            assertEquals(AiReportUiState.Failed(AiFailure.NoData), viewModel.now())
        }

    @Test
    fun `given a cloud provider and no consent then it asks, and allowing offers the cloud`() =
        runTest {
            withData()
            val viewModel = viewModel()
            advanceUntilIdle()
            assertEquals(AiReportUiState.NeedsConsent, viewModel.now())

            viewModel.allowCloud()
            advanceUntilIdle()

            assertEquals(choose(ON_DEVICE, GEMINI), viewModel.now())
            assertTrue(gemini.payloads.isEmpty())
        }

    @Test
    fun `given consent is declined then only the on-device provider is offered`() =
        runTest {
            withData()
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.declineCloud()
            advanceUntilIdle()

            assertEquals(choose(ON_DEVICE), viewModel.now())
        }

    @Test
    fun `given declined and no on-device model then NoProvider`() =
        runTest {
            withData()
            device.status = AiAvailability.UNAVAILABLE
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.declineCloud()
            advanceUntilIdle()

            assertEquals(AiReportUiState.Failed(AiFailure.NoProvider), viewModel.now())
        }

    @Test
    fun `given one provider then it still waits for a tap`() =
        runTest {
            withData()
            val viewModel = viewModel(providers = listOf(device))
            advanceUntilIdle()

            assertEquals(choose(ON_DEVICE), viewModel.now())
            assertTrue(device.payloads.isEmpty())
        }

    @Test
    fun `given a model writes another language then no report is shown`() =
        runTest {
            withData()
            consent.grant()
            gemini.written = "en"
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.generate(GEMINI)
            advanceUntilIdle()

            assertEquals(AiReportUiState.Failed(AiFailure.WrongLanguage), viewModel.now())
        }

    @Test
    fun `given a tap then the report is written in the phone's language`() =
        runTest {
            withData()
            val viewModel = viewModel(providers = listOf(device))
            advanceUntilIdle()

            viewModel.generate()
            assertEquals(AiReportUiState.Generating, viewModel.now())
            advanceUntilIdle()

            assertEquals(
                "## French (France)",
                assertIs<AiReportUiState.Report>(viewModel.now()).report.content.headline,
            )
        }

    @Test
    fun `given a double tap then one request`() =
        runTest {
            withData()
            val hanging = HangingProvider()
            val viewModel = viewModel(providers = listOf(hanging))
            advanceUntilIdle()

            viewModel.generate()
            viewModel.generate()
            advanceUntilIdle()

            assertEquals(1, hanging.calls)
        }

    @Test
    fun `given a cleared ViewModel then the request is cancelled`() =
        runTest {
            withData()
            val hanging = HangingProvider()
            val viewModel = viewModel(providers = listOf(hanging))
            val store = ViewModelStore().apply { put("report", viewModel) }
            advanceUntilIdle()
            viewModel.generate()
            advanceUntilIdle()

            store.clear()
            advanceUntilIdle()

            assertTrue(hanging.cancelled)
        }

    @Test
    fun `given a failure then retrying goes back to the choice without sending`() =
        runTest {
            withData()
            device.failure = AiFailure.Offline
            val viewModel = viewModel(providers = listOf(device))
            advanceUntilIdle()
            viewModel.generate()
            advanceUntilIdle()
            assertEquals(AiReportUiState.Failed(AiFailure.Offline), viewModel.now())

            viewModel.retry()
            advanceUntilIdle()

            assertEquals(choose(ON_DEVICE), viewModel.now())
            assertEquals(1, device.payloads.size)
        }

    @Test
    fun `given an unexpected error then only its class is shown`() =
        runTest {
            withData()
            device.thrown = IllegalStateException("secret")
            val viewModel = viewModel(providers = listOf(device))
            advanceUntilIdle()

            viewModel.generate()
            advanceUntilIdle()

            assertEquals(AiReportUiState.Failed(AiFailure.Unknown("IllegalStateException")), viewModel.now())
        }

    @Test
    fun `given consent revoked before the tap then it asks again`() =
        runTest {
            withData()
            consent.grant()
            val viewModel = viewModel(providers = listOf(gemini))
            advanceUntilIdle()
            consent.revoke()

            viewModel.generate()
            advanceUntilIdle()

            assertEquals(AiReportUiState.NeedsConsent, viewModel.now())
            assertTrue(gemini.payloads.isEmpty())
        }

    @Test
    fun `given a downloadable model then downloading ends in the choice`() =
        runTest {
            withData()
            device.status = AiAvailability.DOWNLOADABLE
            device.downloads = listOf(AiAvailability.DOWNLOADING, AiAvailability.AVAILABLE)
            val viewModel = viewModel(providers = listOf(device))
            advanceUntilIdle()
            assertEquals(choose(canDownload = true), viewModel.now())

            viewModel.download()
            assertEquals(AiReportUiState.Downloading, viewModel.now())
            device.status = AiAvailability.AVAILABLE
            advanceUntilIdle()

            assertEquals(choose(ON_DEVICE), viewModel.now())
        }

    @Test
    fun `given each navigation argument then it names its scope`() {
        fun scope(
            kind: String,
            key: String? = null,
        ) = aiScopeOf(kind, key)

        assertEquals(AiScope.Dashboard, scope("dashboard"))
        assertEquals(AiScope.TypeTrend(HealthDataType.STEPS), scope("trend", "STEPS"))
        assertEquals(AiScope.StepsDay(LocalDate.of(2026, 12, 31)), scope("steps", "2026-12-31"))
        assertEquals(AiScope.SleepNight("a/b"), scope("sleep", "a/b"))
        assertEquals(AiScope.ExerciseSessionScope("e"), scope("exercise", "e"))
        assertEquals(AiScope.HeartRateDayScope(LocalDate.of(2026, 12, 31)), scope("heartrate", "2026-12-31"))
        assertEquals(AiScope.WeightEntryScope("w"), scope("weight", "w"))
        listOf(scope("trend", "NOPE"), scope("steps", "yesterday"), scope("sleep"), scope("other", "x"))
            .forEach { assertEquals(null, it) }
    }

    @Test
    fun `given a version 1 consent then the report screen asks again`() =
        runTest {
            withData()
            consent.state.value = AiConsent(1, Instant.EPOCH)

            val viewModel = viewModel()
            advanceUntilIdle()

            assertEquals(AiReportUiState.NeedsConsent, viewModel.now())
        }
}
