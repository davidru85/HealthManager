package com.ruizurraca.healthmanager.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * P10-01: the baseline profile covers the startup path the budget is about — cold start, the
 * dashboard with cached data, Settings and back — and nothing that writes to Health Connect.
 *
 * The test tags are the ones the screens already expose; the generator never asserts on health
 * values, so no record is read or written by this module.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(
            packageName = "com.ruizurraca.healthmanager",
            // The dashboard, then Settings and back: the two screens the startup and first minute
            // touch, and the transition the benchmark measures.
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()
            val device = UiDevice.getInstance(androidx.test.platform.app.InstrumentationRegistry.getInstrumentation())
            device.wait(Until.hasObject(By.res("metrics.frame")), TIMEOUT_MS)
            device.waitForIdle()
            device.findObject(By.text("Settings"))?.click()
            device.waitForIdle()
            device.pressBack()
            device.waitForIdle()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
