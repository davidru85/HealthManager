package com.ruizurraca.healthmanager.core.data.settings

/** Preference keys of the `settings` DataStore (D-06). */
object SettingsKeys {
    const val SYNC_INTERVAL_MINUTES = "sync_interval_minutes"
    const val HISTORY_RANGE_DAYS = "history_range_days"
    const val ONBOARDING_COMPLETED = "onboarding_completed"
    const val PENDING_REVOCATION_PROMPTS = "pending_revocation_prompts"
    const val LAST_REMINDER_AT_EPOCH_MS = "last_reminder_at_epoch_ms"
    const val UNITS_OVERRIDE = "units_override"
    const val LAST_GRANTED_TYPES = "last_granted_types"
    const val FULL_HISTORY_TYPES = "full_history_types"

    /** Prefix of the per-type `recent_read_on_<TYPE>` key (ADR-031); the value is an ISO date. */
    const val RECENT_READ_ON = "recent_read_on_"

    /**
     * Suffixed `_v2` on purpose: the previous key was set by a cleanup that deleted the wrong data,
     * so installs of those builds must run the real cleanup once.
     */
    const val LEGACY_CLEANUP_DONE = "legacy_cleanup_done_v2"

    /** P11-07 progress: app state, never rendered by the Settings screen. Cleared by the wipe. */
    const val HOURLY_BACKFILL_CURSOR_STEPS = "hourly_backfill_cursor_steps"
    const val HOURLY_BACKFILL_CURSOR_CALORIES = "hourly_backfill_cursor_calories"
    const val HOURLY_BACKFILL_DONE = "hourly_backfill_done"

    const val DEFAULT_SYNC_INTERVAL_MINUTES = 240L
    const val DEFAULT_HISTORY_RANGE_DAYS = 365L
    const val MIN_SYNC_INTERVAL_MINUTES = 15L
    const val MIN_HISTORY_RANGE_DAYS = 1L
}
