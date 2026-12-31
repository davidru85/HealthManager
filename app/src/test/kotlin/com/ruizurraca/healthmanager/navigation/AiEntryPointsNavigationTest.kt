package com.ruizurraca.healthmanager.navigation

import android.content.Context
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.room3.Room
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.MainActivity
import com.ruizurraca.healthmanager.core.database.EncryptedDatabaseMigrator
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.key.DatabaseKeyManager
import com.ruizurraca.healthmanager.core.database.key.KeystoreCrypto
import com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestination
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.di.DatabaseModule
import com.ruizurraca.healthmanager.feature.insights.AiScopeArgs
import com.ruizurraca.healthmanager.feature.insights.aiScopeOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import dagger.hilt.components.SingletonComponent
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.test.assertEquals

/**
 * P19-17: the twelve AI pills of the real graph. Each test stands on a screen's own route, taps the pill
 * and reads the report route's arguments back with the same function the report's ViewModel uses.
 */
@HiltAndroidTest
@UninstallModules(DatabaseModule::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xhdpi")
class AiEntryPointsNavigationTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var privacyLink: PrivacyPolicyLink

    private lateinit var nav: NavHostController

    private val date = LocalDate.of(2026, 12, 15)

    @Before
    fun showTheGraph() {
        hiltRule.inject()
        composeRule.runOnUiThread {
            composeRule.activity.setContent {
                val controller = rememberNavController()
                nav = controller
                HmApp(navController = controller, start = StartDestination.DASHBOARD, privacyLink = privacyLink)
            }
        }
        composeRule.waitForIdle()
    }

    private fun open(route: String) {
        composeRule.runOnUiThread { nav.navigate(route) }
        composeRule.waitForIdle()
    }

    private fun tapPill() {
        composeRule.onNodeWithTag(PILL).performClick()
        composeRule.waitForIdle()
    }

    private fun reportedScope(): AiScope? {
        val entry = nav.currentBackStackEntry
        assertEquals(Routes.INSIGHTS, entry?.destination?.route)
        return aiScopeOf(
            entry?.arguments?.getString(AiScopeArgs.KIND),
            entry?.arguments?.getString(AiScopeArgs.KEY),
        )
    }

    private fun assertPillOpens(
        screen: String,
        scope: AiScope,
    ) {
        if (screen != Routes.DASHBOARD) open(screen)

        tapPill()

        assertEquals(scope, reportedScope())
    }

    @Test
    fun `given the dashboard when the pill is tapped then the route carries the dashboard`() =
        assertPillOpens(Routes.DASHBOARD, AiScope.Dashboard)

    @Test
    fun `given the steps list when the pill is tapped then the route carries the steps trend`() =
        assertPillOpens(Routes.STEPS, AiScope.TypeTrend(HealthDataType.STEPS))

    @Test
    fun `given the heart rate list when the pill is tapped then the route carries the heart rate trend`() =
        assertPillOpens(Routes.HEART_RATE, AiScope.TypeTrend(HealthDataType.HEART_RATE))

    @Test
    fun `given the sleep list when the pill is tapped then the route carries the sleep trend`() =
        assertPillOpens(Routes.SLEEP, AiScope.TypeTrend(HealthDataType.SLEEP))

    @Test
    fun `given the weight list when the pill is tapped then the route carries the weight trend`() =
        assertPillOpens(Routes.WEIGHT, AiScope.TypeTrend(HealthDataType.WEIGHT))

    @Test
    fun `given the calories list when the pill is tapped then the route carries the calories trend`() =
        assertPillOpens(Routes.CALORIES, AiScope.TypeTrend(HealthDataType.CALORIES))

    @Test
    fun `given the exercise list when the pill is tapped then the route carries the exercise trend`() =
        assertPillOpens(Routes.EXERCISE, AiScope.TypeTrend(HealthDataType.EXERCISE))

    @Test
    fun `given a steps day when the pill is tapped then the route carries that day`() =
        assertPillOpens(Routes.stepsDay(date), AiScope.StepsDay(date))

    @Test
    fun `given a heart rate day when the pill is tapped then the route carries that day`() =
        assertPillOpens(Routes.heartRateDay(date), AiScope.HeartRateDayScope(date))

    @Test
    fun `given a night when the pill is tapped then the route carries that session`() =
        assertPillOpens(Routes.sleepDetail(AWKWARD_ID), AiScope.SleepNight(AWKWARD_ID))

    @Test
    fun `given an exercise session when the pill is tapped then the route carries that session`() =
        assertPillOpens(Routes.exerciseDetail(AWKWARD_ID), AiScope.ExerciseSessionScope(AWKWARD_ID))

    @Test
    fun `given a weight entry when the pill is tapped then the route carries that entry`() =
        assertPillOpens(Routes.weightDetail(AWKWARD_ID), AiScope.WeightEntryScope(AWKWARD_ID))

    @Test
    fun `given a double tap then one destination`() {
        val pill = composeRule.onNodeWithTag(PILL)
        composeRule.mainClock.autoAdvance = false

        pill.performClick()
        pill.performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.runOnUiThread { nav.popBackStack() }
        composeRule.waitForIdle()

        assertEquals(Routes.DASHBOARD, nav.currentBackStackEntry?.destination?.route)
    }

    @Test
    fun `given the report destination then it composes through its own entry without the pill`() {
        open(Routes.insights(AiScope.Dashboard))

        composeRule.onNodeWithText("Health report").assertExists()
        assertEquals(0, composeRule.onAllNodesWithTag(PILL).fetchSemanticsNodes().size)
    }

    /**
     * The screens query Room as soon as they compose, and this host has no SQLCipher: the same graph with a
     * plain in-memory database. `EncryptionGraphTest` keeps the encrypted one honest.
     */
    @Module
    @InstallIn(SingletonComponent::class)
    object InMemoryDatabaseModule {
        @Provides
        @Singleton
        fun keystoreCrypto(): KeystoreCrypto = DatabaseModule.keystoreCrypto()

        @Provides
        @Singleton
        fun keyManager(
            crypto: KeystoreCrypto,
            @ApplicationContext context: Context,
        ): DatabaseKeyManager = DatabaseModule.databaseKeyManager(crypto, context)

        @Provides
        @Singleton
        fun migrator(
            @ApplicationContext context: Context,
        ): EncryptedDatabaseMigrator = DatabaseModule.encryptedDatabaseMigrator(context)

        @Provides
        @Singleton
        fun driver(): SQLiteDriver = AndroidSQLiteDriver()

        @Provides
        @Singleton
        fun database(
            @ApplicationContext context: Context,
            driver: SQLiteDriver,
        ): HealthDatabase =
            Room
                .inMemoryDatabaseBuilder<HealthDatabase>(context)
                .setDriver(driver)
                .build()
    }

    private companion object {
        const val PILL = "metrics.ai_pill"
        const val AWKWARD_ID = "a b/c&d#e"
    }
}
