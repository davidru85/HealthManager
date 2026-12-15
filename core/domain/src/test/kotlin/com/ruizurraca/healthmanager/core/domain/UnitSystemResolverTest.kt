package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.model.UnitSystem
import org.junit.Test
import kotlin.test.assertEquals

/** Region, not language: `en_GB` is metric and `en_US` is imperial. */
class UnitSystemResolverTest {
    private val resolver = UnitSystemResolver()

    @Test
    fun `given an override then it wins over the region`() {
        assertEquals(UnitSystem.IMPERIAL, resolver.resolve(UnitSystem.IMPERIAL, "ES"))
        assertEquals(UnitSystem.METRIC, resolver.resolve(UnitSystem.METRIC, "US"))
    }

    @Test
    fun `given the united states then imperial`() {
        assertEquals(UnitSystem.IMPERIAL, resolver.resolve(null, "US"))
    }

    @Test
    fun `given the united kingdom then metric`() {
        // A common bug: guessing imperial from the language instead of the region.
        assertEquals(UnitSystem.METRIC, resolver.resolve(null, "GB"))
    }

    @Test
    fun `given spain then metric`() {
        assertEquals(UnitSystem.METRIC, resolver.resolve(null, "ES"))
    }

    @Test
    fun `given liberia or myanmar then imperial`() {
        assertEquals(UnitSystem.IMPERIAL, resolver.resolve(null, "LR"))
        assertEquals(UnitSystem.IMPERIAL, resolver.resolve(null, "MM"))
    }

    @Test
    fun `given a lowercase region then it is normalised`() {
        assertEquals(UnitSystem.IMPERIAL, resolver.resolve(null, "us"))
    }

    @Test
    fun `given a blank or null region then metric is the default`() {
        assertEquals(UnitSystem.METRIC, resolver.resolve(null, ""))
        assertEquals(UnitSystem.METRIC, resolver.resolve(null, "  "))
        assertEquals(UnitSystem.METRIC, resolver.resolve(null, null))
    }
}
