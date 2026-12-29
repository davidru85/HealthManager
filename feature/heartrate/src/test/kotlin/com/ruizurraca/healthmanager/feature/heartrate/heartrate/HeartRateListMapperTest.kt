package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.testing.TestDates
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** The day label, the range from the existing copy, the count, and the resting line while null. */
class HeartRateListMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private object Labels : HeartRateListLabels {
        override fun unit(): String = "bpm"

        override fun range(
            min: String,
            max: String,
        ): String = "$min\u2013$max bpm"

        override fun samples(count: String): String = "$count readings"
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val mapper =
        HeartRateListMapper(
            Formatters(FixedLocale(Locale.UK), deviceZone = { zone }),
            DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone }),
            Labels,
        )

    private fun day(
        date: LocalDate,
        resting: Int? = null,
    ) = HeartRateDaily(
        date = date,
        minBpm = 60,
        avgBpm = 72,
        maxBpm = 110,
        restingBpm = resting,
        samplesCount = 42,
        computedAt = TestDates.NOW,
    )

    @Test
    fun `given a daily row then the average the range and the count are formatted`() {
        val row = mapper.rows(listOf(day(LocalDate.of(2026, 12, 15)))).single()

        assertThat(row.average).isEqualTo("72 bpm")
        assertThat(row.range).isEqualTo("60\u2013110 bpm")
        assertThat(row.samples).isEqualTo("42 readings")
    }

    @Test
    fun `given a null resting value when mapping then no resting line is composed`() {
        val row = mapper.rows(listOf(day(LocalDate.of(2026, 12, 15)))).single()

        assertThat(row.resting).isNull()
    }

    @Test
    fun `given a day with resting readings and no samples then the count line is not composed`() {
        // P5-14 writes a row for a resting-only day: no samples, so null min/avg/max and count 0.
        // "0 readings" is not a fact about the day; it is the absence of the series that carries one.
        val restingOnly =
            HeartRateDaily(
                date = LocalDate.of(2026, 12, 15),
                minBpm = null,
                avgBpm = null,
                maxBpm = null,
                restingBpm = 58,
                samplesCount = 0,
                computedAt = TestDates.NOW,
            )
        val row = mapper.rows(listOf(restingOnly)).single()

        assertThat(row.samples).isNull()
        assertThat(row.resting).isEqualTo("58 bpm")
        assertThat(row.average).isNull()
    }

    @Test
    fun `given a resting value when mapping then the line appears without another change`() {
        val row = mapper.rows(listOf(day(LocalDate.of(2026, 12, 15), resting = 58))).single()

        assertThat(row.resting).isEqualTo("58 bpm")
    }

    @Test
    fun `given today then the day label is the list label for that date`() {
        val row = mapper.rows(listOf(day(LocalDate.of(2026, 12, 15)))).single()

        assertThat(row.dayLabel).isEqualTo("TUESDAY 15 DEC")
    }
}
