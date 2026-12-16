package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.SleepNight
import java.time.Duration

/** What the card needs from a day: the night that ended today and today's naps, separately. */
data class SleepSummary(
    val lastNight: SleepNight?,
    val napsToday: List<SleepSessionDuration>,
)

/** A nap's length, so the summary carries no session identity the card cannot use. */
data class SleepSessionDuration(
    val duration: Duration,
)
