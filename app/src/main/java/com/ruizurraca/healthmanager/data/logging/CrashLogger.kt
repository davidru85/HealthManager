package com.ruizurraca.healthmanager.data.logging

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.ruizurraca.healthmanager.domain.repository.CrashReporter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reusable utility to log custom keys and exceptions into Firebase Crashlytics.
 * This class abstracts away the Firebase SDK dependency from business logic and allows
 * testing or mocking of crash diagnostics.
 */
@Singleton
class CrashLogger @Inject constructor() : CrashReporter {

    private val crashlytics: FirebaseCrashlytics
        get() = FirebaseCrashlytics.getInstance()

    /**
     * Set a unique hashed user identifier for tracking specific session bugs securely.
     */
    override fun setUserId(hashedUserId: String) {
        crashlytics.setUserId(hashedUserId)
    }

    /**
     * Update dynamic state flags before potential application crash events.
     */
    override fun updateSystemState(
        healthConnectAvailable: Boolean,
        hasHistoryPermission: Boolean,
        localCacheCount: Int,
        activeAiProvider: String,
        deviceLanguage: String
    ) {
        crashlytics.setCustomKey("health_connect_available", healthConnectAvailable)
        crashlytics.setCustomKey("has_history_permission", hasHistoryPermission)
        crashlytics.setCustomKey("local_cache_count", localCacheCount)
        crashlytics.setCustomKey("active_ai_provider", activeAiProvider)
        crashlytics.setCustomKey("device_language", deviceLanguage)
    }

    /**
     * Record navigation path or critical execution milestones as breadcrumbs.
     */
    override fun logBreadcrumb(message: String) {
        crashlytics.log("[Breadcrumb] $message")
    }

    /**
     * Track caught exceptions, such as AI API connection timeouts or sync errors.
     */
    override fun logNonFatal(throwable: Throwable, contextMessage: String?) {
        contextMessage?.let { crashlytics.log(it) }
        crashlytics.recordException(throwable)
    }
}
