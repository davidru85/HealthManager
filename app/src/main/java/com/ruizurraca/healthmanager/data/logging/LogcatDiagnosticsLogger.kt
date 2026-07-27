package com.ruizurraca.healthmanager.data.logging

import android.util.Log
import com.ruizurraca.healthmanager.BuildConfig
import com.ruizurraca.healthmanager.domain.repository.DiagnosticsLogger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Emits diagnostics to logcat under a single tag in debug builds, silent in release.
 *
 * Inspect with `adb logcat -s HealthDiag`.
 */
@Singleton
class LogcatDiagnosticsLogger @Inject constructor() : DiagnosticsLogger {

    override fun log(message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message)
        }
    }

    private companion object {
        const val TAG = "HealthDiag"
    }
}
