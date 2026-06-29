package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.ui.theme.AiPrimary
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.SurfaceContainer
import com.ruizurraca.healthmanager.ui.theme.SurfacePrimary
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
            .background(SurfacePrimary),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingHuge),
            shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
            colors = CardDefaults.cardColors(
                containerColor = SurfaceContainer
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = Dimens.elevationNone)
        ) {
            Column(
                modifier = Modifier
                    .padding(Dimens.spacingGiant),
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

                Spacer(modifier = Modifier.height(Dimens.spacingLarge))

                Text(
                    text = stringResource(R.string.permissions_description),
                    fontSize = 15.sp,
                    color = OnSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(Dimens.spacingGiant))

                when {
                    isAvailable -> {
                        Button(
                            onClick = onConnect,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AiPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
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
                        Spacer(modifier = Modifier.height(Dimens.spacingLarge))
                        Text(
                            text = stringResource(R.string.permissions_update_required_title),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingLarge))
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
                        Spacer(modifier = Modifier.height(Dimens.spacingLarge))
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

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun PermissionsContentAvailablePreview() {
    PermissionsContent(isAvailable = true, isUpdateRequired = false, onConnect = {}, onUpdate = {})
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun PermissionsContentUpdatePreview() {
    PermissionsContent(isAvailable = false, isUpdateRequired = true, onConnect = {}, onUpdate = {})
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun PermissionsContentNotSupportedPreview() {
    PermissionsContent(isAvailable = false, isUpdateRequired = false, onConnect = {}, onUpdate = {})
}

