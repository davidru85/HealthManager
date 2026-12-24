package com.ruizurraca.healthmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink
import com.ruizurraca.healthmanager.navigation.AppViewModel
import com.ruizurraca.healthmanager.navigation.HmApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * The only activity. The start destination comes from [AppViewModel], which applies the pure policy;
 * the activity itself owns no state.
 *
 * The window is edge-to-edge and **no padding is applied here**: each screen clears the system bars
 * itself (DESIGN §3.9), so a background draws behind them and a scrolling screen keeps its last item
 * reachable. A single activity-wide `safeDrawingPadding` turned the status bar into a solid strip and
 * still left the standalone rationale without one.
 *
 * Health Connect's permission-rationale entry points arrive as intents on this activity. They used to
 * open the dashboard, which is not a rationale; Play's review requires the actual explanation.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var privacyLink: PrivacyPolicyLink

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val rationale =
            intent?.action == ACTION_SHOW_PERMISSIONS_RATIONALE ||
                intent?.action == ACTION_VIEW_PERMISSION_USAGE
        setContent {
            if (rationale) {
                com.ruizurraca.healthmanager.core.designsystem.HmTheme {
                    com.ruizurraca.healthmanager.feature.onboarding.RationaleScreen(
                        onContinue = { finish() },
                        onOpenPrivacyPolicy = { openPrivacyPolicy() },
                    )
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    val viewModel: AppViewModel = hiltViewModel()
                    val start by viewModel.start.collectAsStateWithLifecycle()
                    // One blank frame while the destination resolves, never a spinner and never a guess.
                    start?.let { HmApp(start = it, privacyLink = privacyLink) }
                }
            }
        }
    }

    private fun openPrivacyPolicy() {
        runCatching {
            startActivity(
                android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    privacyLink.url.toUri(),
                ),
            )
        }
    }

    private companion object {
        const val ACTION_SHOW_PERMISSIONS_RATIONALE = "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE"
        const val ACTION_VIEW_PERMISSION_USAGE = "android.intent.action.VIEW_PERMISSION_USAGE"
    }
}
