package com.ruizurraca.healthmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class HealthDataTypeTest {
    @Test
    fun `given the enum when listing entries then the six supported types exist in order`() {
        val expected =
            listOf(
                HealthDataType.STEPS,
                HealthDataType.EXERCISE,
                HealthDataType.SLEEP,
                HealthDataType.WEIGHT,
                HealthDataType.HEART_RATE,
                HealthDataType.CALORIES,
            )

        assertEquals(expected, HealthDataType.entries)
    }
}
