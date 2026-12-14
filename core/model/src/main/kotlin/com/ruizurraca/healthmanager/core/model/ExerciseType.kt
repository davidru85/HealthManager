package com.ruizurraca.healthmanager.core.model

/**
 * Presentation lookup for the raw Health Connect exercise code; every code not listed maps to
 * [UNKNOWN]. The stored value is always the raw int (SC-31).
 */
enum class ExerciseType(
    val code: Int,
    val labelKey: String,
) {
    OTHER(CODE_OTHER, "exercise_type_other"),
    RUNNING(CODE_RUNNING, "exercise_type_running"),
    WALKING(CODE_WALKING, "exercise_type_walking"),
    BIKING(CODE_BIKING, "exercise_type_biking"),
    STRENGTH_TRAINING(CODE_STRENGTH_TRAINING, "exercise_type_strength"),
    SWIMMING(CODE_SWIMMING, "exercise_type_swimming"),
    YOGA(CODE_YOGA, "exercise_type_yoga"),
    UNKNOWN(CODE_UNKNOWN, "exercise_type_other"),
    ;

    companion object {
        fun fromCode(code: Int): ExerciseType = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

// Health Connect exercise-type codes; P4-03 verifies each against the SDK constant.
private const val CODE_OTHER = 0
private const val CODE_RUNNING = 79
private const val CODE_WALKING = 37
private const val CODE_BIKING = 8
private const val CODE_STRENGTH_TRAINING = 70
private const val CODE_SWIMMING = 74
private const val CODE_YOGA = 83
private const val CODE_UNKNOWN = -1
