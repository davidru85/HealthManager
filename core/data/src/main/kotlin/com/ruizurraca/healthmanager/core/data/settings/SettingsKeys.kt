package com.ruizurraca.healthmanager.core.data.settings

/** Preference keys of the `settings` DataStore (D-06). */
object SettingsKeys {
    const val SYNC_INTERVAL_MINUTES = "sync_interval_minutes"
    const val ONBOARDING_COMPLETED = "onboarding_completed"
    const val PENDING_REVOCATION_PROMPTS = "pending_revocation_prompts"
    const val LAST_REMINDER_AT_EPOCH_MS = "last_reminder_at_epoch_ms"
    const val UNITS_OVERRIDE = "units_override"
    const val LAST_GRANTED_TYPES = "last_granted_types"

    /** Read only to migrate an ADR-030 install into its depth; never written by new code. */
    const val FULL_HISTORY_TYPES = "full_history_types"

    /** Prefixes of the per-type `history_requested_<TYPE>` and `history_loaded_<TYPE>` keys (ADR-032). */
    const val HISTORY_DEPTH_REQUESTED = "history_requested_"
    const val HISTORY_DEPTH_LOADED = "history_loaded_"

    /** Set once the user denied history access from "Load more" (ADR-032). */
    const val HISTORY_ACCESS_DECLINED = "history_access_declined"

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

    /** The cloud-AI consent (ADR-040): the text version accepted and when. */
    const val AI_CONSENT_VERSION = "ai_consent_version"
    const val AI_CONSENT_AT = "ai_consent_at"

    /** Prefix of the per-provider `ai_key_<PROVIDER>` key: ciphertext only, never the key itself (ADR-038). */
    const val AI_KEY = "ai_key_"

    /** The storage key of [provider]'s encrypted key. */
    fun aiKey(provider: String) = "$AI_KEY$provider"

    /** Why a saved AI key was dropped: the Keystore class that could not open it. Never a key, never a value. */
    const val AI_KEY_LOST = "ai_key_lost"

    /** A new install reads one hour until the user picks a frequency (ADR-047). */
    const val DEFAULT_SYNC_INTERVAL_MINUTES = 60L
    const val MIN_SYNC_INTERVAL_MINUTES = 15L
}
