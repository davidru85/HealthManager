package com.ruizurraca.healthmanager.feature.metrics.sleep

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.SleepListContent
import com.ruizurraca.healthmanager.core.domain.usecase.SleepListEntry
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** The sleep list's strings: one decimal hours on the chart, a session's own duration on its card. */
class SleepListMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val formatters = Formatters(FixedLocale(Locale.UK), deviceZone = { zone })
    private val dates = DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone })
    private val mapper = SleepListMapper(formatters, dates)
    private val today = LocalDate.of(2026, 12, 15)

    private fun entry(
        id: String,
        start: String,
        end: String,
        isNap: Boolean = false,
        startOffset: Int? = 3600,
        endOffset: Int? = 3600,
    ) = SleepListEntry(
        sessionId = id,
        start = Instant.parse(start),
        end = Instant.parse(end),
        startOffsetSeconds = startOffset,
        endOffsetSeconds = endOffset,
        duration = Duration.between(Instant.parse(start), Instant.parse(end)),
        isNap = isNap,
    )

    private fun content(
        nights: Map<LocalDate, Duration> = emptyMap(),
        entries: List<SleepListEntry> = listOf(entry("a", "2026-12-14T22:00:00Z", "2026-12-15T06:15:00Z")),
    ) = SleepListContent(week = (6L downTo 0L).map { today.minusDays(it) }, nights = nights, entries = entries)

    @Test
    fun `given a merged night when mapping then one bar carries its asleep time and weekday`() {
        val ui = mapper.map(content(nights = mapOf(today to Duration.ofMinutes(516))))

        // P14-05 formatting change 2: the figure above a bar keeps the one-decimal hours.
        val bar = ui.chart!!.bars.single { it.asleepMinutes != null }
        assertThat(bar.hours).isEqualTo("8.6h")
        assertThat(bar.asleepMinutes).isEqualTo(516L)
        assertThat(bar.weekday).isEqualTo("Tue")
        assertThat(bar.date).isEqualTo(today)
    }

    @Test
    fun `given a date without a night when mapping then its slot stays empty`() {
        // DESIGN §12: seven slots, one per wake date; a night without data draws nothing but still
        // occupies its weekday below, so the seven columns never shift.
        val ui = mapper.map(content(nights = mapOf(today.minusDays(2) to Duration.ofHours(7))))

        val bars = ui.chart!!.bars
        assertThat(bars.size).isEqualTo(7)
        assertThat(bars.count { it.asleepMinutes == null }).isEqualTo(6)
        val night = bars.single { it.asleepMinutes != null }
        assertThat(night.date).isEqualTo(today.minusDays(2))
        assertThat(night.hours).isEqualTo("7.0h")
    }

    @Test
    fun `given no night in the week then the chart is null and the rows stay`() {
        val ui = mapper.map(content())

        assertThat(ui.chart).isNull()
        assertThat(ui.rows.size).isEqualTo(1)
    }

    @Test
    fun `given the average and the best when mapping then both are hours and minutes`() {
        // P14-05 formatting change 1: the statistics under the chart read `7 h 5 min`, not `7.1h`.
        val ui =
            mapper.map(
                content(
                    nights =
                        mapOf(
                            today.minusDays(1) to Duration.ofHours(7).plusMinutes(5),
                            today to Duration.ofHours(9),
                        ),
                ),
            )

        val chart = ui.chart ?: error("a window with data has a chart")
        assertThat(chart.average).isEqualTo("8 h 3 min")
        assertThat(chart.best).isEqualTo("9 h 0 min")
    }

    @Test
    fun `given a 23 00 session ending 07 15 then the duration is the session's own 8 h 15 min`() {
        val ui = mapper.map(content(entries = listOf(entry("a", "2026-12-14T22:00:00Z", "2026-12-15T06:15:00Z"))))

        assertThat(ui.rows.single().duration).isEqualTo("8 h 15 min")
    }

    @Test
    fun `given both timestamps then each carries its own offset`() {
        // Madrid is UTC+1 in December: 22:00Z is 23:00 local, 06:15Z is 07:15 local.
        val ui = mapper.map(content(entries = listOf(entry("a", "2026-12-14T22:00:00Z", "2026-12-15T06:15:00Z"))))

        assertThat(ui.rows.single().times).isEqualTo("14/12/2026 23:00 \u2192 15/12/2026 07:15")
    }

    @Test
    fun `given a nap then the row is labelled NAP`() {
        val ui =
            mapper.map(
                content(
                    entries = listOf(entry("nap", "2026-12-15T13:00:00Z", "2026-12-15T13:40:00Z", isNap = true)),
                ),
            )

        assertThat(ui.rows.single().label).isEqualTo(SleepRowLabel.NAP)
    }

    @Test
    fun `given a night then the row is labelled NIGHT`() {
        val ui = mapper.map(content())

        assertThat(ui.rows.single().label).isEqualTo(SleepRowLabel.NIGHT)
    }
}
