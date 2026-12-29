package com.ruizurraca.healthmanager.feature.calories.calories

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.HourlyCalories
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test

/** `[Q3]=A` on both sides, the `--` rule, the 24:00 caption and the current partial hour. */
class CaloriesListMapperTest {
    private class FixedLocale(
        private val locale: Locale,
    ) : LocaleProvider {
        override fun locale(): Locale = locale

        override fun region(): String? = locale.country
    }

    private object Labels : CaloriesLabels {
        override fun totalHour(): Int = 1

        override fun activeHour(): Int = 2

        override fun text(key: Int): String = if (key == 1) "Total" else "Active"
    }

    private val zone = ZoneId.of("Europe/Madrid")
    private val mapper =
        CaloriesListMapper(
            Formatters(FixedLocale(Locale.UK), deviceZone = { zone }),
            DateFormatters(FixedLocale(Locale.UK), deviceZone = { zone }),
            Labels,
        )

    private fun hour(
        h: Int,
        total: Double? = 100.0,
        active: Double? = null,
        date: LocalDate = LocalDate.of(2026, 12, 15),
    ) = HourlyCalories(
        bucketStartEpochMs = date.atTime(h, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli(),
        date = date,
        hour = h,
        utcOffsetSeconds = 0,
        totalKcal = total,
        activeKcal = active,
    )

    @Test
    fun `given only active for an hour when mapping then main is dash and secondary is the active figure`() {
        val row = mapper.rows(listOf(hour(9, total = null, active = 80.0))).single()

        assertThat(row.main).isEqualTo("--")
        assertThat(row.secondary).isEqualTo("Active 80 kcal")
    }

    @Test
    fun `given Q3 A then the total figure is main and active is secondary`() {
        val row = mapper.rows(listOf(hour(9, total = 300.0, active = 120.0))).single()

        assertThat(row.main).isEqualTo("300 kcal")
        assertThat(row.secondary).isEqualTo("Active 120 kcal")
    }

    @Test
    fun `given a total and no active then there is no secondary line`() {
        assertThat(mapper.rows(listOf(hour(9, total = 300.0))).single().secondary).isNull()
    }

    @Test
    fun `given the 23 row then the caption ends at 24_00`() {
        val row = mapper.rows(listOf(hour(23))).single()

        assertThat(row.caption).isEqualTo("15/12/2026 23:00\u201324:00")
    }

    @Test
    fun `given the current hour then the partial value is shown`() {
        val row = mapper.rows(listOf(hour(12, total = 45.0))).single()

        assertThat(row.main).isEqualTo("45 kcal")
    }

    @Test
    fun `given a repeated local hour then the two keys differ`() {
        val first = hour(2)
        val second = first.copy(bucketStartEpochMs = first.bucketStartEpochMs + 3_600_000)

        val rows = mapper.rows(listOf(second, first))

        assertThat(rows[0].key).isNotEqualTo(rows[1].key)
    }

    @Test
    fun `given an hour then the key is its start instant`() {
        assertThat(mapper.rows(listOf(hour(9))).single().key).isEqualTo(hour(9).bucketStartEpochMs.toString())
    }
}
