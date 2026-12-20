package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.SleepStageType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** `[Q10]=B`: four groups, exhaustive over `SleepStageType`, and no fifth one. */
class SleepStageGroupingTest {
    @Test
    fun `given every SleepStageType when grouping then the result is never null`() {
        SleepStageType.entries.forEach { assertNotNull(SleepStageGrouping.of(it)) }
    }

    @Test
    fun `given SLEEPING when grouping then it is LIGHT`() {
        assertEquals(SleepStageGroup.LIGHT, SleepStageGrouping.of(SleepStageType.SLEEPING))
    }

    @Test
    fun `given UNKNOWN when grouping then it is LIGHT`() {
        assertEquals(SleepStageGroup.LIGHT, SleepStageGrouping.of(SleepStageType.UNKNOWN))
    }

    @Test
    fun `given awake variants when grouping then all three are AWAKE`() {
        assertEquals(SleepStageGroup.AWAKE, SleepStageGrouping.of(SleepStageType.AWAKE))
        assertEquals(SleepStageGroup.AWAKE, SleepStageGrouping.of(SleepStageType.AWAKE_IN_BED))
        assertEquals(SleepStageGroup.AWAKE, SleepStageGrouping.of(SleepStageType.OUT_OF_BED))
    }

    @Test
    fun `given REM LIGHT and DEEP when grouping then each keeps its own group`() {
        assertEquals(SleepStageGroup.REM, SleepStageGrouping.of(SleepStageType.REM))
        assertEquals(SleepStageGroup.LIGHT, SleepStageGrouping.of(SleepStageType.LIGHT))
        assertEquals(SleepStageGroup.DEEP, SleepStageGrouping.of(SleepStageType.DEEP))
    }

    @Test
    fun `given the four groups then their order is the screen's top to bottom`() {
        assertEquals(
            listOf(SleepStageGroup.AWAKE, SleepStageGroup.REM, SleepStageGroup.LIGHT, SleepStageGroup.DEEP),
            SleepStageGroup.entries,
        )
    }
}
