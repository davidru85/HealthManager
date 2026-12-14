package com.ruizurraca.healthmanager

import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.dao.StepsDao
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@HiltAndroidTest
@Config(application = HiltTestApplication::class)
@RunWith(RobolectricTestRunner::class)
class HiltGraphTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var database: HealthDatabase

    @Inject
    lateinit var stepsDao: StepsDao

    @Test
    fun `given the hilt test application when injecting then the graph compiles`() {
        hiltRule.inject()

        assertNotNull(database)
        assertNotNull(stepsDao)
    }
}
