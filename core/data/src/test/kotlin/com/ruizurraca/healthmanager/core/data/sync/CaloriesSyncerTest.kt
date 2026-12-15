package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesDayValues
import org.junit.Test

/**
 * The calories day row is the whole feature: total is required, active is optional and must never be
 * invented. These are the named rules from P5-05, expressed as pure functions so they hold before
 * any database or SDK is involved.
 */
class CaloriesSyncerTest {
    @Test
    fun `given only active while granted then active is stored and total stays null`() {
        val row =
            CaloriesDayValues.combine(
                previous = null,
                total = null,
                active = 200.0,
                activeGranted = true,
            )

        assertThat(row?.activeKcal).isEqualTo(200.0)
        assertThat(row?.totalKcal).isEqualTo(null)
    }

    @Test
    fun `given total without active permission then the previous active value is preserved`() {
        val row =
            CaloriesDayValues.combine(
                previous = CaloriesDayValues(500.0, 200.0),
                total = 600.0,
                active = null,
                activeGranted = false,
            )

        assertThat(row?.totalKcal).isEqualTo(600.0)
        assertThat(row?.activeKcal).isEqualTo(200.0)
    }

    @Test
    fun `given active granted but no longer returned then active becomes null`() {
        val row =
            CaloriesDayValues.combine(
                previous = CaloriesDayValues(500.0, 200.0),
                total = 500.0,
                active = null,
                activeGranted = true,
            )

        assertThat(row?.activeKcal).isEqualTo(null)
        assertThat(row?.totalKcal).isEqualTo(500.0)
    }

    @Test
    fun `given both values null then the row is deleted instead of storing a zero`() {
        val row =
            CaloriesDayValues.combine(
                previous = CaloriesDayValues(500.0, 200.0),
                total = null,
                active = null,
                activeGranted = true,
            )

        assertThat(row).isEqualTo(null)
    }

    @Test
    fun `given no previous row and no total then nothing is invented`() {
        val row =
            CaloriesDayValues.combine(
                previous = null,
                total = null,
                active = null,
                activeGranted = true,
            )

        assertThat(row).isEqualTo(null)
    }

    @Test
    fun `given a granted total then it wins regardless of active`() {
        val row =
            CaloriesDayValues.combine(
                previous = null,
                total = 900.0,
                active = 300.0,
                activeGranted = true,
            )

        assertThat(row?.totalKcal).isEqualTo(900.0)
        assertThat(row?.activeKcal).isEqualTo(300.0)
    }

    @Test
    fun `given active is not granted then a newly arrived active value is ignored`() {
        val row =
            CaloriesDayValues.combine(
                previous = null,
                total = 100.0,
                active = 50.0,
                activeGranted = false,
            )

        assertThat(row?.activeKcal).isEqualTo(null)
        assertThat(row?.totalKcal).isEqualTo(100.0)
    }
}
