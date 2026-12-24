package com.ruizurraca.healthmanager

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen
import com.ruizurraca.healthmanager.feature.dashboard.DashboardUiState
import com.ruizurraca.healthmanager.feature.metrics.calories.CaloriesListScreen
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseListScreen
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateListScreen
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepListScreen
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsListScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightListScreen
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityScreen
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityUiState
import com.ruizurraca.healthmanager.feature.onboarding.RationaleScreen
import com.ruizurraca.healthmanager.feature.settings.DataActions
import com.ruizurraca.healthmanager.feature.settings.SettingsError
import com.ruizurraca.healthmanager.feature.settings.SettingsScreen
import com.ruizurraca.healthmanager.feature.settings.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertTrue

/**
 * P10-04's automated matrix: every screen state the spec names, checked for what a JVM can actually
 * observe — a clickable with no accessible name is unusable with TalkBack.
 *
 * `enableAccessibilityChecks()` is **not** used here: from `ui-test-junit4-accessibility` 1.13.1 it
 * resolves and is a no-op under Robolectric (it hooks `ActivityScenario`/Espresso), which was proven by
 * feeding the validator a deliberately unlabelled button and watching it pass. A green suite over a known
 * violation is worse than none, so this asserts the semantics directly and keeps a control test that
 * proves the detector fires.
 *
 * The manual half — reading order, live-region announcements, glyph truncation — is P10-08 and needs a
 * device with TalkBack; nothing here claims to replace it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class ScreenStatesAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clickable = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)

    private fun unlabelledCount(): Int =
        composeRule
            .onAllNodes(clickable)
            .fetchSemanticsNodes()
            .count { node ->
                val text =
                    if (node.config.contains(SemanticsProperties.Text)) {
                        node.config[SemanticsProperties.Text].joinToString("")
                    } else {
                        ""
                    }
                val description =
                    if (node.config.contains(SemanticsProperties.ContentDescription)) {
                        node.config[SemanticsProperties.ContentDescription].joinToString("")
                    } else {
                        ""
                    }
                (text + description).isBlank()
            }

    private fun assertClean(
        name: String,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent { HmTheme { content() } }
        assertTrue(unlabelledCount() == 0, "$name: an unlabelled clickable would be unusable with TalkBack")
    }

    // --- Onboarding: all four steps, every variant the screens render -------------------------------

    @Test
    fun `given the rationale step then no clickable is unlabelled`() {
        assertClean("onboarding rationale") {
            RationaleScreen(onContinue = {}, onOpenPrivacyPolicy = {})
        }
    }

    @Test
    fun `given the availability step reporting available then no clickable is unlabelled`() {
        assertClean("availability available") {
            AvailabilityScreen(
                state = AvailabilityUiState(checking = false, availability = HealthAvailability.AVAILABLE),
                onContinue = {},
                onOpenHealthConnect = {},
            )
        }
    }

    @Test
    fun `given the availability step reporting unavailable then no clickable is unlabelled`() {
        assertClean("availability unavailable") {
            AvailabilityScreen(
                state = AvailabilityUiState(checking = false, availability = HealthAvailability.UNAVAILABLE),
                onContinue = {},
                onOpenHealthConnect = {},
            )
        }
    }

    @Test
    fun `given the availability step reporting an update needed then no clickable is unlabelled`() {
        assertClean("availability update needed") {
            AvailabilityScreen(
                state = AvailabilityUiState(checking = false, availability = HealthAvailability.UPDATE_REQUIRED),
                onContinue = {},
                onOpenHealthConnect = {},
            )
        }
    }

    @Test
    fun `given the availability step while checking then no clickable is unlabelled`() {
        assertClean("availability checking") {
            AvailabilityScreen(
                state = AvailabilityUiState(checking = true, availability = null),
                onContinue = {},
                onOpenHealthConnect = {},
            )
        }
    }

    // --- Dashboard: the shell states, with and without banners -------------------------------------

    @Test
    fun `given the dashboard before any sync then no clickable is unlabelled`() {
        assertClean("dashboard initial") {
            DashboardScreen(
                state = DashboardUiState.initial,
                onRefresh = {},
                onOpenSettings = {},
                onBannerAction = {},
                hero = {},
                cards = emptyList(),
            )
        }
    }

    @Test
    fun `given the dashboard refreshing then no clickable is unlabelled`() {
        assertClean("dashboard refreshing") {
            DashboardScreen(
                state = DashboardUiState.initial.copy(isRefreshing = true),
                onRefresh = {},
                onOpenSettings = {},
                onBannerAction = {},
                hero = {},
                cards = emptyList(),
            )
        }
    }

    // --- Settings: normal, running, error and both dialogs -----------------------------------------

    @Test
    fun `given settings then no clickable is unlabelled`() {
        assertClean("settings normal") {
            SettingsScreen(state = SettingsUiState(), onSyncNow = {}, onDismissError = {})
        }
    }

    @Test
    fun `given settings while a sync runs then no clickable is unlabelled`() {
        assertClean("settings running") {
            SettingsScreen(state = SettingsUiState(canSyncNow = false), onSyncNow = {}, onDismissError = {})
        }
    }

    @Test
    fun `given settings with a sync failure then no clickable is unlabelled`() {
        assertClean("settings sync failure") {
            SettingsScreen(
                state = SettingsUiState(error = SettingsError.SYNC_FAILED),
                onSyncNow = {},
                onDismissError = {},
            )
        }
    }

    @Test
    fun `given settings with a failed wipe then no clickable is unlabelled`() {
        assertClean("settings wipe failure") {
            SettingsScreen(
                state = SettingsUiState(error = SettingsError.WIPE_FAILED),
                onSyncNow = {},
                onDismissError = {},
            )
        }
    }

    @Test
    fun `given settings with a failed unlink then no clickable is unlabelled`() {
        assertClean("settings unlink failure") {
            SettingsScreen(
                state = SettingsUiState(error = SettingsError.UNLINK_FAILED),
                onSyncNow = {},
                onDismissError = {},
            )
        }
    }

    @Test
    fun `given the wipe confirmation then no clickable is unlabelled`() {
        assertClean("settings wipe dialog") {
            SettingsScreen(
                state = SettingsUiState(wipeDialogVisible = true),
                onSyncNow = {},
                onDismissError = {},
                dataActions = DataActions.NONE,
            )
        }
    }

    @Test
    fun `given the unlink confirmation then no clickable is unlabelled`() {
        assertClean("settings unlink dialog") {
            SettingsScreen(
                state = SettingsUiState(unlinkDialogVisible = true),
                onSyncNow = {},
                onDismissError = {},
                dataActions = DataActions.NONE,
            )
        }
    }

    @Test
    fun `given the revocation question then no clickable is unlabelled`() {
        assertClean("settings revocation") {
            SettingsScreen(
                state = SettingsUiState(revocationTypes = listOf(HealthDataType.STEPS)),
                onSyncNow = {},
                onDismissError = {},
                dataActions = DataActions.NONE,
            )
        }
    }

    @Test
    fun `given the privacy row then no clickable is unlabelled`() {
        assertClean("settings privacy") {
            SettingsScreen(
                state = SettingsUiState(),
                onSyncNow = {},
                onDismissError = {},
                privacyUrl = "https://example.test/policy",
                onOpenPrivacy = {},
            )
        }
    }

    // --- Metric lists: the permission state, which is the one that adds a control ------------------

    @Test
    fun `given the steps list without a permission then no clickable is unlabelled`() {
        assertClean("steps list") {
            StepsListScreen(
                state = MetricsUiState.PermissionMissing(cached = null),
                onBack = {},
                onRefresh = {},
                onGrant = {},
                onOpenDay = {},
            )
        }
    }

    @Test
    fun `given the sleep list without a permission then no clickable is unlabelled`() {
        assertClean("sleep list") {
            SleepListScreen(
                state = MetricsUiState.PermissionMissing(cached = null),
                onBack = {},
                onOpenSession = {},
                onRefresh = {},
                onGrant = {},
            )
        }
    }

    @Test
    fun `given the weight list without a permission then no clickable is unlabelled`() {
        assertClean("weight list") {
            WeightListScreen(
                state = MetricsUiState.PermissionMissing(cached = null),
                onBack = {},
                onOpenEntry = {},
                onRefresh = {},
                onGrant = {},
            )
        }
    }

    @Test
    fun `given the heart-rate list without a permission then no clickable is unlabelled`() {
        assertClean("heart-rate list") {
            HeartRateListScreen(
                state = MetricsUiState.PermissionMissing(cached = null),
                onBack = {},
                onOpenDay = {},
                onRefresh = {},
                onGrant = {},
            )
        }
    }

    @Test
    fun `given the calories list without a permission then no clickable is unlabelled`() {
        assertClean("calories list") {
            CaloriesListScreen(
                state = MetricsUiState.PermissionMissing(cached = null),
                onBack = {},
                onRefresh = {},
                onGrant = {},
            )
        }
    }

    @Test
    fun `given the exercise list without a permission then no clickable is unlabelled`() {
        assertClean("exercise list") {
            ExerciseListScreen(
                state = MetricsUiState.PermissionMissing(cached = null),
                onBack = {},
                onOpenSession = {},
                onRefresh = {},
                onGrant = {},
            )
        }
    }

    // --- The control: the detector must fire, or every assertion above is vacuous -------------------

    @Test
    fun `given a deliberately unlabelled control then the detector reports it`() {
        composeRule.setContent {
            HmTheme {
                androidx.compose.material3.IconButton(onClick = {}) {
                    androidx.compose.material3.Icon(
                        painter =
                            androidx.compose.ui.res.painterResource(
                                com.ruizurraca.healthmanager.core.designsystem.R.drawable.ic_lock,
                            ),
                        contentDescription = null,
                    )
                }
            }
        }

        assertTrue(unlabelledCount() == 1, "the detector must report an unlabelled clickable, got ${unlabelledCount()}")
    }
}
