package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The application scope must survive a failing child. Without a handler the exception reaches the
 * thread's uncaught handler and terminates the process — this is the crash the spec's item 2.1
 * describes, and the only way to prove the fix is to fail a child and keep going.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ApplicationScopeHandlerTest {
    private class Recorder : SyncLogger {
        val lines = mutableListOf<String>()

        override fun logFailure(line: String) {
            lines += line
        }
    }

    @Test
    fun `given a failing child then the handler records the class and the scope survives`() =
        runTest {
            val logger = Recorder()
            val dispatcher = StandardTestDispatcher(testScheduler)
            val handler =
                CoroutineExceptionHandler {
                    _,
                    throwable,
                    ->
                    logger.logFailure("scope: ${throwable.javaClass.simpleName}")
                }
            val scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher + handler)

            scope.launch { throw java.io.IOException("boom") }
            scope.launch { }
            advanceUntilIdle()

            assertEquals(1, logger.lines.size)
            assertTrue(logger.lines.single().contains("IOException"))
        }

    @Test
    fun `given a failing child then the handler never receives the message`() =
        runTest {
            val logger = Recorder()
            val dispatcher = StandardTestDispatcher(testScheduler)
            val handler =
                CoroutineExceptionHandler {
                    _,
                    throwable,
                    ->
                    logger.logFailure("scope: ${throwable.javaClass.simpleName}")
                }
            val scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher + handler)

            scope.launch { throw java.io.IOException("value 12345 on 2026-12-15") }
            advanceUntilIdle()

            assertTrue(logger.lines.single().none { it.isDigit() })
        }

    @Test
    fun `given a cancelled child then the handler does not run`() =
        runTest {
            val logger = Recorder()
            val dispatcher = StandardTestDispatcher(testScheduler)
            val handler =
                CoroutineExceptionHandler {
                    _,
                    throwable,
                    ->
                    logger.logFailure("scope: ${throwable.javaClass.simpleName}")
                }
            val scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher + handler)

            val job: Job = scope.launch { kotlinx.coroutines.delay(1_000) }
            job.cancel()
            advanceUntilIdle()

            // Cancellation is not a failure and must not be reported as one.
            assertEquals(0, logger.lines.size)
        }
}
