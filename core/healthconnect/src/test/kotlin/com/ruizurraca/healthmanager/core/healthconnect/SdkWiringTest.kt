package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.records.StepsRecord
import kotlin.test.Test
import kotlin.test.assertEquals

class SdkWiringTest {
    @Test
    fun `given the health connect client artifact when reading the steps record name then the sdk resolves`() {
        assertEquals("StepsRecord", StepsRecord::class.java.simpleName)
    }
}
