package com.ruizurraca.healthmanager.feature.metrics.weight

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.WeightDetail
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.WeightEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** The signed change, the oldest-entry sentence, both unit systems, and the dashed line's value. */
class WeightDetailMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private object Labels : WeightDetailLabels {
        override fun date(): Int = 1

        override fun change(): Int = 2

        override fun source(): Int = 3

        override fun weight(): Int = 4

        override fun noPreviousText(): String = "No previous entry"
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val mapper =
        WeightDetailMapper(
            Formatters(FixedLocale(Locale.UK), deviceZone = { zone }),
            DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone }),
            Labels,
        )

    private fun entry(
        id: String,
        day: String,
        kg: Double,
    ) = WeightEntry(
        id = id,
        time = Instant.parse("${day}T08:00:00Z"),
        offsetSeconds = 3600,
        kg = kg,
        originPackage = "com.fitbit.FitbitMobile",
        localDate = LocalDate.parse(day),
    )

    private val oldest = entry("a", "2026-03-15", 80.0)
    private val newest = entry("b", "2026-12-15", 75.0)

    @Test
    fun `given a previous entry then the change is signed and negative for a loss`() {
        val ui =
            mapper.map(
                WeightDetail(entry = newest, previous = oldest, trend = listOf(oldest, newest), sourceLabel = "Fitbit"),
                UnitSystem.METRIC,
            )

        assertThat(ui.change).isEqualTo("\u22125.0 kg")
        assertThat(ui.rows.first { it.labelKey == 2 }.value).isEqualTo("\u22125.0 kg")
    }

    @Test
    fun `given the oldest entry then no previous sentence is shown and no signed value`() {
        val ui =
            mapper.map(
                WeightDetail(entry = oldest, previous = null, trend = listOf(oldest), sourceLabel = "Fitbit"),
                UnitSystem.METRIC,
            )

        assertThat(ui.change).isNull()
        assertThat(ui.rows.first { it.labelKey == 2 }.value).isEqualTo("No previous entry")
    }

    @Test
    fun `given one entry in the window then the chart is not composed`() {
        val ui =
            mapper.map(
                WeightDetail(entry = oldest, previous = null, trend = listOf(oldest), sourceLabel = "Fitbit"),
                UnitSystem.METRIC,
            )

        assertThat(ui.chart).isNull()
    }

    @Test
    fun `given imperial units then the hero and the rows use lb`() {
        val ui =
            mapper.map(
                WeightDetail(entry = newest, previous = oldest, trend = listOf(oldest, newest), sourceLabel = "Fitbit"),
                UnitSystem.IMPERIAL,
            )

        assertThat(ui.value).isEqualTo("165.3")
        assertThat(ui.unit).isEqualTo("lb")
        assertThat(ui.rows.first { it.labelKey == 4 }.value).isEqualTo("165.3 lb")
    }

    @Test
    fun `given an unresolved package then the source row shows the package name`() {
        val ui =
            mapper.map(
                WeightDetail(
                    entry = newest,
                    previous = oldest,
                    trend = listOf(oldest, newest),
                    sourceLabel = "com.example.tracker",
                ),
                UnitSystem.METRIC,
            )

        assertThat(ui.rows.first { it.labelKey == 3 }.value).isEqualTo("com.example.tracker")
    }

    @Test
    fun `given a trend then the dashed line is at this entry not the latest`() {
        val middle = entry("m", "2026-08-01", 79.0)
        val ui =
            mapper.map(
                WeightDetail(
                    entry = middle,
                    previous = oldest,
                    trend = listOf(oldest, middle, newest),
                    sourceLabel = "Fitbit",
                ),
                UnitSystem.METRIC,
            )

        // Axis is floor(75-1)=74 to ceil(80+1)=81; the middle entry at 79 is (79-74)/7 of the way up.
        val chart = ui.chart!!
        assertThat(chart.dashedFraction).isEqualTo(((79.0 - 74.0) / 7.0).toFloat())
    }

    @Test
    fun `given the entry then the eyebrow is its long date in capitals`() {
        val ui =
            mapper.map(
                WeightDetail(entry = newest, previous = oldest, trend = listOf(oldest, newest), sourceLabel = "Fitbit"),
                UnitSystem.METRIC,
            )

        assertThat(ui.eyebrow).isEqualTo("TUESDAY, 15 DECEMBER")
    }
}
