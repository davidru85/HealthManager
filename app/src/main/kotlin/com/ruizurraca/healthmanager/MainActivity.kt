package com.ruizurraca.healthmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.navigation.AppViewModel
import com.ruizurraca.healthmanager.navigation.HmApp
import dagger.hilt.android.AndroidEntryPoint

/** The only activity. It owns no state: the start destination comes from the pure policy. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Resolved from settings and the permission snapshot; a null value is one blank frame,
            // never a spinner and never a guess at the onboarding.
            val viewModel: AppViewModel = hiltViewModel()
            val start by viewModel.start.collectAsStateWithLifecycle()
            start?.let { HmApp(start = it) }
        }
    }
}
