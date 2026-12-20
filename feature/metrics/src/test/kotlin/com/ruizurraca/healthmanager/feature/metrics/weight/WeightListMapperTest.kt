package com.ruizurraca.healthmanager.feature.metrics.weight

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.WeightEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** The unit system, the signed change, the axis and the rows. */
class WeightListMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private object Labels : WeightStatLabels {
        override fun current(): Int = 1

        override fun min(): Int = 2

        override fun max(): Int = 3

        override fun change(): Int = 4
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val formatters = Formatters(FixedLocale(Locale.UK), deviceZone = { zone })
    private val dates = DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone })
    private val mapper = WeightListMapper(formatters, dates, Labels)

    private fun entry(
        id: String,
        date: String,
        kg: Double,
    ) = WeightEntry(
        id = id,
        time = Instant.parse("${date}T08:00:00Z"),
        offsetSeconds = 3600,
        kg = kg,
        originPackage = "com.test",
        localDate = LocalDate.parse(date),
    )

    private val march = entry("a", "2026-03-15", 80.0)
    private val december = entry("b", "2026-12-15", 75.0)

    @Test
    fun `given a loss when mapping then the change string has the negative sign`() {
        val ui = mapper.map(listOf(march, december), UnitSystem.METRIC)

        assertThat(ui.stats.first { it.nameKey == 4 }.value).isEqualTo("\u22125.0 kg")
    }

    @Test
    fun `given one entry when mapping then the change is zero point zero`() {
        val ui = mapper.map(listOf(december), UnitSystem.METRIC)

        assertThat(ui.stats.first { it.nameKey == 4 }.value).isEqualTo("0.0 kg")
    }

    @Test
    fun `given imperial units then the rows and stats show lb`() {
        val ui = mapper.map(listOf(march, december), UnitSystem.IMPERIAL)

        assertThat(ui.rows.first().value).isEqualTo("165.3 lb")
        assertThat(ui.stats.first { it.nameKey == 1 }.value).isEqualTo("165.3 lb")
    }

    @Test
    fun `given entries then the rows are newest first`() {
        val ui = mapper.map(listOf(march, december), UnitSystem.METRIC)

        assertThat(ui.rows.map { it.id }).isEqualTo(listOf("b", "a"))
    }

    @Test
    fun `given both ends then the axis labels are the short dates`() {
        val ui = mapper.map(listOf(march, december), UnitSystem.METRIC)

        assertThat(ui.axis.xStart).isEqualTo("15 Mar")
        assertThat(ui.axis.xEnd).isEqualTo("15 Dec")
    }

    @Test
    fun `given a latest value then its fraction is inside the padded axis`() {
        val ui = mapper.map(listOf(march, december), UnitSystem.METRIC)

        assertThat(ui.latestFraction in 0f..1f).isEqualTo(true)
    }
}
