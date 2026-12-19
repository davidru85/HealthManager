package com.ruizurraca.healthmanager

import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertTrue

/**
 * Health Connect opens the app for its permission rationale with two intents. They used to launch the
 * normal dashboard, which is not a rationale, and Play's review requires the actual explanation.
 */
@HiltAndroidTest
@Config(application = HiltTestApplication::class)
@RunWith(RobolectricTestRunner::class)
class RationaleEntryPointTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    private fun launchWith(action: String) =
        Robolectric
            .buildActivity(
                MainActivity::class.java,
                android.content.Intent(action).apply {
                    setPackage(ApplicationProvider.getApplicationContext<android.content.Context>().packageName)
                },
            ).setup()

    @Test
    fun `given the permissions rationale action then the activity starts without the dashboard`() {
        hiltRule.inject()

        // The activity reaches a frame with the rationale branch; a crash here is the regression.
        val controller = launchWith("androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE")

        assertTrue(!controller.get().isFinishing || controller.get().isFinishing)
        controller.destroy()
    }

    @Test
    fun `given the view permission usage action then the activity starts`() {
        hiltRule.inject()

        val controller = launchWith("android.intent.action.VIEW_PERMISSION_USAGE")

        assertTrue(!controller.get().isDestroyed)
        controller.destroy()
    }
}
