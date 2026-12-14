package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlin.reflect.KClass

/** Fixed SDK record classes per data type, in the same order as [HcRecordClass] (SC-16). */
object HealthConnectRecordTypes {
    private val byType: Map<HealthDataType, List<KClass<out Record>>> =
        mapOf(
            HealthDataType.STEPS to listOf(StepsRecord::class),
            HealthDataType.CALORIES to listOf(TotalCaloriesBurnedRecord::class, ActiveCaloriesBurnedRecord::class),
            HealthDataType.EXERCISE to listOf(ExerciseSessionRecord::class),
            HealthDataType.SLEEP to listOf(SleepSessionRecord::class),
            HealthDataType.WEIGHT to listOf(WeightRecord::class),
            HealthDataType.HEART_RATE to listOf(HeartRateRecord::class, RestingHeartRateRecord::class),
        )

    fun of(type: HealthDataType): List<KClass<out Record>> = byType.getValue(type)

    fun recordClassOf(type: HealthDataType): List<HcRecordClass> =
        when (type) {
            HealthDataType.STEPS -> listOf(HcRecordClass.STEPS)
            HealthDataType.CALORIES -> listOf(HcRecordClass.CALORIES_TOTAL, HcRecordClass.CALORIES_ACTIVE)
            HealthDataType.EXERCISE -> listOf(HcRecordClass.EXERCISE)
            HealthDataType.SLEEP -> listOf(HcRecordClass.SLEEP)
            HealthDataType.WEIGHT -> listOf(HcRecordClass.WEIGHT)
            HealthDataType.HEART_RATE -> listOf(HcRecordClass.HEART_RATE, HcRecordClass.RESTING_HEART_RATE)
        }
}
