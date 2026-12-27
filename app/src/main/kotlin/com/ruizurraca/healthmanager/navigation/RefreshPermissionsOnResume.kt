package com.ruizurraca.healthmanager.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingStep

/**
 * P7-02: a grant made in Health Connect's settings has no launcher result, so the permission rows are
 * only correct if the snapshot is re-read whenever the screen comes back to the foreground. Extracted
 * from the route because the route needs the real Health Connect service, which Robolectric does not
 * publish, while this composable can be driven through a lifecycle by a plain test.
 */
@Composable
internal fun RefreshPermissionsOnResume(
    step: OnboardingStep,
    onRefresh: () -> Unit,
) {
    LifecycleResumeEffect(step) {
        if (step == OnboardingStep.PERMISSIONS) onRefresh()
        onPauseOrDispose {}
    }
}
