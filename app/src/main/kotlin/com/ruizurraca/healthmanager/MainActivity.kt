package com.ruizurraca.healthmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ruizurraca.healthmanager.navigation.HmApp
import dagger.hilt.android.AndroidEntryPoint

/** The only activity. It owns no state: the start destination comes from the pure policy. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { HmApp() }
    }
}
