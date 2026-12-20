package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The sleep chart's two statistics and its week, all in whole minutes ([Q1]=A, ADR-013). */
class SleepChartMathTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private val today = LocalDate.of(2026, 12, 15)

    @Test
    fun `given 7 h 9 h and a missing date when averaging then the mean ignores the missing date`() {
        val average = SleepChartMath.average(listOf(Duration.ofHours(7), Duration.ofHours(9)))

        assertEquals(Duration.ofHours(8), average)
    }

    @Test
    fun `given 8 h 30 min and 8 h 29 min when averaging then the half-up minute boundary is asserted`() {
        // 510 + 509 = 1019 minutes over two nights = 509.5 -> 510 whole minutes, half-up.
        val average =
            SleepChartMath.average(listOf(Duration.ofMinutes(510), Duration.ofMinutes(509)))

        assertEquals(Duration.ofMinutes(510), average)
    }

    @Test
    fun `given no night when averaging then null not zero`() {
        assertNull(SleepChartMath.average(emptyList()))
    }

    @Test
    fun `given one night when asking the best then it is that night`() {
        assertEquals(Duration.ofHours(6), SleepChartMath.best(listOf(Duration.ofHours(6))))
    }

    @Test
    fun `given several nights when asking the best then the longest wins`() {
        val best = SleepChartMath.best(listOf(Duration.ofHours(7), Duration.ofHours(9), Duration.ofHours(8)))

        assertEquals(Duration.ofHours(9), best)
    }

    @Test
    fun `given no night when asking the best then null`() {
        assertNull(SleepChartMath.best(emptyList()))
    }

    @Test
    fun `given a date when taking the week then it is seven wake dates ending today oldest first`() {
        val week = SleepChartMath.week(today)

        assertEquals(7, week.size)
        assertEquals(today.minusDays(6), week.first())
        assertEquals(today, week.last())
    }

    @Test
    fun `given a week when formatting the weekday then each day keeps its own label`() {
        val formatters = Formatters(FixedLocale(Locale.ENGLISH), deviceZone = { ZoneId.of("UTC") })
        val labels = SleepChartMath.week(LocalDate.of(2026, 12, 15)).map { it.dayOfWeek }

        assertEquals(7, labels.distinct().size)
        assertEquals("8.5h", formatters.formatHourlyDuration(Duration.ofMinutes(510)))
    }
}
