package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.DailySteps

/** Recent days include only days with data, and always start from the range the use case asked for. */
data class StepsSummary(
    val today: DailySteps?,
    val recent: List<DailySteps>,
)
