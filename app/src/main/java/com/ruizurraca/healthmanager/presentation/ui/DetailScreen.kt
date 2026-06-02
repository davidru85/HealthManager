package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.domain.analytics.DailyHeartRateSummary
import com.ruizurraca.healthmanager.domain.analytics.DailySleepDuration
import com.ruizurraca.healthmanager.domain.analytics.DailyStepsSummary
import com.ruizurraca.healthmanager.domain.analytics.HeartRateAnalytics
import com.ruizurraca.healthmanager.domain.analytics.SleepAnalytics
import com.ruizurraca.healthmanager.domain.analytics.StepsAnalytics
import com.ruizurraca.healthmanager.domain.analytics.WeightAnalytics
import com.ruizurraca.healthmanager.domain.analytics.WeightSeries
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.SyncMetadata
import com.ruizurraca.healthmanager.presentation.ui.components.SleepDurationBarChart
import com.ruizurraca.healthmanager.presentation.ui.components.WeightEvolutionChart
import com.ruizurraca.healthmanager.presentation.viewmodel.DetailViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    onBack: () -> Unit,
    onNavigateToAnalysis: (String) -> Unit,
    onNavigateToStepDay: (Long) -> Unit = {},
    onNavigateToSleepDay: (String) -> Unit = {},
    onNavigateToHeartRateDay: (Long) -> Unit = {},
    onNavigateToActivityDetail: (String) -> Unit = {}
) {
    val records by viewModel.records.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncMetadata by viewModel.syncMetadata.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = getCategoryTitle(viewModel.category),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.syncCategory() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sync category",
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
                onClick = { onNavigateToAnalysis(viewModel.category) },
                containerColor = Color(0xFF6366F1), // Indigo
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Star, contentDescription = "Category Analysis") },
                text = { Text("Tendencias de IA") },
                shape = RoundedCornerShape(16.dp)
            )
        },
        containerColor = Color(0xFF0F172A)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Show sync status / warnings
            syncMetadata?.let { meta ->
                val limitDays = java.time.Duration.between(meta.fullSyncStartBoundary ?: Instant.now(), meta.fullSyncEndBoundary ?: Instant.now()).toDays()
                
                if (limitDays <= 31 && meta.lastFullSyncStatus == SyncMetadata.SyncStatus.COMPLETED) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF78350F)), // Dark Amber
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "History Limit Notice",
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Mostrando últimos 30 días. Concede permisos de Historial completo para sincronizar rangos más amplios.",
                                color = Color(0xFFFDE68A),
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            if (isSyncing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    color = Color(0xFF6366F1),
                    trackColor = Color(0xFF334155)
                )
            }

            if (records.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No hay registros guardados localmente.",
                        color = Color(0xFF64748B),
                        fontSize = 16.sp
                    )
                }
            } else {
                val isSteps = viewModel.category.equals("steps", ignoreCase = true)
                val isSleep = viewModel.category.equals("sleep", ignoreCase = true)
                val isWeight = viewModel.category.equals("weight", ignoreCase = true)
                val isHeartRate = viewModel.category.equals("heart_rate", ignoreCase = true)
                val isActivity = viewModel.category.equals("activity", ignoreCase = true)
                val stepSummaries = remember(records, isSteps) {
                    if (isSteps) {
                        StepsAnalytics.groupByDay(records.filterIsInstance<HealthRecord.Steps>())
                    } else {
                        emptyList()
                    }
                }
                val heartRateSummaries = remember(records, isHeartRate) {
                    if (isHeartRate) {
                        HeartRateAnalytics.groupByDay(records.filterIsInstance<HealthRecord.HeartRate>())
                    } else {
                        emptyList()
                    }
                }
                val sleepDurations = remember(records, isSleep) {
                    if (isSleep) {
                        SleepAnalytics.dailyDurations(records.filterIsInstance<HealthRecord.Sleep>())
                    } else {
                        emptyList()
                    }
                }
                val weightSeries = remember(records, isWeight) {
                    if (isWeight) {
                        WeightAnalytics.lastYearSeries(records.filterIsInstance<HealthRecord.Weight>())
                    } else {
                        WeightSeries.EMPTY
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when {
                        isSteps -> {
                            items(stepSummaries, key = { it.date.toEpochDay() }) { summary ->
                                DailyStepsItem(
                                    summary = summary,
                                    onClick = { onNavigateToStepDay(summary.date.toEpochDay()) }
                                )
                            }
                        }
                        isSleep -> {
                            if (sleepDurations.any { it.hasData }) {
                                item(key = "sleep_chart") {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                "Duración (últimos 7 días)",
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF8B5CF6),
                                                fontSize = 14.sp
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            SleepDurationBarChart(days = sleepDurations)
                                        }
                                    }
                                }
                            }
                            items(records, key = { it.id }) { record ->
                                RecordItem(
                                    record = record,
                                    onClick = { onNavigateToSleepDay(record.id) }
                                )
                            }
                        }
                        isHeartRate -> {
                            items(heartRateSummaries, key = { it.date.toEpochDay() }) { summary ->
                                DailyHeartRateItem(
                                    summary = summary,
                                    onClick = { onNavigateToHeartRateDay(summary.date.toEpochDay()) }
                                )
                            }
                        }
                        isWeight -> {
                            if (!weightSeries.isEmpty) {
                                item(key = "weight_chart") {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                "Evolución (último año)",
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF10B981),
                                                fontSize = 14.sp
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            WeightEvolutionChart(series = weightSeries)
                                        }
                                    }
                                }
                            }
                            items(records, key = { it.id }) { record ->
                                RecordItem(record)
                            }
                        }
                        isActivity -> {
                            items(records, key = { it.id }) { record ->
                                RecordItem(
                                    record = record,
                                    onClick = { onNavigateToActivityDetail(record.id) }
                                )
                            }
                        }
                        else -> {
                            items(records) { record ->
                                RecordItem(record)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyStepsItem(summary: DailyStepsSummary, onClick: () -> Unit) {
    val today = LocalDate.now()
    val label = when (summary.date) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> summary.date.format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale("es", "ES")))
            .replaceFirstChar { it.uppercase() }
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontWeight = FontWeight.Bold, color = Color(0xFF3B82F6), fontSize = 14.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${summary.totalSteps} pasos", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    summary.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Ver detalle por hora",
                tint = Color(0xFF64748B)
            )
        }
    }
}

