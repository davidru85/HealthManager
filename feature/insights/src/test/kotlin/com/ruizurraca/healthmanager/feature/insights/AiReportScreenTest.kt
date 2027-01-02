package com.ruizurraca.healthmanager.feature.insights

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiImprovement
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiPoint
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiTopic
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AiReportScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()

    private fun render(
        state: AiReportUiState,
        title: AiReportTitle = AiReportTitle.GENERAL,
        fontScale: Float = 1f,
        dark: Boolean = false,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                HmTheme(darkTheme = dark) {
                    AiReportScreen(
                        title = title,
                        state = state,
                        actions =
                            AiReportActions(
                                back = { events += "back" },
                                allowCloud = { events += "allow" },
                                declineCloud = { events += "decline" },
                                generate = { events += "generate $it" },
                                download = { events += "download" },
                                retry = { events += "retry" },
                                export = { events += "export $it" },
                            ),
                    )
                }
            }
        }
    }

    private fun scrollTo(tag: String) {
        composeRule.onNodeWithTag("metrics.list").performScrollToNode(hasTestTag(tag))
    }

    private val isHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    @Test
    fun `given checking then it says nothing was sent by showing only progress`() {
        render(AiReportUiState.Checking, title = AiReportTitle.TREND)

        composeRule.onNodeWithText("Trend report").assertIsDisplayed()
        composeRule.onNodeWithTag("ai.report.progress").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.ai_pill").assertDoesNotExist()
    }

    @Test
    fun `given consent is needed then the dialog answers back`() {
        render(AiReportUiState.NeedsConsent)

        composeRule.onNodeWithTag("ai.consent.accept").performClick()
        composeRule.onNodeWithTag("ai.consent.decline").performClick()

        assertEquals(listOf("allow", "decline"), events)
    }

    @Test
    fun `given a choice then Automatic is selected first and nothing is sent until the tap`() {
        render(AiReportUiState.Choose(listOf(AiProviderId.ON_DEVICE, AiProviderId.GEMINI), canDownload = false))

        composeRule.onNodeWithTag("ai.report.provider.auto").assertIsSelected()
        composeRule.onNodeWithTag("ai.report.provider.GEMINI").assertIsNotSelected()
        composeRule.onNodeWithText("Runs on this phone").assertIsDisplayed()
        composeRule.onNodeWithText("Sends data over the internet").assertIsDisplayed()
        assertEquals(emptyList(), events)

        scrollTo("ai.report.generate")
        composeRule.onNodeWithTag("ai.report.generate").performClick()

        assertEquals(listOf("generate null"), events)
    }

    @Test
    fun `given a picked provider then the request names it`() {
        render(AiReportUiState.Choose(listOf(AiProviderId.GEMINI, AiProviderId.OPENAI), canDownload = false))

        composeRule.onNodeWithTag("ai.report.provider.OPENAI").performClick().assertIsSelected()
        scrollTo("ai.report.generate")
        composeRule.onNodeWithTag("ai.report.generate").performClick()

        assertEquals(listOf("generate OPENAI"), events)
    }

    @Test
    fun `given only a downloadable model then only the download is offered`() {
        render(AiReportUiState.Choose(emptyList(), canDownload = true))

        composeRule.onNodeWithTag("ai.report.generate").assertDoesNotExist()
        composeRule.onNodeWithTag("ai.report.download").performClick()

        assertEquals(listOf("download"), events)
    }

    @Test
    fun `given downloading then progress`() {
        render(AiReportUiState.Downloading)

        composeRule.onNodeWithTag("ai.report.progress").assertIsDisplayed()
    }

    @Test
    fun `given generating then progress and its text`() {
        render(AiReportUiState.Generating, title = AiReportTitle.DAY)

        composeRule.onNodeWithText("Day report").assertIsDisplayed()
        composeRule.onNodeWithText("Writing your report…").assertIsDisplayed()
    }

    private val content =
        AiReportContent(
            headline = "You slept less",
            summary = "About an hour shorter than usual.",
            assessment = "Shorter than your usual night.",
            wentWell = listOf(AiPoint("Steady wake time", "You got up on time.")),
            toImprove = listOf(AiImprovement("Bedtime", "You went to bed late.", "Try 23:30 tonight.")),
            findings = listOf(AiFinding(AiTopic.SLEEP, "Later bedtime", "00:20.", AiComparison.LOWER)),
            reference = "7 hours or more.",
            missing = "No stages.",
        )

    private fun report(figures: AiReportFigures) =
        AiReportUiState.Report(
            AiReport(
                content,
                AiPayload(AiScope.Dashboard, AiPeriod(LocalDate.EPOCH, LocalDate.EPOCH)),
                AiProviderId.GEMINI,
                "gemini-x",
                Instant.EPOCH,
            ),
            figures,
        )

    /** A different report, so the card must start over instead of keeping the first one's expansion. */
    private fun otherReport() =
        AiReport(
            content.copy(headline = "Another report", summary = "Another summary.", assessment = "Another detail."),
            AiPayload(AiScope.Dashboard, AiPeriod(LocalDate.EPOCH, LocalDate.EPOCH)),
            AiProviderId.GEMINI,
            "gemini-x",
            Instant.EPOCH,
        )

    private val asleep =
        AiTile(
            R.string.ai_tile_asleep,
            AiValue.Text("5 h 52 min"),
            AiDifference(false, R.string.ai_less_than_usual, "45 min"),
        )

    private fun shows(text: String) {
        composeRule.onNodeWithTag("metrics.list").performScrollToNode(hasTestTag("ai.report.writer"))
        composeRule.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `given a report at font scale 2 in the dark then nothing is lost and headings are headings`() {
        val chart = AiChart.Stages(R.string.ai_chart_stages, listOf(AiStageShare(SleepStageGroup.DEEP, 16, 17)))
        render(
            report(AiReportFigures(AccentKey.SLEEP, listOf(asleep), chart)),
            title = AiReportTitle.SESSION,
            fontScale = 2f,
            dark = true,
        )

        composeRule.onNodeWithText("You slept less").performScrollTo().assert(isHeading)
        shows("About an hour shorter than usual.")
        shows("5 h 52 min")
        shows("Deep: 16 % (usual 17 %)")
        shows("Later bedtime")
        shows("Lower than usual")
        shows("7 hours or more.")
        shows("No stages.")
        expand()
        shows("Shorter than your usual night.")
        shows("What went well")
        shows("You got up on time.")
        shows("What to improve")
        shows("What you can do")
        shows("Try 23:30 tonight.")
        shows("Written by an AI from your data. It is not medical advice and may be wrong.")
        shows("Gemini · gemini-x")
    }

    @Test
    fun `given a comparison then it is announced in words`() {
        render(report(AiReportFigures(tiles = listOf(asleep))))

        composeRule.onNodeWithContentDescription("45 min less than usual").assertExists()
        composeRule.onNodeWithText("▼ 45 min less than usual").assertExists()
    }

    @Test
    fun `given no figures then no tile and no chart`() {
        render(report(AiReportFigures()))

        composeRule.onNodeWithTag("ai.report.tile").assertDoesNotExist()
        composeRule.onNodeWithTag("ai.report.chart").assertDoesNotExist()
        composeRule.onNodeWithText("You slept less").assertIsDisplayed()
    }

    @Test
    fun `given a report then the assessment block holds what went well, what to improve and the advice`() {
        render(report(AiReportFigures()))

        scrollTo("ai.report.toggle")
        composeRule.onNodeWithTag("ai.report.toggle").performClick()
        listOf(
            "You slept less",
            "Shorter than your usual night.",
            "What went well",
            "You got up on time.",
            "What to improve",
            "You went to bed late.",
            "What you can do",
            "Try 23:30 tonight.",
        ).forEach { composeRule.onNode(hasText(it) and hasAnyAncestor(hasTestTag("ai.report.hero"))).assertExists() }
    }

    private val hero = hasAnyAncestor(hasTestTag("ai.report.hero"))

    private fun expand() {
        scrollTo("ai.report.toggle")
        composeRule.onNodeWithTag("ai.report.toggle").performClick()
    }

    /** Every item the collapsed card leaves alone: none of these may disappear or move (P20-03). */
    private fun assertDetailsIntact() {
        listOf(
            "5 h 52 min",
            "Later bedtime",
            "Lower than usual",
            "7 hours or more.",
            "No stages.",
        ).forEach { shows(it) }
        scrollTo("ai.report.writer")
        listOf("ai.report.tile", "ai.report.finding", "ai.report.reference", "ai.report.missing").forEach {
            composeRule.onNodeWithTag(it).assertExists()
        }
        composeRule.onNodeWithTag("ai.report.export").assertExists()
    }

    @Test
    fun `given a new report then the summary is shown whole and the detail waits behind one control`() {
        render(report(AiReportFigures(AccentKey.SLEEP, listOf(asleep))))

        composeRule.onNode(hasText("About an hour shorter than usual.") and hero).assertExists()
        composeRule.onNode(hasText("You slept less") and hero).assertExists()
        composeRule.onNodeWithTag("ai.report.toggle").assertTextContains("Show detailed analysis")
        composeRule.onNode(hasText("Shorter than your usual night.") and hero).assertDoesNotExist()
        composeRule.onNodeWithText("What went well").assertDoesNotExist()
        composeRule.onNode(hasText("Try 23:30 tonight.") and hero).assertDoesNotExist()
        assertDetailsIntact()
    }

    @Test
    fun `given a collapsed report when the control is used then only the hero card shows its detail`() {
        render(report(AiReportFigures(AccentKey.SLEEP, listOf(asleep))))

        expand()

        listOf(
            "Shorter than your usual night.",
            "What went well",
            "You got up on time.",
            "What to improve",
            "You went to bed late.",
            "What you can do",
            "Try 23:30 tonight.",
        ).forEach { composeRule.onNode(hasText(it) and hero).assertExists() }
        composeRule.onNode(hasText("About an hour shorter than usual.") and hero).assertExists()
        composeRule.onNodeWithTag("ai.report.toggle").assertTextContains("Show summary only")
        assertDetailsIntact()
    }

    @Test
    fun `given an expanded report when it is collapsed again then the whole Details list is still there`() {
        render(report(AiReportFigures(AccentKey.SLEEP, listOf(asleep))))

        expand()
        expand()

        composeRule.onNode(hasText("Shorter than your usual night.") and hero).assertDoesNotExist()
        composeRule.onNode(hasText("About an hour shorter than usual.") and hero).assertExists()
        assertDetailsIntact()
    }

    @Test
    fun `given another report then the card opens collapsed again`() {
        val loaded = mutableStateOf(report(AiReportFigures(AccentKey.SLEEP, listOf(asleep))))
        composeRule.setContent {
            HmTheme {
                AiReportScreen(AiReportTitle.GENERAL, loaded.value, AiReportActions())
            }
        }
        expand()
        composeRule.onNode(hasText("Shorter than your usual night.") and hero).assertExists()

        composeRule.runOnIdle { loaded.value = AiReportUiState.Report(otherReport(), AiReportFigures()) }

        composeRule.onNode(hasText("Shorter than your usual night.") and hero).assertDoesNotExist()
        composeRule.onNodeWithTag("ai.report.toggle").assertTextContains("Show detailed analysis")
    }

    /** Rotation keeps the card as the reader left it, with no new model request (ADR-045). */
    @Test
    fun `given a rotation while expanded then the detail is still shown`() {
        val loaded = mutableStateOf(report(AiReportFigures(AccentKey.SLEEP, listOf(asleep))))
        composeRule.setContent {
            HmTheme {
                AiReportScreen(AiReportTitle.GENERAL, loaded.value, AiReportActions())
            }
        }
        expand()

        composeRule.runOnIdle { loaded.value = loaded.value.copy(figures = AiReportFigures()) }

        composeRule.onNode(hasText("Shorter than your usual night.") and hero).assertExists()
        composeRule.onNodeWithTag("ai.report.toggle").assertTextContains("Show summary only")
    }

    @Test
    fun `given no points then the expanded card has no empty sections`() {
        render(
            AiReportUiState.Report(
                report(AiReportFigures()).report.copy(
                    content = content.copy(wentWell = emptyList(), toImprove = emptyList()),
                ),
                AiReportFigures(),
            ),
        )

        expand()

        composeRule.onNode(hasText("Shorter than your usual night.") and hero).assertExists()
        composeRule.onNodeWithText("What went well").assertDoesNotExist()
        composeRule.onNodeWithText("What to improve").assertDoesNotExist()
    }

    /** The control must say its state to a screen reader, not only to the eye (ADR-045). */
    @Test
    fun `given either state then the control announces whether the detail is expanded`() {
        render(report(AiReportFigures()))

        composeRule.onNodeWithTag("ai.report.toggle").assertIsNotSelected()

        expand()

        composeRule.onNodeWithTag("ai.report.toggle").assertIsSelected()
    }

    @Test
    fun `given the summary state then export still carries the whole report`() {
        render(report(AiReportFigures()))

        openExport()
        composeRule.onNodeWithText("Markdown").performClick()

        assertEquals(listOf("export MARKDOWN"), events)
    }

    @Test
    fun `given nothing went well then that part is not composed`() {
        render(
            AiReportUiState.Report(
                (report(AiReportFigures()).report).copy(content = content.copy(wentWell = emptyList())),
                AiReportFigures(),
            ),
        )

        expand()

        composeRule.onNodeWithText("What went well").assertDoesNotExist()
        composeRule.onNodeWithText("What to improve").assertExists()
    }

    @Test
    fun `given the other blocks then they sit together as one segmented list`() {
        val chart = AiChart.Stages(R.string.ai_chart_stages, listOf(AiStageShare(SleepStageGroup.DEEP, 16, 17)))
        render(report(AiReportFigures(AccentKey.SLEEP, listOf(asleep, asleep), chart)))

        val blocks =
            listOf("tile", "chart", "finding", "reference", "missing").flatMap { name ->
                val nodes = composeRule.onAllNodesWithTag("ai.report.$name")
                List(nodes.fetchSemanticsNodes().size) { nodes[it].getUnclippedBoundsInRoot() }
            }

        assertEquals(6, blocks.size)
        blocks.zipWithNext {
            above,
            below,
            ->
            assertEquals(HmSpacing.groupGap.value, (below.top - above.bottom).value, 0.5f)
        }
    }

    private fun openExport() {
        composeRule.onNodeWithTag("metrics.list").performScrollToNode(hasTestTag("ai.report.writer"))
        composeRule.onNodeWithTag("ai.report.export").performScrollTo().performClick()
    }

    @Test
    fun `given a report when export is tapped then each format can be chosen`() {
        render(report(AiReportFigures()))

        openExport()
        composeRule.onNodeWithText("PDF").performClick()
        openExport()
        composeRule.onNodeWithText("Markdown").performClick()

        assertEquals(listOf("export PDF", "export MARKDOWN"), events)
        composeRule.onNodeWithText("Markdown").assertDoesNotExist()
    }

    @Test
    fun `given a failed export then the report says so`() {
        render(report(AiReportFigures()).copy(exportFailed = true))

        shows("The file could not be created. Try again.")
    }

    @Test
    fun `given no report then there is nothing to export`() {
        render(AiReportUiState.Generating)

        composeRule.onNodeWithTag("ai.report.export").assertDoesNotExist()
    }

    @Test
    fun `given a failure then its reason and Try again`() {
        render(AiReportUiState.Failed(AiFailure.QuotaExceeded))

        composeRule.onNodeWithText("The provider's limit was reached. Try again later.").assertIsDisplayed()
        composeRule.onNodeWithTag("ai.report.retry").performClick()
        composeRule.onNodeWithTag("metrics.back").performClick()

        assertEquals(listOf("retry", "back"), events)
    }

    @Test
    fun `given each failure then its own words`() {
        assertEquals(R.string.ai_no_data, AiFailure.NoData.message())
        assertEquals(R.string.ai_no_provider, AiFailure.NoProvider.message())
        assertEquals(R.string.ai_error_offline, AiFailure.Offline.message())
        assertEquals(R.string.ai_error_key, AiFailure.KeyRejected.message())
        listOf(AiFailure.TooLarge, AiFailure.EmptyResponse, AiFailure.ConsentMissing, AiFailure.Unknown("X"))
            .forEach { assertEquals(R.string.ai_error_generic, it.message()) }
    }
}
