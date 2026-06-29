package com.ruizurraca.healthmanager.domain.repository

/**
 * Domain interface for reporting non-fatal errors, setting diagnostics, and recording breadcrumbs.
 */
interface CrashReporter {
    fun setUserId(hashedUserId: String)
    
    fun updateSystemState(
        healthConnectAvailable: Boolean,
        hasHistoryPermission: Boolean,
        localCacheCount: Int,
        activeAiProvider: String,
        deviceLanguage: String
    )
    
    fun logBreadcrumb(message: String)
    
    fun logNonFatal(throwable: Throwable, contextMessage: String? = null)
}
