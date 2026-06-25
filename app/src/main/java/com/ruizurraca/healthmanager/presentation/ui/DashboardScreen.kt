package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.presentation.viewmodel.DashboardUiState
import com.ruizurraca.healthmanager.presentation.viewmodel.DashboardViewModel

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
                    containerColor = Color(0xFF0F172A)
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToAnalysis,
                containerColor = Color(0xFF6366F1), // Indigo
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Star, contentDescription = stringResource(R.string.dashboard_ai_analysis_button)) },
                text = { Text(stringResource(R.string.dashboard_ai_analysis_button)) },
                shape = RoundedCornerShape(16.dp)
            )
        },
        containerColor = Color(0xFF0F172A) // Dark Slate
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
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.dashboard_today_health_title),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_steps),
                            value = stringResource(R.string.steps_count, uiState.stepsToday),
                            subtitle = stringResource(R.string.steps_subtitle),
                            gradientColors = listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)), // Blue
                            onClick = { onNavigateToDetail("steps") }
                        )
                    }
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_weight),
                            value = if (uiState.latestWeight != null) stringResource(R.string.format_weight, uiState.latestWeight) else stringResource(R.string.no_data_placeholder),
                            subtitle = stringResource(R.string.weight_subtitle),
                            gradientColors = listOf(Color(0xFF10B981), Color(0xFF047857)), // Emerald
                            onClick = { onNavigateToDetail("weight") }
                        )
                    }
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_sleep),
                            value = formatMinutesToHours(uiState.avgSleepMinutes),
                            subtitle = stringResource(R.string.sleep_subtitle),
                            gradientColors = listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9)), // Purple
                            onClick = { onNavigateToDetail("sleep") }
                        )
                    }
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_heart_rate_detail),
                            value = if (uiState.avgHeartRate > 0) stringResource(R.string.bpm_format, uiState.avgHeartRate) else stringResource(R.string.no_data_placeholder),
                            subtitle = stringResource(R.string.heart_rate_subtitle),
                            gradientColors = listOf(Color(0xFFEF4444), Color(0xFFB91C1C)), // Red
                            onClick = { onNavigateToDetail("heart_rate") }
                        )
                    }
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_calories),
                            value = stringResource(R.string.kcal_format, uiState.activeCaloriesToday),
                            subtitle = stringResource(R.string.calories_subtitle, uiState.basalCaloriesToday),
                            gradientColors = listOf(Color(0xFFF59E0B), Color(0xFFB45309)), // Amber
                            onClick = { onNavigateToDetail("calories") }
                        )
                    }
                    item {
                        CategoryCard(
                            title = stringResource(R.string.category_exercises),
                            value = "${uiState.exerciseCount}",
                            subtitle = stringResource(R.string.exercises_subtitle),
                            gradientColors = listOf(Color(0xFFEC4899), Color(0xFFBE185D)), // Pink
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
    gradientColors: List<Color>,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(gradientColors))
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f)
                )
                
                Column {
                    Text(
                        text = value,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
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

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A, widthDp = 200)
@Composable
private fun CategoryCardPreview() {
    CategoryCard(
        title = "Peso",
        value = "78.4 kg",
        subtitle = "Último registro",
        gradientColors = listOf(Color(0xFF10B981), Color(0xFF047857)),
        onClick = {}
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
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

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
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

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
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

