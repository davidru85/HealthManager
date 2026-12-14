package com.ruizurraca.healthmanager

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertTrue

@HiltAndroidTest
@Config(application = HiltTestApplication::class)
@RunWith(RobolectricTestRunner::class)
class HiltGraphTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Test
    fun `given the hilt test application when injecting then the graph compiles`() {
        hiltRule.inject()

        assertTrue(true)
    }
}
