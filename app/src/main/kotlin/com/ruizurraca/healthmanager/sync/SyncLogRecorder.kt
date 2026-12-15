package com.ruizurraca.healthmanager.sync

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the last few sync log lines in memory for the debug bench. Deliberately not logcat: the
 * project rule forbids writing health data to the system log, and a bounded buffer is enough to
 * diagnose a failed run without that risk.
 */
@Singleton
class SyncLogRecorder
    @Inject
    constructor() {
        private val lines = ArrayDeque<String>()

        fun record(line: String) {
            synchronized(lines) {
                lines.addLast(line)
                while (lines.size > MAX_LINES) lines.removeFirst()
            }
        }

        fun snapshot(): List<String> = synchronized(lines) { lines.toList() }

        private companion object {
            const val MAX_LINES = 50
        }
    }
