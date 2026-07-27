package com.ruizurraca.healthmanager.domain.repository

/**
 * Developer-facing diagnostic output, for confirming data-quality hypotheses against real
 * device data. Distinct from [CrashReporter]: nothing here is telemetry, and implementations
 * are expected to be silent in release builds.
 */
interface DiagnosticsLogger {
    fun log(message: String)
}
