package com.ruizurraca.healthmanager.startup

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/**
 * P10-01: `reportFullyDrawn` fires exactly once, on the false→true transition of the cached-content
 * signal, and never on the initial composition. Reporting on composition — or on a timer — would
 * claim a startup number for a screen that is still loading.
 */
@RunWith(RobolectricTestRunner::class)
class ReportFullyDrawnEffectTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = AtomicInteger()

    private fun render(flag: MutableState<Boolean>) {
        composeRule.setContent {
            ReportFullyDrawnEffect(hasCachedContent = flag.value, onFullyDrawn = calls::incrementAndGet)
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `given no cached content then nothing is reported`() {
        render(mutableStateOf(false))

        assertEquals(0, calls.get())
    }

    @Test
    fun `given cached content then one report`() {
        val flag = mutableStateOf(false)
        render(flag)

        composeRule.runOnIdle { flag.value = true }
        composeRule.waitForIdle()

        assertEquals(1, calls.get())
    }

    @Test
    fun `given true and then a recomposition then still one report`() {
        val flag = mutableStateOf(false)
        render(flag)

        composeRule.runOnIdle { flag.value = true }
        composeRule.runOnIdle { }
        composeRule.runOnIdle { }
        composeRule.waitForIdle()

        assertEquals(1, calls.get())
    }

    @Test
    fun `given true again after content was replaced then the new content reports`() {
        val flag = mutableStateOf(false)
        render(flag)

        composeRule.runOnIdle { flag.value = true }
        composeRule.runOnIdle { flag.value = false }
        composeRule.runOnIdle { flag.value = true }
        composeRule.waitForIdle()

        // Content arriving after the screen emptied is a second arrival, so it reports again; the
        // signal never leaves true while the same content stays on screen (previous test).
        assertEquals(2, calls.get())
    }
}
