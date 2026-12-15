package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.UnitSystem
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.util.Locale
import kotlin.test.assertEquals

/** Grouping, decimals and date labels for two locales in one run, with no default locale in play. */
class FormattersTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private val us = Formatters(FixedLocale(Locale.US))
    private val es = Formatters(FixedLocale(Locale.forLanguageTag("es-ES")))

    @Test
    fun `given a large steps count then it is grouped and whole`() {
        assertEquals("1,234", us.formatSteps(1234))
        assertEquals("1.234", es.formatSteps(1234))
    }

    @Test
    fun `given zero steps then it formats as a real zero`() {
        assertEquals("0", us.formatSteps(0))
    }

    @Test
    fun `given kcal then there are no decimals`() {
        assertEquals("501", us.formatKcal(500.6))
    }

    @Test
    fun `given a weight in metric then one decimal and kg`() {
        assertEquals("72.4 kg", us.formatWeight(72.4, UnitSystem.METRIC))
        assertEquals("72,4 kg", es.formatWeight(72.4, UnitSystem.METRIC))
    }

    @Test
    fun `given a weight in imperial then one decimal and lb`() {
        assertEquals("159.6 lb", us.formatWeight(72.4, UnitSystem.IMPERIAL))
    }

    @Test
    fun `given a distance then one decimal and the right unit`() {
        assertEquals("1.0 km", us.formatDistance(1000.0, UnitSystem.METRIC))
        assertEquals("0.6 mi", us.formatDistance(1000.0, UnitSystem.IMPERIAL))
    }

    @Test
    fun `given durations then the shape follows the design`() {
        assertEquals("7 h 12 min", us.formatDuration(Duration.ofMinutes(432)))
        assertEquals("45 min", us.formatDuration(Duration.ofMinutes(45)))
        assertEquals("0 min", us.formatDuration(Duration.ZERO))
    }

    @Test
    fun `given exactly one hour then the minutes are kept`() {
        // "1 h" alone would look like a value that lost its minutes.
        assertEquals("1 h 0 min", us.formatDuration(Duration.ofHours(1)))
    }

    @Test
    fun `given fifty nine minutes then it stays in minutes`() {
        assertEquals("59 min", us.formatDuration(Duration.ofMinutes(59)))
    }

    @Test
    fun `given seventy two hours then hours are not converted to days`() {
        // A duration that silently becomes "3 d" would surprise anyone reading a session length.
        assertEquals("72 h 0 min", us.formatDuration(Duration.ofHours(72)))
    }

    @Test
    fun `given a date then the day label is localized`() {
        val date = LocalDate.of(2026, 12, 7)

        assertEquals("Mon", us.dayLabel(date))
        assertEquals("lun", es.dayLabel(date))
    }

    @Test
    fun `given a date then the short date is localized`() {
        val date = LocalDate.of(2026, 12, 4)

        // The pattern is `d MMM` for every locale: day first, because the day is what the card shows.
        assertEquals("4 Dec", us.shortDate(date))
        assertEquals("4 dic", es.shortDate(date))
    }

    @Test
    fun `given bpm then it is a plain number`() {
        assertEquals("72", us.formatBpm(72))
    }
}
