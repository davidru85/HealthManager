package com.ruizurraca.healthmanager.core.model

/**
 * The four groups the night detail draws (`[Q10]=B`): there is no fifth. The mapping from
 * `SleepStageType` lives in `:core:domain` because it is a rule, not a type.
 */
enum class SleepStageGroup { AWAKE, REM, LIGHT, DEEP }
