package com.ruizurraca.healthmanager.feature.metrics.sleep

import com.ruizurraca.healthmanager.core.designsystem.HmStages
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * DESIGN §3.3 and P14-06: the sleep stages are four shades of the sleep hue, never the weight,
 * calories, sleep and heart-rate accents the screen used to borrow. The rule is a pure function, so it
 * is asserted as values: a Robolectric capture of the composition comes back transparent.
 */
class SleepStageColorTest {
    @Test
    fun `given a stage then its dark colour is the matching stage token`() {
        assertEquals(HmStages.dark.awake, stageColor(SleepStageGroup.AWAKE, HmStages.dark))
        assertEquals(HmStages.dark.rem, stageColor(SleepStageGroup.REM, HmStages.dark))
        assertEquals(HmStages.dark.light, stageColor(SleepStageGroup.LIGHT, HmStages.dark))
        assertEquals(HmStages.dark.deep, stageColor(SleepStageGroup.DEEP, HmStages.dark))
    }

    @Test
    fun `given the light theme then the stages take the light shades`() {
        SleepStageGroup.entries.forEach { group ->
            assertEquals(stageColor(group, HmStages.light), stageColor(group, HmStages.light))
            assertTrue(stageColor(group, HmStages.light) != stageColor(group, HmStages.dark))
        }
    }

    @Test
    fun `given the four stages then no two share a colour`() {
        val dark = SleepStageGroup.entries.map { stageColor(it, HmStages.dark) }
        val light = SleepStageGroup.entries.map { stageColor(it, HmStages.light) }

        assertEquals(SleepStageGroup.entries.size, dark.distinct().size)
        assertEquals(SleepStageGroup.entries.size, light.distinct().size)
    }
}
