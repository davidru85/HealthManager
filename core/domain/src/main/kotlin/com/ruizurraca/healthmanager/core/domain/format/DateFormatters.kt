package com.ruizurraca.healthmanager.core.domain.format

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Every user-visible date and time, in the injected locale and in the record's own offset.
 *
 * Kept apart from [Formatters] because the two answer different questions (a calendar versus a quantity)
 * and because a single class holding both passes detekt's function budget and stops being readable.
 * Reached through `Formatters.dates`, so a screen injects one object and not two.
 *
 * [deviceZone] is consulted **only** when a record carries no offset of its own. It is a function, not a
 * value, so travel and a DST change are seen without rebuilding this object.
 */
class DateFormatters(
    private val localeProvider: LocaleProvider,
    private val deviceZone: () -> ZoneId,
) {
    /** `Mon`, in the injected locale; the pattern is fixed so the label cannot drift by region. */
    fun dayLabel(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("EEE", localeProvider.locale()))

    /** `4 Dec` — short, unambiguous with the day label beside it, and localized. */
    fun shortDate(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMM", localeProvider.locale()))

    /**
     * `THURSDAY 17 DEC` — the list row's eyebrow. The result is uppercased with [Locale.ROOT]: a Turkish
     * `i` would otherwise uppercase to `İ` inside a date.
     */
    fun listDayLabel(date: LocalDate): String =
        date
            .format(DateTimeFormatter.ofPattern("EEEE d MMM", localeProvider.locale()))
            .uppercase(Locale.ROOT)

    /**
     * `19/12/2026 09:42` in Spain, `12/19/2026 09:42` in the US: the date order is the locale's, the time
     * is 24 h everywhere, and the year is always four digits.
     *
     * The pattern is derived from the locale's own SHORT date pattern rather than hard-coded, so a US
     * reader is not shown a Spanish column of months and a Spanish reader is not shown `12/19`.
     */
    fun shortDateTime(
        instant: Instant,
        offsetSeconds: Int?,
    ): String = instant.atZone(zoneOf(offsetSeconds)).format(shortDateTimeFormatter())

    /** `Friday, December 18` for an instant, in its own offset when it has one. */
    fun longDate(
        instant: Instant,
        offsetSeconds: Int?,
    ): String = capitalised(instant.atZone(zoneOf(offsetSeconds)).format(longDateFormatter()))

    /** `Friday, December 18` for a plain date: no instant, no zone, no DST question. */
    fun longDate(date: LocalDate): String = capitalised(date.format(longDateFormatter()))

    /** `HH:mm`, always 24 h and zero-padded: `09:42`, never `9:42`. */
    fun time(
        instant: Instant,
        offsetSeconds: Int?,
    ): String = instant.atZone(zoneOf(offsetSeconds)).format(DateTimeFormatter.ofPattern(TIME, localeProvider.locale()))

    /** `15/12/2026` in the UK, `12/15/2026` in the US: the locale's order with a four-digit year. */
    fun numericDate(date: LocalDate): String {
        val locale = localeProvider.locale()
        val localized =
            DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                FormatStyle.SHORT,
                null,
                IsoChronology.INSTANCE,
                locale,
            )
        return date.format(DateTimeFormatter.ofPattern(localized.replace(TWO_DIGIT_YEAR, FOUR_DIGIT_YEAR), locale))
    }

    /** `13:00–14:00`, and `23:00–24:00` for the last hour of a day. */
    fun hourRange(
        startHour: Int,
        endHourExclusive: Int,
    ): String = "${hourToClock(startHour)}\u2013${hourToClock(endHourExclusive)}"

    private fun zoneOf(offsetSeconds: Int?): ZoneId =
        offsetSeconds?.let { ZoneOffset.ofTotalSeconds(it) } ?: deviceZone()

    /**
     * `Thursday, 17 December` (en-GB), `Thursday, December 17` (en-US), `Jueves, 17 de diciembre` (es-ES).
     *
     * Built from the locale's FULL pattern with the year field removed, not from a fixed pattern: the
     * connector words (`de`) and the field order are CLDR's, and only the year is dropped because these
     * headings already sit inside a dated screen.
     */
    private fun longDateFormatter(): DateTimeFormatter {
        val locale = localeProvider.locale()
        val full =
            DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                FormatStyle.FULL,
                null,
                IsoChronology.INSTANCE,
                locale,
            )
        return DateTimeFormatter.ofPattern(full.replace(TRAILING_YEAR, ""), locale)
    }

    /**
     * The locale's SHORT date pattern with a four-digit year, then `HH:mm`.
     *
     * `getLocalizedDateTimePattern` is the only API that yields the locale's own field order without
     * shipping 60 patterns; the year is widened by hand because several CLDR locales use `yy` in SHORT,
     * and a two-digit year in a list of health records reads as a typo.
     */
    private fun shortDateTimeFormatter(): DateTimeFormatter {
        val locale = localeProvider.locale()
        val localized =
            DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                FormatStyle.SHORT,
                null,
                IsoChronology.INSTANCE,
                locale,
            )
        return DateTimeFormatter.ofPattern("${localized.replace(TWO_DIGIT_YEAR, FOUR_DIGIT_YEAR)} $TIME", locale)
    }

    /** CLDR gives `viernes`; a sentence or a heading starts with a capital in our design. */
    private fun capitalised(text: String): String =
        text.replaceFirstChar { if (it.isLowerCase()) it.titlecase(localeProvider.locale()) else it.toString() }

    private fun hourToClock(hour: Int): String = "%02d:00".format(Locale.ROOT, hour)
}

private val TRAILING_YEAR = Regex(""",?\s*(?:'de'\s*)?y+$""")
private const val TWO_DIGIT_YEAR = "yy"
private const val FOUR_DIGIT_YEAR = "yyyy"
private const val TIME = "HH:mm"
