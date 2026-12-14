package com.ruizurraca.healthmanager.core.data

import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlin.test.Test
import kotlin.test.assertEquals

class DataWiringTest {
    @Test
    fun `given the data module when reading the model enum then the module graph resolves`() {
        assertEquals(6, HealthDataType.entries.size)
    }
}
