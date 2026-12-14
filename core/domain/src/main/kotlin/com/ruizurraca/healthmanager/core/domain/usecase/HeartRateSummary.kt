package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.HeartRateDaily

data class HeartRateSummary(
    val today: HeartRateDaily?,
    val recent: List<HeartRateDaily>,
)
