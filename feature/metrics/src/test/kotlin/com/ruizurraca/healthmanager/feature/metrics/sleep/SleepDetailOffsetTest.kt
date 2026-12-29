package com.ruizurraca.healthmanager.feature.metrics.sleep

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.SleepDetail
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** The detail shows the night on the record's own clock, not on the device's current one. */
class SleepDetailOffsetTest {
    private object UkLocale : LocaleProvider {
        override fun locale(): Locale = Locale.UK

        override fun region(): String? = "GB"
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val mapper =
        SleepDetailMapper(
            Formatters(UkLocale, deviceZone = { zone }),
            DateFormatters(UkLocale, deviceZone = { zone }),
        )

    @Test
    fun `given a night recorded nine hours ahead then the times are the record's local times`() {
        val start = Instant.parse("2026-12-14T14:00:00Z")

        val ui =
            mapper.map(
                SleepDetail(
                    wakeDate = LocalDate.of(2026, 12, 15),
                    start = start,
                    end = start.plusSeconds(450 * 60),
                    inBed = Duration.ofMinutes(450),
                    duration = Duration.ofMinutes(420),
                    segments = emptyList(),
                    breakdown = emptyMap(),
                    startOffsetSeconds = 9 * 3600,
                    endOffsetSeconds = 9 * 3600,
                ),
            )

        assertThat(ui.times).isEqualTo("23:00 - 06:30")
    }
}
