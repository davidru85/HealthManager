package com.ruizurraca.healthmanager.dev

import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory, debug-only knobs for the V-01..V-04 experiments. Nothing is persisted and nothing
 * fakes a result: it only decides whether the *next* call throws, and it never mutates data.
 */
@Singleton
class DebugFaultController
    @Inject
    constructor() {
        private var failNextSync = false
        private var invalidateStepsToken = false

        fun armSyncFailure() {
            failNextSync = true
        }

        fun armTokenInvalidation() {
            invalidateStepsToken = true
        }

        /** Consumes the armed failure, if any. */
        fun consumeSyncFailure(): Boolean {
            val armed = failNextSync
            failNextSync = false
            return armed
        }

        /** Consumes the armed invalidation, if any. */
        fun consumeTokenInvalidation(): Boolean {
            val armed = invalidateStepsToken
            invalidateStepsToken = false
            return armed
        }

        fun reset() {
            failNextSync = false
            invalidateStepsToken = false
        }

        fun snapshot(): String = "failNextSync=$failNextSync invalidateStepsToken=$invalidateStepsToken"
    }
