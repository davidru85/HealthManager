package com.ruizurraca.healthmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.navigation.AppViewModel
import com.ruizurraca.healthmanager.navigation.HmApp
import dagger.hilt.android.AndroidEntryPoint

/**
 * The only activity. The start destination comes from [AppViewModel], which applies the pure policy;
 * the activity itself owns no state.
 *
 * `safeDrawingPadding` is here rather than in each screen: the window is edge-to-edge, and without it
 * the title overlapped the status bar and the last card sat under the navigation bar.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                val viewModel: AppViewModel = hiltViewModel()
                val start by viewModel.start.collectAsStateWithLifecycle()
                // One blank frame while the destination resolves, never a spinner and never a guess.
                start?.let { HmApp(start = it) }
            }
        }
    }
}
