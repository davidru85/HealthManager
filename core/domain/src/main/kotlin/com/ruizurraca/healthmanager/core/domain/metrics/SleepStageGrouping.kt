package com.ruizurraca.healthmanager.core.domain.metrics

import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.SleepStageType

object SleepStageGrouping {
    /** Total over the enum: no `else`. `[Q10]=B` maps SLEEPING and UNKNOWN to LIGHT. */
    fun of(type: SleepStageType): SleepStageGroup =
        when (type) {
            SleepStageType.AWAKE, SleepStageType.AWAKE_IN_BED, SleepStageType.OUT_OF_BED -> SleepStageGroup.AWAKE
            SleepStageType.REM -> SleepStageGroup.REM
            SleepStageType.LIGHT -> SleepStageGroup.LIGHT
            SleepStageType.DEEP -> SleepStageGroup.DEEP
            SleepStageType.SLEEPING, SleepStageType.UNKNOWN -> SleepStageGroup.LIGHT
        }
}
