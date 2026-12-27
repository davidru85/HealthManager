package com.ruizurraca.healthmanager.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingStep
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/**
 * QA-010: a grant made in system settings has no launcher result, so the permission rows only refresh
 * if the route re-reads them when the screen resumes. The route itself needs the real Health Connect
 * service, which Robolectric does not publish, so this drives the composable the route calls.
 */
@RunWith(RobolectricTestRunner::class)
class OnboardingResumeRefreshTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the permissions step when the screen resumes again then the state is re-read`() {
        val refreshes = AtomicInteger()
        val owner = TestLifecycleOwner()

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                HmTheme {
                    RefreshPermissionsOnResume(OnboardingStep.PERMISSIONS) { refreshes.incrementAndGet() }
                }
            }
        }
        // The first resume is the composition's own; a stop/start pair is the return from settings,
        // which used to leave every row "Not granted" until the user tapped Allow again.
        val before = refreshes.get()

        composeRule.runOnIdle {
            owner.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            owner.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            owner.handleLifecycleEvent(Lifecycle.Event.ON_START)
            owner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        composeRule.waitForIdle()

        assertEquals(before + 1, refreshes.get())
    }

    @Test
    fun `given another step when the screen resumes again then nothing is re-read`() {
        val refreshes = AtomicInteger()
        val owner = TestLifecycleOwner()

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                HmTheme { RefreshPermissionsOnResume(OnboardingStep.RATIONALE) { refreshes.incrementAndGet() } }
            }
        }
        val before = refreshes.get()

        composeRule.runOnIdle {
            owner.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            owner.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            owner.handleLifecycleEvent(Lifecycle.Event.ON_START)
            owner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        composeRule.waitForIdle()

        assertEquals(before, refreshes.get())
    }

    private class TestLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry

        init {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun handleLifecycleEvent(event: Lifecycle.Event) = registry.handleLifecycleEvent(event)
    }
}
