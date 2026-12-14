package com.ruizurraca.healthmanager.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

class MainDispatcherRuleTest {
    @get:Rule
    val rule = MainDispatcherRule()

    @Test
    fun `given the main dispatcher rule when launching on main then the coroutine waits for the rule scheduler`() =
        runTest(rule.dispatcher) {
            var executed = false

            launch(Dispatchers.Main) { executed = true }

            assertFalse(executed, "a StandardTestDispatcher does not run eagerly")
            rule.dispatcher.scheduler.runCurrent()
            assertEquals(true, executed)
        }

    @Test
    fun `given a custom dispatcher when building the rule then it exposes it`() {
        val dispatcher: TestDispatcher = StandardTestDispatcher()

        assertSame(dispatcher, MainDispatcherRule(dispatcher).dispatcher)
    }
}
