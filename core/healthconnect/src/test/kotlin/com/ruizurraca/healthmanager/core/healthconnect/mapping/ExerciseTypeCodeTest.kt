package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.ExerciseSessionRecord
import com.ruizurraca.healthmanager.core.model.ExerciseType
import org.junit.Test
import kotlin.test.assertEquals

/** The enum's codes are checked against the SDK itself, so a proposed number cannot survive. */
class ExerciseTypeCodeTest {
    @Test
    fun `given each SDK exercise constant then the matching type is returned`() {
        val expected =
            mapOf(
                ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT to ExerciseType.OTHER,
                ExerciseSessionRecord.EXERCISE_TYPE_RUNNING to ExerciseType.RUNNING,
                ExerciseSessionRecord.EXERCISE_TYPE_WALKING to ExerciseType.WALKING,
                ExerciseSessionRecord.EXERCISE_TYPE_BIKING to ExerciseType.BIKING,
                ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING to ExerciseType.STRENGTH_TRAINING,
                ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL to ExerciseType.SWIMMING,
                ExerciseSessionRecord.EXERCISE_TYPE_YOGA to ExerciseType.YOGA,
            )

        expected.forEach { (code, type) -> assertEquals(type, ExerciseType.fromCode(code), "code $code") }
    }
}
