package com.ruizurraca.healthmanager.feature.weight

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.domain.usecase.WeightSummary
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.WeightEntry
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Weight's rules: units follow the region with an override on top, the date reads today/yesterday or a
 * short date, and the trend's direction comes from the exact sign so 0.0 is UNCHANGED.
 */
class WeightCardMapperTest {
    private val today = LocalDate.of(2026, 12, 15)
    private val locale =
        object : LocaleProvider {
            override fun locale(): Locale = Locale.US

            override fun region(): String? = "US"
        }
    private val formatters = Formatters(locale, deviceZone = { ZoneId.of("UTC") })

    private fun mapper(
        override: UnitSystem? = null,
        region: String? = "US",
    ) = WeightCardMapper(formatters, UnitSystemResolver(), override, region, today)

    private fun entry(
        kg: Double,
        date: LocalDate = today,
        id: String = "w1",
    ) = WeightEntry(
        id = id,
        time = Instant.EPOCH,
        offsetSeconds = 0,
        kg = kg,
        originPackage = "com.test",
        localDate = date,
    )

    private fun card(
        summary: WeightSummary?,
        phase: TypePhase = TypePhase.UP_TO_DATE,
    ) = TypeCard(content = summary, phase = phase, importProgress = null, lastSuccessAt = Instant.EPOCH)

    private fun content(state: WeightCardUiState): WeightContent? =
        when (state) {
            is WeightCardUiState.Content -> state.content
            else -> null
        }

    @Test
    fun `given a change that rounds to zero then the trend is unchanged`() {
        val state =
            mapper(region = "ES").map(
                card(WeightSummary(latest = entry(72.41), previous = entry(72.40, id = "w0"), recent = emptyList())),
            )

        assertEquals(TrendDirection.UNCHANGED, content(state)?.trend?.direction)
    }

    @Test
    fun `given a US region then the value is in pounds`() {
        val state = mapper().map(card(WeightSummary(latest = entry(72.4), previous = null, recent = emptyList())))

        // 72.4 kg is 159.6 lb to one decimal.
        assertEquals("159.6 lb", content(state)?.value)
    }

    @Test
    fun `given an imperial override in a metric region then pounds win`() {
        val state =
            mapper(override = UnitSystem.IMPERIAL, region = "ES")
                .map(card(WeightSummary(latest = entry(72.4), previous = null, recent = emptyList())))

        assertEquals("159.6 lb", content(state)?.value)
    }

    @Test
    fun `given today then the date reads Today`() {
        val state =
            mapper().map(
                card(WeightSummary(latest = entry(72.4, today), previous = null, recent = emptyList())),
            )

        assertEquals(WeightDate.Today, content(state)?.date)
    }

    @Test
    fun `given yesterday then the date reads Yesterday`() {
        val state =
            mapper().map(
                card(WeightSummary(latest = entry(72.4, today.minusDays(1)), previous = null, recent = emptyList())),
            )

        assertEquals(WeightDate.Yesterday, content(state)?.date)
    }

    @Test
    fun `given an older date then a short date is used`() {
        val state =
            mapper().map(
                card(
                    WeightSummary(
                        latest = entry(72.4, LocalDate.of(2026, 12, 4)),
                        previous = null,
                        recent = emptyList(),
                    ),
                ),
            )

        assertEquals(WeightDate.Absolute("4 Dec"), content(state)?.date)
    }

    @Test
    fun `given a heavier previous entry then the trend points up`() {
        val state =
            mapper().map(
                card(
                    WeightSummary(
                        latest = entry(72.4, id = "b"),
                        previous = entry(72.1, id = "a"),
                        recent = emptyList(),
                    ),
                ),
            )

        assertEquals(TrendDirection.UP, content(state)?.trend?.direction)
    }

    @Test
    fun `given a lighter previous entry then the trend points down`() {
        val state =
            mapper().map(
                card(
                    WeightSummary(
                        latest = entry(72.1, id = "b"),
                        previous = entry(72.4, id = "a"),
                        recent = emptyList(),
                    ),
                ),
            )

        assertEquals(TrendDirection.DOWN, content(state)?.trend?.direction)
    }

    @Test
    fun `given the same weight then the trend is unchanged, not up or down`() {
        val state =
            mapper().map(
                card(
                    WeightSummary(
                        latest = entry(72.4, id = "b"),
                        previous = entry(72.4, id = "a"),
                        recent = emptyList(),
                    ),
                ),
            )

        // The exact sign decides: 0.0 must not become a rounding artefact in either direction.
        assertEquals(TrendDirection.UNCHANGED, content(state)?.trend?.direction)
    }

    @Test
    fun `given no previous entry then there is no trend at all`() {
        val state = mapper().map(card(WeightSummary(latest = entry(72.4), previous = null, recent = emptyList())))

        assertNull(content(state)?.trend)
    }

    @Test
    fun `given no latest entry then the card is NoData`() {
        val state = mapper().map(card(WeightSummary(latest = null, previous = null, recent = emptyList())))

        assertEquals(WeightCardUiState.NoData, state)
    }

    @Test
    fun `given a permission missing with cache then the cached content is kept`() {
        val state =
            mapper().map(
                card(
                    WeightSummary(latest = entry(72.4), previous = null, recent = emptyList()),
                    TypePhase.PERMISSION_MISSING,
                ),
            )

        assertTrue(state is WeightCardUiState.PermissionMissing)
        assertEquals("159.6 lb", state.cached?.value)
    }
}
