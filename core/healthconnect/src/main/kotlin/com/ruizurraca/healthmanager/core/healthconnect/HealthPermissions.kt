package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import kotlin.reflect.KClass

/** Health Connect permission strings, always produced by the SDK helper, never typed by hand. */
object HealthPermissions {
    fun required(type: HealthDataType): Set<String> = setOf(readPermission(primaryClass(type)))

    fun optional(type: HealthDataType): Set<String> =
        when (type) {
            HealthDataType.HEART_RATE -> setOf(readPermission(RestingHeartRateRecord::class))
            HealthDataType.CALORIES -> setOf(readPermission(ActiveCaloriesBurnedRecord::class))
            else -> emptySet()
        }

    val BACKGROUND: String = HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND
    val HISTORY: String = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY

    fun forRequest(request: HealthPermissionRequest): Set<String> =
        buildSet {
            request.types.forEach { type ->
                addAll(required(type))
                if (request.includeOptional) addAll(optional(type))
            }
            if (request.includeBackground) add(BACKGROUND)
            if (request.includeHistory) add(HISTORY)
        }

    fun all(): Set<String> =
        buildSet {
            HealthDataType.entries.forEach { type ->
                addAll(required(type))
                addAll(optional(type))
            }
            add(BACKGROUND)
            add(HISTORY)
        }

    private fun readPermission(type: KClass<out Record>): String = HealthPermission.getReadPermission(type)

    private fun primaryClass(type: HealthDataType): KClass<out Record> =
        when (type) {
            HealthDataType.STEPS -> StepsRecord::class
            HealthDataType.EXERCISE -> ExerciseSessionRecord::class
            HealthDataType.SLEEP -> SleepSessionRecord::class
            HealthDataType.WEIGHT -> WeightRecord::class
            HealthDataType.HEART_RATE -> HeartRateRecord::class
            HealthDataType.CALORIES -> TotalCaloriesBurnedRecord::class
        }
}
