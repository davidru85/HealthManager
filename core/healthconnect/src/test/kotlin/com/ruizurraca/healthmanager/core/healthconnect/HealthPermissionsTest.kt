package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import kotlin.test.Test
import kotlin.test.assertEquals

class HealthPermissionsTest {
    @Test
    fun `given each type when asking for required permissions then only the primary one is returned`() {
        assertEquals(
            setOf(HealthPermission.getReadPermission(StepsRecord::class)),
            HealthPermissions.required(HealthDataType.STEPS),
        )
        assertEquals(
            setOf(HealthPermission.getReadPermission(HeartRateRecord::class)),
            HealthPermissions.required(HealthDataType.HEART_RATE),
        )
        assertEquals(
            setOf(HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)),
            HealthPermissions.required(HealthDataType.CALORIES),
        )
    }

    @Test
    fun `given optional permissions then only heart rate and calories have one`() {
        assertEquals(
            setOf(HealthPermission.getReadPermission(RestingHeartRateRecord::class)),
            HealthPermissions.optional(HealthDataType.HEART_RATE),
        )
        assertEquals(
            setOf(HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)),
            HealthPermissions.optional(HealthDataType.CALORIES),
        )
        assertEquals(emptySet(), HealthPermissions.optional(HealthDataType.STEPS))
    }

    @Test
    fun `given a request with flags then the strings include them`() {
        val request =
            HealthPermissionRequest(
                types = setOf(HealthDataType.STEPS),
                includeBackground = true,
                includeHistory = true,
            )

        val permissions = HealthPermissions.forRequest(request)

        assertEquals(
            setOf(
                HealthPermission.getReadPermission(StepsRecord::class),
                HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND,
                HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY,
            ),
            permissions,
        )
    }

    @Test
    fun `given includeOptional false then optional permissions are omitted`() {
        val request =
            HealthPermissionRequest(
                types = setOf(HealthDataType.HEART_RATE),
                includeOptional = false,
            )

        assertEquals(
            setOf(HealthPermission.getReadPermission(HeartRateRecord::class)),
            HealthPermissions.forRequest(request),
        )
    }

    @Test
    fun `given all then every required optional and cross-cutting permission is present`() {
        val all = HealthPermissions.all()

        assertEquals(10, all.size)
        assertEquals(false, all.any { it.contains("WRITE_") })
    }
}
