package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class EngineTestRigGrantTest {
    @Test
    fun `given the required permission granted then every class of the type is readable`() {
        EngineTestRig().use { rig ->
            rig.fake.grants = HealthPermissions.required(HealthDataType.HEART_RATE) +
                HealthPermissions.BACKGROUND

            assertEquals(
                setOf(HcRecordClass.HEART_RATE, HcRecordClass.RESTING_HEART_RATE),
                rig.readableClasses(HealthDataType.HEART_RATE),
            )
        }
    }

    @Test
    fun `given only the optional permission granted then no class is readable`() {
        EngineTestRig().use { rig ->
            rig.fake.grants = HealthPermissions.optional(HealthDataType.HEART_RATE)

            assertEquals(emptySet(), rig.readableClasses(HealthDataType.HEART_RATE))
        }
    }
}
