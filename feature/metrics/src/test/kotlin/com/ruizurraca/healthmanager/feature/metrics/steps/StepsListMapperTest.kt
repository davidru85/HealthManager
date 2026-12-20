package com.ruizurraca.healthmanager.feature.metrics.steps

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.testing.TestDates
import org.junit.Test
import java.time.ZoneId
import java.util.Locale

/** The label rule and the number formatting: today and yesterday are words, the rest is a date. */
class StepsListMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private val mapper =
        StepsListMapper(
            Formatters(FixedLocale(Locale.UK), deviceZone = { ZoneId.of("UTC") }),
            today = TestDates.TODAY,
        )

    private fun day(
        offset: Long,
        total: Long,
    ) = DailySteps(TestDates.TODAY.minusDays(offset), total = total, computedAt = TestDates.NOW)

    @Test
    fun `given a day total when mapping then the row shows the grouped number`() {
        val row = mapper.rows(listOf(day(0, 1234))).single()

        assertThat(row.value).isEqualTo("1,234")
    }

    @Test
    fun `given today and yesterday when mapping then words are used instead of the weekday`() {
        val rows = mapper.rows(listOf(day(0, 1), day(1, 2)))

        assertThat(rows.map { it.label }).isEqualTo(listOf(StepDayLabel.Today, StepDayLabel.Yesterday))
    }

    @Test
    fun `given a day older than yesterday then the label is weekday day and month`() {
        val row = mapper.rows(listOf(day(2, 1))).single()

        // 2026-12-13 is a Sunday; the label is uppercased by the formatter itself.
        assertThat(row.label).isEqualTo(StepDayLabel.Weekday("SUNDAY 13 DEC"))
    }

    @Test
    fun `given any day when mapping then the numeric date is the short date`() {
        val row = mapper.rows(listOf(day(2, 1))).single()

        assertThat(row.numericDate).isEqualTo("13 Dec")
    }

    @Test
    fun `given a real zero day when mapping then the value is zero`() {
        val row = mapper.rows(listOf(day(0, 0))).single()

        assertThat(row.value).isEqualTo("0")
    }

    @Test
    fun `given the unit question when mapping then no row carries a unit`() {
        // Q13=A: the unit is printed once by the screen header, never repeated per row.
        val rows = mapper.rows(listOf(day(0, 5), day(1, 6)))

        assertThat(rows.map { it.date }).isEqualTo(listOf(TestDates.TODAY, TestDates.TODAY.minusDays(1)))
    }
}
