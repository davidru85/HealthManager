package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.presentation.viewmodel.ActivityDetailState
import com.ruizurraca.healthmanager.presentation.viewmodel.ActivityDetailViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ActivityPink = Color(0xFFEC4899)

@Composable
fun ActivityDetailScreen(
    viewModel: ActivityDetailViewModel,
    onBack: () -> Unit,
    onConsultAi: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    ActivityDetailContent(state = state, onBack = onBack, onConsultAi = onConsultAi)
}

/**
 * Stateless body of the activity-detail screen. Driven entirely by [ActivityDetailState]
 * and an [onBack] callback, so it is fully previewable. Optional fields (title, notes) are
 * only rendered when the activity actually carries them — some activities have richer data
 * than others.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDetailContent(
    state: ActivityDetailState,
    onBack: () -> Unit,
    onConsultAi: () -> Unit = {}
) {
    val zone = ZoneId.systemDefault()
    val datePattern = stringResource(R.string.date_header_format)
    val dateFormatter = DateTimeFormatter.ofPattern(datePattern, Locale.getDefault())
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.activity_detail_title), fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.content_desc_back), tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F172A))
            )
        },
        floatingActionButton = {
            if (state.activity != null) {
                ExtendedFloatingActionButton(
                    onClick = onConsultAi,
                    containerColor = Color(0xFF6366F1), // Indigo
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.Star, contentDescription = stringResource(R.string.button_consult_ai)) },
                    text = { Text(stringResource(R.string.button_consult_ai)) },
                    shape = RoundedCornerShape(16.dp)
                )
            }
        },
        containerColor = Color(0xFF0F172A)
    ) { innerPadding ->
        val activity = state.activity
        if (activity == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.activity_not_found), color = Color(0xFF64748B), fontSize = 16.sp)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            val dateLabel = activity.startTime.atZone(zone).toLocalDate()
                .format(dateFormatter).replaceFirstChar { it.uppercase() }
            Text(dateLabel, color = Color(0xFF94A3B8), fontSize = 14.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                activity.exerciseType,
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )
            activity.title?.let {
                Spacer(modifier = Modifier.height(2.dp))
                Text(it, color = ActivityPink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "${activity.startTime.atZone(zone).format(timeFormatter)} - " +
                    activity.endTime.atZone(zone).format(timeFormatter),
                color = Color(0xFF94A3B8),
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(20.dp))

            // Core metrics — always present.
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.label_summary), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    DetailRow(stringResource(R.string.label_type), activity.exerciseType)
                    DetailRow(stringResource(R.string.label_duration), formatActivityDuration(state.durationMinutes))
                    DetailRow(stringResource(R.string.label_start), activity.startTime.atZone(zone).format(timeFormatter))
                    DetailRow(stringResource(R.string.label_end), activity.endTime.atZone(zone).format(timeFormatter))
                }
            }

            // Optional fields — only shown when present.
            if (activity.title != null || activity.notes != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.label_details), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))
                        activity.title?.let { DetailRow(stringResource(R.string.label_title), it) }
                        activity.notes?.let { DetailRow(stringResource(R.string.label_notes), it) }
                    }
                }
            }

            // Provenance — always available.
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.label_origin), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    DetailRow(stringResource(R.string.label_source), activity.packageName)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = Color(0xFF94A3B8), fontSize = 14.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            value,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun formatActivityDuration(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) {
        stringResource(R.string.format_duration_hours_minutes, h, m)
    } else {
        stringResource(R.string.format_duration_minutes, m)
    }
}


private val previewStart: Instant = Instant.parse("2026-05-10T08:00:00Z")
private val previewEnd: Instant = Instant.parse("2026-05-10T09:30:00Z")

private fun previewActivityState(title: String?, notes: String?) = ActivityDetailState(
    activity = HealthRecord.ExerciseActivity(
        id = "e1",
        lastModifiedTime = previewStart,
        packageName = "com.google.android.apps.fitness",
        startTime = previewStart,
        endTime = previewEnd,
        exerciseType = "Running",
        title = title,
        notes = notes
    ),
    durationMinutes = 90
)

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun ActivityDetailContentFullPreview() {
    ActivityDetailContent(
        state = previewActivityState("Carrera matutina", "Ritmo suave por el parque"),
        onBack = {}
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun ActivityDetailContentMinimalPreview() {
    ActivityDetailContent(
        state = previewActivityState(title = null, notes = null),
        onBack = {}
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun ActivityDetailContentEmptyPreview() {
    ActivityDetailContent(state = ActivityDetailState(activity = null), onBack = {})
}
