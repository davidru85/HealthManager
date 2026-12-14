package com.ruizurraca.healthmanager.core.model

import java.time.Instant
import java.time.LocalDate

data class WeightEntry(
    val id: String,
    val time: Instant,
    val offsetSeconds: Int?,
    val kg: Double,
    val originPackage: String,
    val localDate: LocalDate,
)
