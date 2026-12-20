package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.UnitSystem
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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

    private val us = Formatters(FixedLocale(Locale.US), deviceZone = { ZoneId.of("Europe/Madrid") })
    private val es =
        Formatters(FixedLocale(Locale.forLanguageTag("es-ES")), deviceZone = { ZoneId.of("Europe/Madrid") })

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

        assertEquals("Mon", us.dates.dayLabel(date))
        assertEquals("lun", es.dates.dayLabel(date))
    }

    @Test
    fun `given a date then the short date is localized`() {
        val date = LocalDate.of(2026, 12, 4)

        // The pattern is `d MMM` for every locale: day first, because the day is what the card shows.
        assertEquals("4 Dec", us.dates.shortDate(date))
        assertEquals("4 dic", es.dates.shortDate(date))
    }

    @Test
    fun `given bpm then it is a plain number`() {
        assertEquals("72", us.formatBpm(72))
    }

    // ---- phase 11 additions (P11-02) ----

    @Test
    fun `given UTC instant and null offset when shortDateTime then device zone applies`() {
        // 2026-12-19T09:42Z is 10:42 in Madrid (CET, +01:00). The Spanish locale is used because its
        // short date is numeric; the zone, not the locale, is what this test is about.
        val spanish =
            Formatters(FixedLocale(Locale.forLanguageTag("es-ES")), deviceZone = { ZoneId.of("Europe/Madrid") })

        assertEquals("19/12/2026 10:42", spanish.dates.shortDateTime(INSTANT_0942Z, null))
    }

    @Test
    fun `given plus two offset when shortDateTime then the record offset wins over the device zone`() {
        val madrid = Formatters(FixedLocale(Locale.UK), deviceZone = { ZoneId.of("Europe/Madrid") })

        // The record says +02:00, so it prints 11:42 even though the device zone would say 10:42.
        assertEquals("19/12/2026 11:42", madrid.dates.shortDateTime(INSTANT_0942Z, 7200))
    }

    @Test
    fun `given es and US when shortDateTime then each keeps its own date order and both use 24 h`() {
        // 24 h everywhere: a 09:42 that printed 09:42 AM would break the column alignment of a list.
        assertEquals("19/12/2026 09:42", es.dates.shortDateTime(INSTANT_0942Z, 0))
        assertEquals("12/19/2026 09:42", us.dates.shortDateTime(INSTANT_0942Z, 0))
    }

    @Test
    fun `given midnight and 23-59 when time then both are zero-padded HH colon mm`() {
        val midnight = Instant.parse("2026-12-19T00:00:00Z")
        val lastMinute = Instant.parse("2026-12-19T23:59:00Z")

        assertEquals("00:00", us.dates.time(midnight, 0))
        assertEquals("23:59", us.dates.time(lastMinute, 0))
    }

    @Test
    fun `given explicit locale when longDate then the weekday and month are localized`() {
        val instant = Instant.parse("2026-12-18T09:00:00Z")

        assertEquals("Friday, December 18", us.dates.longDate(instant, 0))
        assertEquals("Viernes, 18 de diciembre", es.dates.longDate(instant, 0))
    }

    @Test
    fun `given a plain date when longDate then no instant is involved`() {
        val date = LocalDate.of(2026, 12, 18)

        assertEquals("Friday, December 18", us.dates.longDate(date))
        assertEquals("Viernes, 18 de diciembre", es.dates.longDate(date))
    }

    @Test
    fun `given eight hours thirty six minutes when hourlyDuration then one decimal and no space`() {
        val duration = Duration.ofMinutes(8 * 60 + 36)

        assertEquals("8.6h", us.formatHourlyDuration(duration))
        assertEquals("8,6h", es.formatHourlyDuration(duration))
    }

    @Test
    fun `given a duration rounding down then the decimal follows the locale`() {
        val duration = Duration.ofMinutes(8 * 60 + 34)

        assertEquals("8.6h", us.formatHourlyDuration(duration))
    }

    @Test
    fun `given zero one and one hundred percent when formatPercent then integer and localized separator`() {
        assertEquals("0 %", us.formatPercent(0))
        assertEquals("59 %", us.formatPercent(59))
        assertEquals("100 %", us.formatPercent(100))
        assertEquals("59 %", es.formatPercent(59))
    }

    @Test
    fun `given a rounded percentage then no decimal is printed`() {
        // The formatter takes an Int; this pins that nothing downstream re-adds a fraction.
        assertEquals("38 %", us.formatPercent(38))
    }

    @Test
    fun `given a gain a loss and no change when signedWeight then each has its own form`() {
        assertEquals("+0.3 kg", us.formatSignedWeight(0.34, UnitSystem.METRIC))
        // U+2212, not the hyphen: a hyphen reads as a separator in a value column.
        assertEquals("\u22120.3 kg", us.formatSignedWeight(-0.34, UnitSystem.METRIC))
        assertEquals("0.0 kg", us.formatSignedWeight(0.0, UnitSystem.METRIC))
    }

    @Test
    fun `given imperial units when signedWeight then the unit follows the system`() {
        val formatted = us.formatSignedWeight(1.0, UnitSystem.IMPERIAL)

        assertEquals("+2.2 lb", formatted)
    }

    @Test
    fun `given hour 23 and end 24 when hourRange then it prints 23 00 to 24 00`() {
        assertEquals("23:00\u201324:00", us.dates.hourRange(23, 24))
    }

    @Test
    fun `given an ordinary hour range when hourRange then both ends are zero padded`() {
        assertEquals("09:00\u201310:00", us.dates.hourRange(9, 10))
        assertEquals("00:00\u201301:00", us.dates.hourRange(0, 1))
    }

    @Test
    fun `given a date when listDayLabel then weekday and day and month are uppercase`() {
        val date = LocalDate.of(2026, 12, 17)

        val uk = Formatters(FixedLocale(Locale.UK), deviceZone = { ZoneId.of("Europe/Madrid") })

        assertEquals("THURSDAY 17 DEC", uk.dates.listDayLabel(date))
        assertEquals("JUEVES 17 DIC", es.dates.listDayLabel(date))
    }

    @Test
    fun `given a device zone of Madrid when formatTime sees a null offset then Madrid wins`() {
        val madrid = Formatters(FixedLocale(Locale.UK), deviceZone = { ZoneId.of("Europe/Madrid") })

        assertEquals("10:42", madrid.dates.time(INSTANT_0942Z, null))
        assertEquals("11:42", madrid.dates.time(INSTANT_0942Z, 7200))
    }

    @Test
    fun `given a null offset and a zone with DST when formatting then the instant's own offset is used`() {
        val madrid = Formatters(FixedLocale(Locale.UK), deviceZone = { ZoneId.of("Europe/Madrid") })
        val summer = Instant.parse("2026-07-15T09:42:00Z")

        // July is CEST (+02:00), December is CET (+01:00): the zone, not a fixed offset, decides.
        assertEquals("11:42", madrid.dates.time(summer, null))
        assertEquals("10:42", madrid.dates.time(INSTANT_0942Z, null))
    }

    private companion object {
        val INSTANT_0942Z: Instant = Instant.parse("2026-12-19T09:42:00Z")
    }
}
