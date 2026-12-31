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

    @Test
    fun `given every hilt viewmodel then it is constructible by the graph`() {
        // A screen calls `hiltViewModel()`, so a ViewModel without `@HiltViewModel` and `@Inject` is a
        // startup crash — `NoSuchMethodException: <init> []` at the first composition. The old graph
        // test injected two DAOs and never resolved a ViewModel, which is exactly how that shipped.
        val viewModels =
            listOf(
                com.ruizurraca.healthmanager.feature.dashboard.DashboardViewModel::class.java,
                com.ruizurraca.healthmanager.feature.settings.SettingsViewModel::class.java,
                com.ruizurraca.healthmanager.feature.settings.AiSettingsViewModel::class.java,
                com.ruizurraca.healthmanager.feature.insights.AiReportViewModel::class.java,
            )

        viewModels.forEach { type ->
            // `@HiltViewModel` has CLASS retention, so it is invisible at runtime; `@Inject` on the
            // constructor is RUNTIME and is exactly what the crash's `NoSuchMethodException: <init> []`
            // was about. A ViewModel with no injected constructor is one Hilt cannot build.
            val injected = type.declaredConstructors.any { it.isAnnotationPresent(javax.inject.Inject::class.java) }

            assertTrue(
                injected,
                "${type.name} is resolved with hiltViewModel() but has no @Inject constructor",
            )
        }
    }
}
