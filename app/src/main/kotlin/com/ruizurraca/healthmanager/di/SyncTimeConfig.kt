package com.ruizurraca.healthmanager.di

import java.time.Clock
import java.time.ZoneId

/**
 * The three things every syncer needs about time and the user's settings. Grouped because a provider
 * with seven parameters is a provider nobody can read, and because they travel together: an instant,
 * the zone to interpret a date-less record in, and the configured history range.
 *
 * The zone is a function, not a value: a user who travels must see the next run use the new zone.
 */
data class SyncTimeConfig(
    val clock: Clock,
    val deviceZone: () -> ZoneId,
)
