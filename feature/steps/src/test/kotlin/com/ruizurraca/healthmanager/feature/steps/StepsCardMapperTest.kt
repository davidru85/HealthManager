package com.ruizurraca.healthmanager.feature.steps

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.StepsSummary
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.TypePhase
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The mapping rules that matter: seven days always, missing days are not zero, and a permission loss
 * keeps the cache. Values are formatted through the real formatter, not hand-written strings.
 */
class StepsCardMapperTest {
    private val locale =
        object : LocaleProvider {
            override fun locale(): Locale = Locale.US

            override fun region(): String? = "US"
        }
    private val formatters = Formatters(locale, deviceZone = { ZoneId.of("UTC") })
    private val today = LocalDate.of(2026, 12, 15)
    private val mapper = StepsCardMapper(formatters, today)

    private fun daily(
        date: LocalDate,
        total: Long,
    ) = DailySteps(date, total, java.time.Instant.EPOCH)

    private fun card(
        content: StepsSummary?,
        phase: TypePhase = TypePhase.UP_TO_DATE,
        progress: ImportProgress? = null,
    ) = TypeCard(content, phase, progress, null)

    @Test
    fun `given no content then the card is NoData, not a zero`() {
        assertEquals(StepsCardUiState.NoData, mapper.map(card(null)))
    }

    @Test
    fun `given a real zero today then the card shows zero and is not NoData`() {
        val state = mapper.map(card(StepsSummary(daily(today, 0), listOf(daily(today, 0)))))

        assertTrue(state is StepsCardUiState.Content)
        // "0 steps" and "no data" must never look the same.
        assertEquals("0", state.content.value)
    }

    @Test
    fun `given locale es-ES and 12345 steps then the week day exposes raw value 12345`() {
        val spanish =
            object : LocaleProvider {
                override fun locale(): Locale = Locale.forLanguageTag("es-ES")

                override fun region(): String? = "ES"
            }
        val spanishMapper = StepsCardMapper(Formatters(spanish, deviceZone = { ZoneId.of("UTC") }), today)
        val day = today.minusDays(1)
        val state =
            spanishMapper.map(
                card(StepsSummary(daily(today, 12_345), listOf(daily(today, 12_345), daily(day, 12_345)))),
            ) as StepsCardUiState.Content

        // The formatted string is "12.345" in Spanish; the chart draws from `count`, which parses.
        assertEquals(
            "12.345",
            state.content.week
                .last()
                .steps,
        )
        assertEquals(
            12_345L,
            state.content.week
                .last()
                .count,
        )
    }

    @Test
    fun `given data then the week always has seven entries`() {
        val state = mapper.map(card(StepsSummary(daily(today, 1234), listOf(daily(today, 1234)))))

        assertEquals(7, (state as StepsCardUiState.Content).content.week.size)
    }

    @Test
    fun `given missing days then their entries have null steps and a label`() {
        val state = mapper.map(card(StepsSummary(daily(today, 500), listOf(daily(today, 500)))))

        val week = (state as StepsCardUiState.Content).content.week
        val older = week.dropLast(1)
        assertTrue(older.all { it.steps == null })
        assertTrue(older.all { it.label.isNotEmpty() })
    }

    @Test
    fun `given a zero day then its entry carries a zero string, distinct from null`() {
        val yesterday = today.minusDays(1)
        val state =
            mapper.map(
                card(StepsSummary(daily(today, 500), listOf(daily(today, 500), daily(yesterday, 0)))),
            )

        val week = (state as StepsCardUiState.Content).content.week
        assertEquals("0", week[week.size - 2].steps)
        assertNull(week.first().steps)
    }

    @Test
    fun `given the week then today is highlighted and last`() {
        val state = mapper.map(card(StepsSummary(daily(today, 1), listOf(daily(today, 1)))))

        val week = (state as StepsCardUiState.Content).content.week
        assertTrue(week.last().isToday)
        assertEquals(1, week.count { it.isToday })
    }

    @Test
    fun `given a large value then it is grouped`() {
        val state = mapper.map(card(StepsSummary(daily(today, 12345), listOf(daily(today, 12345)))))

        assertEquals("12,345", (state as StepsCardUiState.Content).content.value)
    }

    @Test
    fun `given only older days and none today then the value is a dash, not an older total`() {
        val older = today.minusDays(3)
        val state = mapper.map(card(StepsSummary(today = null, recent = listOf(daily(older, 900)))))

        // Showing an older day as today's value would be a quiet lie; null is "no data today",
        // which the card renders as its own translated copy instead of a hard-coded dash.
        assertNull((state as StepsCardUiState.Content).content.value)
    }

    @Test
    fun `given importing with content then the cached content is kept`() {
        val state =
            mapper.map(
                card(
                    content = StepsSummary(daily(today, 700), listOf(daily(today, 700))),
                    phase = TypePhase.IMPORTING,
                    progress = ImportProgress(1, 5),
                ),
            )

        assertTrue(state is StepsCardUiState.Content)
        assertEquals("700", state.content.value)
    }

    @Test
    fun `given importing without content then progress has no cached value`() {
        val state = mapper.map(card(null, TypePhase.IMPORTING, ImportProgress(2, 5)))

        assertTrue(state is StepsCardUiState.Importing)
        assertNull(state.content)
    }

    @Test
    fun `given permission missing with cache then the cached content is kept`() {
        val state =
            mapper.map(
                card(
                    StepsSummary(daily(today, 400), listOf(daily(today, 400))),
                    TypePhase.PERMISSION_MISSING,
                ),
            )

        assertTrue(state is StepsCardUiState.PermissionMissing)
        assertEquals("400", state.cached?.value)
    }

    @Test
    fun `given permission missing without cache then cached is null`() {
        val state = mapper.map(card(null, TypePhase.PERMISSION_MISSING))

        assertTrue((state as StepsCardUiState.PermissionMissing).cached == null)
    }

    @Test
    fun `given never synced without content then the card says not synced`() {
        // P16-25: "not synced yet" is not the initial loading state and not "no records".
        assertEquals(StepsCardUiState.NotSynced, mapper.map(card(null, TypePhase.NEVER_SYNCED)))
    }

    @Test
    fun `given failed without content then the card fails with the reason`() {
        val state = mapper.map(card(null, TypePhase.FAILED))

        assertEquals(
            StepsCardUiState.Failed(
                com.ruizurraca.healthmanager.core.model.SyncFailure
                    .Unexpected("Unknown"),
            ),
            state,
        )
    }

    @Test
    fun `given failed with cache then the content is still shown`() {
        val state =
            mapper.map(card(StepsSummary(daily(today, 300), listOf(daily(today, 300))), TypePhase.FAILED))

        // A failed sync must not blank a card that has data.
        assertTrue(state is StepsCardUiState.Content)
    }

    @Test
    fun `given the day labels then they follow the injected locale`() {
        val state = mapper.map(card(StepsSummary(daily(today, 1), listOf(daily(today, 1)))))

        // 15 Dec 2026 is a Tuesday.
        assertEquals(
            "Tue",
            (state as StepsCardUiState.Content)
                .content.week
                .last()
                .label,
        )
    }
}
