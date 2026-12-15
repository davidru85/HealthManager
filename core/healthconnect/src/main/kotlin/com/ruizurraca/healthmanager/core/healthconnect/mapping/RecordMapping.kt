package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord

/**
 * Dispatches an SDK record to its DTO. Steps and calories are implemented; the other types arrive
 * with their own runner (P5-06..P5-10), so an unsupported class is skipped instead of guessed.
 */
internal object RecordMapping {
    fun Record.toHcRecord(): HcRecord? =
        when (this) {
            is StepsRecord -> toHcStepsRecord()
            is TotalCaloriesBurnedRecord -> toHcCaloriesRecord()
            is ActiveCaloriesBurnedRecord -> toHcCaloriesRecord()
            is WeightRecord -> toHcWeightRecord()
            is ExerciseSessionRecord -> toHcExerciseRecord()
            is SleepSessionRecord -> toHcSleepRecord()
            is HeartRateRecord -> toHcHeartRateRecord()
            is RestingHeartRateRecord -> toHcRestingHeartRateRecord()
            else -> null
        }
}
