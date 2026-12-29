package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.HeartRateDay
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.testing.TestDates
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** The hero's date, average and range, and the empty day. */
class HeartRateDayMapperTest {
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
        HeartRateDayMapper(
            Formatters(FixedLocale(Locale.UK), deviceZone = { zone }),
            DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone }),
            Labels,
        )

    private val date = LocalDate.of(2026, 12, 15)

    private fun day(summary: HeartRateDaily?) = HeartRateDay(date, summary, range = null)

    @Test
    fun `given a stored summary then the average and the range are formatted`() {
        val ui =
            mapper.map(
                day(
                    HeartRateDaily(date, 60, 72, 110, null, 42, TestDates.NOW),
                ),
            )

        assertThat(ui.average).isEqualTo("72 bpm")
        assertThat(ui.range).isEqualTo("60\u2013110 bpm")
    }

    @Test
    fun `given the date then the header uses its long form`() {
        val ui = mapper.map(day(HeartRateDaily(date, 60, 72, 110, null, 42, TestDates.NOW)))

        assertThat(ui.longDate).isEqualTo("Tuesday, 15 December")
    }

    @Test
    fun `given a resting-only day then the hero carries the resting value and no average`() {
        // P5-14 writes a row for a day that has resting readings and no samples; the detail must show
        // that value instead of pretending the day is empty.
        val ui =
            mapper.map(
                day(
                    HeartRateDaily(
                        date,
                        null,
                        null,
                        null,
                        restingBpm = 58,
                        samplesCount = 0,
                        computedAt = TestDates.NOW,
                    ),
                ),
            )

        assertThat(ui.resting).isEqualTo("58 bpm")
        assertThat(ui.average).isNull()
        assertThat(ui.range).isNull()
        assertThat(ui.samples).isNull()
    }

    @Test
    fun `given a day without a summary then the hero has no figures`() {
        val ui = mapper.map(day(null))

        assertThat(ui.average).isNull()
        assertThat(ui.range).isNull()
        assertThat(ui.resting).isNull()
    }
}
