package com.ruizurraca.healthmanager.core.model.ai

import java.time.LocalDate

/** This reading minus an earlier one, in the payload's unit. */
data class AiDelta(
    val value: Double,
    val date: LocalDate,
)

data class AiWeightChange(
    val sincePrevious: AiDelta?,
    val since30Days: AiDelta?,
    val sinceOldest: AiDelta?,
)
