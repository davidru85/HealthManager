package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlin.test.Test
import kotlin.test.assertEquals

class DomainWiringTest {
    @Test
    fun `given domain module when reading model type then model dependency is exposed`() {
        assertEquals(6, HealthDataType.entries.size)
    }
}
