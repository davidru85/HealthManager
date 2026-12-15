package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.domain.format.Conversions
import org.junit.Test
import kotlin.test.assertEquals

/** Raw conversions are unrounded; only the formatter rounds. The tolerance is the test's, not the API's. */
class ConversionsTest {
    private val tolerance = 1e-9

    @Test
    fun `given a weight in kilograms then the pounds value uses the exact international factor`() {
        // 1 kg = 2.2046226218487757 lb exactly (international avoirdupois pound).
        // The spec quotes 159.613138321 for 72.4 kg; the exact factor gives 159.61467782185136,
        // a 0.0015 lb difference that is invisible at the one decimal the UI shows but real in the
        // raw conversion. The raw value is what this test pins; the formatter is pinned separately.
        assertEquals(159.61467782185136, Conversions.kgToLb(72.4), tolerance)
    }

    @Test
    fun `given a distance in metres then the miles value is exact`() {
        assertEquals(0.621371192, Conversions.metersToMiles(1000.0), tolerance)
    }

    @Test
    fun `given zero then both conversions are zero`() {
        assertEquals(0.0, Conversions.kgToLb(0.0), tolerance)
        assertEquals(0.0, Conversions.metersToMiles(0.0), tolerance)
    }
}
