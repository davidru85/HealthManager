package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlin.test.Test
import kotlin.test.assertEquals

class HealthConnectRecordTypesTest {
    @Test
    fun `given each type then its sdk classes are in the fixed order`() {
        assertEquals(listOf(StepsRecord::class), HealthConnectRecordTypes.of(HealthDataType.STEPS))
        assertEquals(
            listOf(TotalCaloriesBurnedRecord::class, ActiveCaloriesBurnedRecord::class),
            HealthConnectRecordTypes.of(HealthDataType.CALORIES),
        )
        assertEquals(listOf(ExerciseSessionRecord::class), HealthConnectRecordTypes.of(HealthDataType.EXERCISE))
        assertEquals(listOf(SleepSessionRecord::class), HealthConnectRecordTypes.of(HealthDataType.SLEEP))
        assertEquals(listOf(WeightRecord::class), HealthConnectRecordTypes.of(HealthDataType.WEIGHT))
        assertEquals(
            listOf(HeartRateRecord::class, RestingHeartRateRecord::class),
            HealthConnectRecordTypes.of(HealthDataType.HEART_RATE),
        )
    }

    @Test
    fun `given each type then its record classes match the sdk order`() {
        assertEquals(listOf(HcRecordClass.STEPS), HealthConnectRecordTypes.recordClassOf(HealthDataType.STEPS))
        assertEquals(
            listOf(HcRecordClass.CALORIES_TOTAL, HcRecordClass.CALORIES_ACTIVE),
            HealthConnectRecordTypes.recordClassOf(HealthDataType.CALORIES),
        )
        assertEquals(
            listOf(HcRecordClass.HEART_RATE, HcRecordClass.RESTING_HEART_RATE),
            HealthConnectRecordTypes.recordClassOf(HealthDataType.HEART_RATE),
        )
    }

    @Test
    fun `given every type then the class count is consistent between both mappings`() {
        HealthDataType.entries.forEach { type ->
            assertEquals(
                HealthConnectRecordTypes.of(type).size,
                HealthConnectRecordTypes.recordClassOf(type).size,
                "mismatch for $type",
            )
        }
    }
}
