package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.presentation.ui.components.BespokeHeroCard
import com.ruizurraca.healthmanager.presentation.ui.components.BespokeMetricTile
import com.ruizurraca.healthmanager.presentation.ui.components.ChampagneButton
import com.ruizurraca.healthmanager.presentation.ui.components.EditorialHeader
import com.ruizurraca.healthmanager.presentation.viewmodel.DashboardUiState
import com.ruizurraca.healthmanager.presentation.viewmodel.DashboardViewModel
import com.ruizurraca.healthmanager.ui.theme.AccentCalories
import com.ruizurraca.healthmanager.ui.theme.AccentExercise
import com.ruizurraca.healthmanager.ui.theme.AccentHeartRate
import com.ruizurraca.healthmanager.ui.theme.AccentSleep
import com.ruizurraca.healthmanager.ui.theme.AccentSteps
import com.ruizurraca.healthmanager.ui.theme.AccentWeight
import com.ruizurraca.healthmanager.ui.theme.ChampagneGold
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.SurfacePrimary
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToAnalysis: () -> Unit
) {
    val uiState by viewModel.dashboardState.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()

    DashboardContent(
        uiState = uiState,
        isSyncing = isSyncing,
        onSyncClick = { viewModel.syncAllData() },
        onNavigateToDetail = onNavigateToDetail,
        onNavigateToAnalysis = onNavigateToAnalysis
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    uiState: DashboardUiState,
    isSyncing: Boolean,
    onSyncClick: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToAnalysis: () -> Unit
) {
    Scaffold(
        topBar = {
            EditorialHeader(
                title = stringResource(R.string.app_name),
                subtitle = stringResource(R.string.dashboard_today_health_title),
                onSyncClick = onSyncClick,
                isSyncing = isSyncing
            )
        },
        floatingActionButton = {
            ChampagneButton(
                text = stringResource(R.string.dashboard_ai_analysis_button),
                onClick = onNavigateToAnalysis,
                icon = Icons.Default.Stars
            )
        },
        containerColor = SurfacePrimary,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isSyncing,
            onRefresh = onSyncClick,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = Dimens.spacingLarge,
                            vertical = Dimens.spacingMedium
                        )
            ) {
                // Hero Feature Card: Daily Movement Overview
                BespokeHeroCard(
                    title = stringResource(R.string.category_steps),
                    subtitle = stringResource(R.string.steps_subtitle),
                    value = stringResource(R.string.steps_count, uiState.stepsToday),
                    unit = stringResource(R.string.unit_steps),
                    accentColor = AccentSteps,
                    badgeText = stringResource(R.string.dashboard_today_health_title),
                    onClick = { onNavigateToDetail("steps") }
                )

                Spacer(modifier = Modifier.height(Dimens.spacingHuge))

                Text(
                    text = stringResource(R.string.dashboard_today_health_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                    modifier = Modifier.padding(bottom = Dimens.spacingMedium)
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMediumLarge),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMediumLarge),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        BespokeMetricTile(
                            title = stringResource(R.string.category_heart_rate_detail),
                            value =
                                if (uiState.avgHeartRate > 0) "${uiState.avgHeartRate}"
                                else stringResource(R.string.no_data_placeholder),
                            unit =
                                if (uiState.avgHeartRate > 0)
                                    stringResource(R.string.unit_bpm)
                                else "",
                            accentColor = AccentHeartRate,
                            icon = Icons.Default.Favorite,
                            subtitle = stringResource(R.string.heart_rate_subtitle),
                            onClick = { onNavigateToDetail("heart_rate") }
                        )
                    }
                    item {
                        BespokeMetricTile(
                            title = stringResource(R.string.category_sleep),
                            value = formatMinutesToHours(uiState.avgSleepMinutes),
                            unit = "",
                            accentColor = AccentSleep,
                            icon = Icons.Default.Bedtime,
                            subtitle = stringResource(R.string.sleep_subtitle),
                            onClick = { onNavigateToDetail("sleep") }
                        )
                    }
                    item {
                        BespokeMetricTile(
                            title = stringResource(R.string.category_weight),
                            value =
                                if (uiState.latestWeight != null)
                                    String.format(
                                        java.util.Locale.getDefault(),
                                        "%.1f",
                                        uiState.latestWeight
                                    )
                                else stringResource(R.string.no_data_placeholder),
                            unit =
                                if (uiState.latestWeight != null)
                                    stringResource(R.string.unit_kg)
                                else "",
                            accentColor = AccentWeight,
                            icon = Icons.Default.MonitorWeight,
                            subtitle = stringResource(R.string.weight_subtitle),
                            onClick = { onNavigateToDetail("weight") }
                        )
                    }
                    item {
                        BespokeMetricTile(
                            title = stringResource(R.string.category_calories),
                            value = "${uiState.activeCaloriesToday}",
                            unit = stringResource(R.string.unit_kcal),
                            accentColor = AccentCalories,
                            icon = Icons.Default.LocalFireDepartment,
                            subtitle =
                                stringResource(
                                    R.string.calories_subtitle,
                                    uiState.basalCaloriesToday
                                ),
                            onClick = { onNavigateToDetail("calories") }
                        )
                    }
                    item {
                        BespokeMetricTile(
                            title = stringResource(R.string.category_exercises),
                            value = "${uiState.exerciseCount}",
                            unit = stringResource(R.string.unit_sessions),
                            accentColor = AccentExercise,
                            icon = Icons.Default.FitnessCenter,
                            subtitle = stringResource(R.string.exercises_subtitle),
                            onClick = { onNavigateToDetail("activity") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryCard(
    title: String,
    value: String,
    subtitle: String,
    backgroundColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = Dimens.elevationNone)
    ) {
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(Dimens.spacingLarge)) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )

                Column {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun formatMinutesToHours(minutes: Long): String {
    if (minutes <= 0) return stringResource(R.string.no_data_placeholder)
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) {
        stringResource(R.string.format_duration_hours_minutes, h, m)
    } else {
        stringResource(R.string.format_duration_minutes, m)
    }
}

@LightDarkPreview
@Composable
private fun CategoryCardPreview() {
    ThemedPreview {
        CategoryCard(
            title = "Peso",
            value = "78.4 kg",
            subtitle = "Último registro",
            backgroundColor = AccentWeight,
            onClick = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DashboardContentPreview() {
    ThemedPreview {
        DashboardContent(
            uiState =
                DashboardUiState(
                    stepsToday = 8420,
                    latestWeight = 78.4,
                    avgSleepMinutes = 450, // 7h 30m
                    avgHeartRate = 72,
                    activeCaloriesToday = 450,
                    basalCaloriesToday = 1800,
                    exerciseCount = 2
                ),
            isSyncing = false,
            onSyncClick = {},
            onNavigateToDetail = {},
            onNavigateToAnalysis = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DashboardContentEmptyPreview() {
    ThemedPreview {
        DashboardContent(
            uiState = DashboardUiState(),
            isSyncing = false,
            onSyncClick = {},
            onNavigateToDetail = {},
            onNavigateToAnalysis = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DashboardContentSyncingPreview() {
    ThemedPreview {
        DashboardContent(
            uiState =
                DashboardUiState(
                    stepsToday = 4200,
                    latestWeight = 78.4,
                    avgSleepMinutes = 420,
                    avgHeartRate = 68,
                    activeCaloriesToday = 200,
                    basalCaloriesToday = 1500,
                    exerciseCount = 1,
                    isSyncing = true
                ),
            isSyncing = true,
            onSyncClick = {},
            onNavigateToDetail = {},
            onNavigateToAnalysis = {}
        )
    }
}
