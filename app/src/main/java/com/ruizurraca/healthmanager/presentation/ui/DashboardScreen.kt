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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.presentation.viewmodel.DashboardUiState
import com.ruizurraca.healthmanager.presentation.viewmodel.DashboardViewModel
import com.ruizurraca.healthmanager.ui.theme.AccentCalories
import com.ruizurraca.healthmanager.ui.theme.AccentExercise
import com.ruizurraca.healthmanager.ui.theme.AccentHeartRate
import com.ruizurraca.healthmanager.ui.theme.AccentSleep
import com.ruizurraca.healthmanager.ui.theme.AccentSteps
import com.ruizurraca.healthmanager.ui.theme.AccentWeight
import com.ruizurraca.healthmanager.ui.theme.AiPrimary
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.SurfacePrimary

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
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                actions = {
                    IconButton(onClick = onSyncClick) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.content_desc_sync_all),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfacePrimary
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToAnalysis,
                containerColor = AiPrimary,
                contentColor = Color.White,
                icon = {
                    Icon(
                        Icons.Default.Stars,
                        contentDescription = stringResource(R.string.dashboard_ai_analysis_button)
                    )
                },
                text = { Text(stringResource(R.string.dashboard_ai_analysis_button)) },
                shape = RoundedCornerShape(Dimens.cornerRadiusMedium)
            )
        },
        containerColor = SurfacePrimary
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isSyncing,
            onRefresh = onSyncClick,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Dimens.spacingLarge)
            ) {
                Text(
                    text = stringResource(R.string.dashboard_today_health_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = Dimens.spacingLarge)
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingLarge),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingLarge),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_steps),
                            value = stringResource(R.string.steps_count, uiState.stepsToday),
                            subtitle = stringResource(R.string.steps_subtitle),
                            backgroundColor = AccentSteps,
                            onClick = { onNavigateToDetail("steps") }
                        )
                    }
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_weight),
                            value = if (uiState.latestWeight != null) stringResource(
                                R.string.format_weight,
                                uiState.latestWeight
                            ) else stringResource(R.string.no_data_placeholder),
                            subtitle = stringResource(R.string.weight_subtitle),
                            backgroundColor = AccentWeight,
                            onClick = { onNavigateToDetail("weight") }
                        )
                    }
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_sleep),
                            value = formatMinutesToHours(uiState.avgSleepMinutes),
                            subtitle = stringResource(R.string.sleep_subtitle),
                            backgroundColor = AccentSleep,
                            onClick = { onNavigateToDetail("sleep") }
                        )
                    }
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_heart_rate_detail),
                            value = if (uiState.avgHeartRate > 0) stringResource(
                                R.string.bpm_format,
                                uiState.avgHeartRate
                            ) else stringResource(R.string.no_data_placeholder),
                            subtitle = stringResource(R.string.heart_rate_subtitle),
                            backgroundColor = AccentHeartRate,
                            onClick = { onNavigateToDetail("heart_rate") }
                        )
                    }
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_calories),
                            value = stringResource(
                                R.string.kcal_format,
                                uiState.activeCaloriesToday
                            ),
                            subtitle = stringResource(
                                R.string.calories_subtitle,
                                uiState.basalCaloriesToday
                            ),
                            backgroundColor = AccentCalories,
                            onClick = { onNavigateToDetail("calories") }
                        )
                    }
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_exercises),
                            value = "${uiState.exerciseCount}",
                            subtitle = stringResource(R.string.exercises_subtitle),
                            backgroundColor = AccentExercise,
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.spacingLarge)
        ) {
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

@androidx.compose.ui.tooling.preview.Preview(
    showBackground = true,
    backgroundColor = 0xFF13131B,
    widthDp = 200
)
@Composable
private fun CategoryCardPreview() {
    CategoryCard(
        title = "Peso",
        value = "78.4 kg",
        subtitle = "Último registro",
        backgroundColor = AccentWeight,
        onClick = {}
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun DashboardContentPreview() {
    DashboardContent(
        uiState = DashboardUiState(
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

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun DashboardContentEmptyPreview() {
    DashboardContent(
        uiState = DashboardUiState(),
        isSyncing = false,
        onSyncClick = {},
        onNavigateToDetail = {},
        onNavigateToAnalysis = {}
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun DashboardContentSyncingPreview() {
    DashboardContent(
        uiState = DashboardUiState(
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

