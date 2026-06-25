package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.R
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import com.ruizurraca.healthmanager.data.health.HealthConnectDataSource
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    healthConnectDataSource: HealthConnectDataSource,
    onPermissionsGranted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val sdkStatus = healthConnectDataSource.getSdkStatus()
    val isAvailable = sdkStatus == HealthConnectClient.SDK_AVAILABLE
    val isUpdateRequired = sdkStatus == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED

    // Contract launcher for requesting Health Connect permissions
    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { grantedPermissions ->
        // Check if core permissions are granted
        val client = healthConnectDataSource.getClient()
        if (client != null) {
            scope.launch {
                if (healthConnectDataSource.hasAllPermissions(client)) {
                    onPermissionsGranted()
                }
            }
        }
    }

    PermissionsContent(
        isAvailable = isAvailable,
        isUpdateRequired = isUpdateRequired,
        onConnect = {
            requestPermissionLauncher.launch(healthConnectDataSource.requiredPermissions)
        },
        onUpdate = {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("market://details?id=com.google.android.apps.healthdata")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    )
}

/**
 * Stateless presentation of the permissions card. Driven only by the SDK
 * availability flags and callbacks, so it is fully previewable.
 */
@Composable
fun PermissionsContent(
    isAvailable: Boolean,
    isUpdateRequired: Boolean,
    onConnect: () -> Unit,
    onUpdate: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1E1B4B), // Dark Indigo
                        Color(0xFF0F172A)  // Dark Slate
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF1E293B).copy(alpha = 0.9f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.permissions_description),
                    fontSize = 15.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(32.dp))

                when {
                    isAvailable -> {
                        Button(
                            onClick = onConnect,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF6366F1), // Indigo
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text(stringResource(R.string.permissions_connect_button), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        }
                    }
                    isUpdateRequired -> {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = stringResource(R.string.content_desc_update_required),
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.permissions_update_required_title),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onUpdate,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.permissions_install_update_button))
                        }
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = stringResource(R.string.content_desc_not_supported),
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.permissions_not_supported_title),
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun PermissionsContentAvailablePreview() {
    PermissionsContent(isAvailable = true, isUpdateRequired = false, onConnect = {}, onUpdate = {})
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun PermissionsContentUpdatePreview() {
    PermissionsContent(isAvailable = false, isUpdateRequired = true, onConnect = {}, onUpdate = {})
}

