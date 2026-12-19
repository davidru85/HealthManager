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

    /**
     * Suffixed `_v2` on purpose: the previous key was set by a cleanup that deleted the wrong data,
     * so installs of those builds must run the real cleanup once.
     */
    const val LEGACY_CLEANUP_DONE = "legacy_cleanup_done_v2"

    const val DEFAULT_SYNC_INTERVAL_MINUTES = 60L
    const val DEFAULT_HISTORY_RANGE_DAYS = 365L
    const val MIN_SYNC_INTERVAL_MINUTES = 15L
    const val MIN_HISTORY_RANGE_DAYS = 1L
}
