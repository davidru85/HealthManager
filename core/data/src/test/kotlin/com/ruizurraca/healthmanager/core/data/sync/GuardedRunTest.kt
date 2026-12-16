package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlinx.coroutines.CancellationException
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The crash guard: a failure inside a launched sync must never reach the process's uncaught handler.
 * Each catchable class is asserted separately because a single `catch (e: Exception)` would pass the
 * first case and quietly swallow `CancellationException`, which breaks structured concurrency.
 */
class GuardedRunTest {
    private class Recorder : SyncLogger {
        val lines = mutableListOf<String>()

        override fun logFailure(line: String) {
            lines += line
        }
    }

    @Test
    fun `given a run failure then it is logged and does not propagate`() {
        val logger = Recorder()

        guardedRun(logger, "foreground") { throw SyncRunFailure(SyncFailure.Transient) }

        assertEquals(1, logger.lines.size)
        assertTrue(logger.lines.single().startsWith("foreground"))
    }

    @Test
    fun `given an IOException then it is logged and does not propagate`() {
        val logger = Recorder()

        guardedRun(logger, "foreground") { throw java.io.IOException("boom") }

        assertEquals(1, logger.lines.size)
    }

    @Test
    fun `given a security exception then it is logged and does not propagate`() {
        val logger = Recorder()

        guardedRun(logger, "foreground") { throw SecurityException("revoked") }

        assertEquals(1, logger.lines.size)
    }

    @Test
    fun `given a cancellation then it propagates instead of being swallowed`() {
        val logger = Recorder()

        val outcome =
            runCatching {
                guardedRun(logger, "foreground") { throw CancellationException("stopped") }
            }

        // Structured concurrency depends on cancellation remaining visible.
        assertTrue(outcome.exceptionOrNull() is CancellationException)
        assertEquals(0, logger.lines.size)
    }

    @Test
    fun `given a success then nothing is logged`() {
        val logger = Recorder()

        guardedRun(logger, "foreground") { }

        assertEquals(0, logger.lines.size)
    }

    @Test
    fun `given a logged failure then the message never carries the exception message`() {
        val logger = Recorder()

        guardedRun(logger, "foreground") { throw java.io.IOException("value 12345 at 2026-12-15") }

        // The line names the class only; a message can carry a health value or a date.
        assertTrue(logger.lines.single().none { it.isDigit() })
    }
}
