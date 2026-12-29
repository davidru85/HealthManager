package com.ruizurraca.healthmanager.feature.calories.calories

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.HourlyCalories
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import kotlin.test.Test

/** IB-09: the date order of an hour caption follows the regional settings. */
class CaloriesListDateLocaleTest {
    private object UsLocale : LocaleProvider {
        override fun locale(): Locale = Locale.US

        override fun region(): String? = "US"
    }

    private object Labels : CaloriesLabels {
        override fun totalHour(): Int = 1

        override fun activeHour(): Int = 2

        override fun text(key: Int): String = "label"
    }

    private val zone = ZoneId.of("America/New_York")

    @Test
    fun `given a US locale then the caption puts the month first`() {
        val mapper =
            CaloriesListMapper(
                Formatters(UsLocale, deviceZone = { zone }),
                DateFormatters(UsLocale, deviceZone = { zone }),
                Labels,
            )
        val date = LocalDate.of(2026, 12, 15)

        val row =
            mapper
                .rows(
                    listOf(
                        HourlyCalories(
                            bucketStartEpochMs = date.atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
                            date = date,
                            hour = 9,
                            utcOffsetSeconds = 0,
                            totalKcal = 100.0,
                            activeKcal = null,
                        ),
                    ),
                ).single()

        assertThat(row.caption).isEqualTo("12/15/2026 09:00\u201310:00")
    }
}
