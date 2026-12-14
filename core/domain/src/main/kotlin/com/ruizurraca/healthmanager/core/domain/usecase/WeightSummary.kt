package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.WeightEntry

/** Recent covers the last 30 days; [previous] is the entry before [latest], whatever its date. */
data class WeightSummary(
    val latest: WeightEntry?,
    val previous: WeightEntry?,
    val recent: List<WeightEntry>,
)