@Composable
fun DailyHeartRateItem(summary: DailyHeartRateSummary, onClick: () -> Unit) {
    val today = LocalDate.now()
    val label = when (summary.date) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> summary.date.format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale("es", "ES")))
            .replaceFirstChar { it.uppercase() }
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444), fontSize = 14.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    if (summary.hasData) "${summary.avgBpm} lpm" else "-- lpm",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (summary.hasData) {
                    Text(
                        "Mín: ${summary.minBpm} | Máx: ${summary.maxBpm} lpm",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                } else {
                    Text(
                        "Sin lecturas",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Ver detalle por hora",
                tint = Color(0xFF64748B)
            )
        }
    }
}

@Composable
fun RecordItem(record: HealthRecord, onClick: (() -> Unit)? = null) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            when (record) {
                is HealthRecord.Steps -> {
                    Text("Pasos", fontWeight = FontWeight.Bold, color = Color(0xFF3B82F6), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${record.count} pasos", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${formatTime(record.startTime)} - ${formatTime(record.endTime)} (${formatDate(record.startTime)})",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
                is HealthRecord.Weight -> {
                    Text("Peso Corporal", fontWeight = FontWeight.Bold, color = Color(0xFF10B981), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${record.weightKg} kg", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(formatDateTime(record.time), color = Color(0xFF94A3B8), fontSize = 12.sp)
                }
                is HealthRecord.Sleep -> {
                    Text("Sesión de Sueño", fontWeight = FontWeight.Bold, color = Color(0xFF8B5CF6), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(formatSleepDuration(record.durationMinutes), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${formatDateTime(record.startTime)} a ${formatDateTime(record.endTime)}",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
                is HealthRecord.HeartRate -> {
                    Text("Frecuencia Cardíaca", fontWeight = FontWeight.Bold, color = Color(0xFFEF4444), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Promedio: ${record.avgBpm} lpm", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Mín: ${record.minBpm} lpm | Máx: ${record.maxBpm} lpm", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${formatDateTime(record.startTime)} (${record.samples.size} lecturas)",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
                is HealthRecord.Calories -> {
                    val color = if (record.type == HealthRecord.Calories.CalorieType.ACTIVE) Color(0xFFF59E0B) else Color(0xFF64748B)
                    Text(
                        if (record.type == HealthRecord.Calories.CalorieType.ACTIVE) "Calorías Activas" else "Calorías Basales (BMR)",
                        fontWeight = FontWeight.Bold,
                        color = color,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${record.calories.toInt()} kcal", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(formatDateTime(record.startTime), color = Color(0xFF94A3B8), fontSize = 12.sp)
                }
                is HealthRecord.ExerciseActivity -> {
                    Text("Actividad Registrada", fontWeight = FontWeight.Bold, color = Color(0xFFEC4899), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(record.exerciseType, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    record.title?.let {
                        Text(it, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                    }
                    record.notes?.let {
                        Text(it, color = Color(0xFF94A3B8), fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${formatDateTime(record.startTime)} - ${formatDateTime(record.endTime)}",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
            }
          }
          if (onClick != null) {
              Icon(
                  imageVector = Icons.Default.ChevronRight,
                  contentDescription = "Ver detalle",
                  tint = Color(0xFF64748B)
              )
          }
        }
    }
}

private fun getCategoryTitle(category: String): String {
    return when (category.lowercase()) {
        "steps" -> "Pasos"
        "weight" -> "Peso"
        "sleep" -> "Sueño"
        "heart_rate" -> "Ritmo Cardíaco"
        "calories" -> "Calorías"
        "activity" -> "Ejercicios"
        else -> category
    }
}

private fun formatTime(instant: Instant): String {
    val formatter = DateTimeFormatter.ofPattern("HH:mm")
    val localDateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
    return localDateTime.format(formatter)
}

private fun formatDate(instant: Instant): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val localDateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
    return localDateTime.format(formatter)
}

private fun formatDateTime(instant: Instant): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    val localDateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
    return localDateTime.format(formatter)
}

private fun formatSleepDuration(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

private val previewInstant: Instant = Instant.parse("2026-05-10T08:30:00Z")

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun RecordItemStepsPreview() {
    RecordItem(
        HealthRecord.Steps("s1", previewInstant, "pkg", previewInstant, previewInstant.plusSeconds(3600), 4200)
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun RecordItemWeightPreview() {
    RecordItem(HealthRecord.Weight("w1", previewInstant, "pkg", previewInstant, 78.4))
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun RecordItemSleepPreview() {
    RecordItem(
        HealthRecord.Sleep("sl1", previewInstant, "pkg", previewInstant, previewInstant.plusSeconds(27000), 450),
        onClick = {}
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun RecordItemHeartRatePreview() {
    RecordItem(
        HealthRecord.HeartRate("h1", previewInstant, "pkg", previewInstant, previewInstant.plusSeconds(600), 58, 142, 72, emptyList())
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun RecordItemCaloriesPreview() {
    RecordItem(
        HealthRecord.Calories("c1", previewInstant, "pkg", previewInstant, previewInstant.plusSeconds(3600), 320.0, HealthRecord.Calories.CalorieType.ACTIVE)
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun RecordItemExercisePreview() {
    RecordItem(
        HealthRecord.ExerciseActivity("e1", previewInstant, "pkg", previewInstant, previewInstant.plusSeconds(3600), "Carrera", "Carrera matutina", "Ritmo suave")
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun DailyStepsItemPreview() {
    DailyStepsItem(
        summary = DailyStepsSummary(LocalDate.of(2026, 5, 10), 9820, emptyList()),
        onClick = {}
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun DailyHeartRateItemPreview() {
    DailyHeartRateItem(
        summary = DailyHeartRateSummary(LocalDate.of(2026, 5, 10), 74, 52, 140, 103),
        onClick = {}
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun DailyHeartRateItemEmptyPreview() {
    DailyHeartRateItem(
        summary = DailyHeartRateSummary(LocalDate.now(), 0, 0, 0, 0),
        onClick = {}
    )
}
