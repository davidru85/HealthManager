package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightDuplicateResolver

/**
 * The four per-type duplicate resolvers, together because a source reorder always needs all of them
 * and passing them one by one is what pushed the recomputer's provider past the parameter limit.
 */
data class DuplicateResolvers(
    val weight: WeightDuplicateResolver,
    val exercise: ExerciseDuplicateResolver,
    val sleep: SleepDuplicateResolver,
    val heartRate: HeartRateDayResolver,
)
