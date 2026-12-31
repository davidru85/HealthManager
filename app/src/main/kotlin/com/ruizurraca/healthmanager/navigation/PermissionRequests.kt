package com.ruizurraca.healthmanager.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissionContractProvider
import com.ruizurraca.healthmanager.feature.dashboard.PermissionViewModel

/**
 * The history-only dialog asked for by "Load more" (ADR-032); the callback runs when it closes.
 */
@Composable
internal fun rememberHistoryRequest(onResult: () -> Unit): () -> Unit {
    val permissions: PermissionViewModel = hiltViewModel()
    val contractProvider = remember { HealthPermissionContractProvider() }
    val launcher = rememberLauncherForActivityResult(contractProvider.contract()) { onResult() }
    return { launcher.launch(permissions.historyPermissions()) }
}

@Composable
internal fun rememberGrantRequest(): () -> Unit {
    val permissions: PermissionViewModel = hiltViewModel()
    val contractProvider = remember { HealthPermissionContractProvider() }
    val launcher = rememberLauncherForActivityResult(contractProvider.contract()) { permissions.onResult() }
    return { launcher.launch(permissions.allPermissions()) }
}
