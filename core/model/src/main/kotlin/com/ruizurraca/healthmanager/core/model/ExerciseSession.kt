package com.ruizurraca.healthmanager.core.model

import java.time.Instant
import java.time.LocalDate

data class ExerciseSession(
    val id: String,
    val exerciseTypeCode: Int,
    val title: String?,
    val notes: String?,
    val start: Instant,
    val startOffsetSeconds: Int?,
    val end: Instant,
    val endOffsetSeconds: Int?,
    val originPackage: String,
    val localDate: LocalDate,
) {
    init {
        require(!end.isBefore(start)) { "end must not precede start" }
    }
}
