package com.ruizurraca.healthmanager.presentation.ui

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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.presentation.ui.components.ActivityHeartRateChart
import com.ruizurraca.healthmanager.presentation.ui.components.ChampagneButton
import com.ruizurraca.healthmanager.presentation.ui.components.EditorialHeader
import com.ruizurraca.healthmanager.presentation.viewmodel.ActivityDetailState
import com.ruizurraca.healthmanager.presentation.viewmodel.ActivityDetailViewModel
import com.ruizurraca.healthmanager.ui.theme.AccentExercise
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.SurfaceContainer
import com.ruizurraca.healthmanager.ui.theme.SurfacePrimary
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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
            EditorialHeader(
                title = stringResource(R.string.activity_detail_title),
                subtitle = state.activity?.startTime?.atZone(zone)?.format(dateFormatter)
                    ?.replaceFirstChar { it.uppercase() },
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            if (state.activity != null) {
                ChampagneButton(
                    text = stringResource(R.string.button_consult_ai),
                    onClick = onConsultAi,
                    icon = Icons.Default.Star
                )
            }
        },
        containerColor = SurfacePrimary
    ) { innerPadding ->
        val activity = state.activity
        if (activity == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.activity_not_found),
                    color = OnSurfaceVariant,
                    fontSize = 16.sp
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Dimens.spacingLarge)
                .verticalScroll(rememberScrollState())
        ) {
            val dateLabel = activity.startTime.atZone(zone).toLocalDate()
                .format(dateFormatter).replaceFirstChar { it.uppercase() }
            Text(dateLabel, color = OnSurfaceVariant, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(Dimens.spacingSmall))
            Text(
                activity.exerciseType,
                color = OnSurface,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )
            activity.title?.let {
                Spacer(modifier = Modifier.height(Dimens.spacingExtraSmall))
                Text(it, color = AccentExercise, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(Dimens.spacingExtraSmall))
            Text(
                "${activity.startTime.atZone(zone).format(timeFormatter)} - " +
                        activity.endTime.atZone(zone).format(timeFormatter),
                color = OnSurfaceVariant,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(Dimens.spacingExtraLarge))

            // Core metrics — always present.
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
                shape = RoundedCornerShape(Dimens.cornerRadiusMedium)
            ) {
                Column(modifier = Modifier.padding(Dimens.spacingLarge)) {
                    Text(
                        stringResource(R.string.label_summary),
                        color = OnSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))
                    DetailRow(stringResource(R.string.label_type), activity.exerciseType)
                    DetailRow(
                        stringResource(R.string.label_duration),
                        formatActivityDuration(state.durationMinutes)
                    )
                    DetailRow(
                        stringResource(R.string.label_start),
                        activity.startTime.atZone(zone).format(timeFormatter)
                    )
                    DetailRow(
                        stringResource(R.string.label_end),
                        activity.endTime.atZone(zone).format(timeFormatter)
                    )
                }
            }

            // Heart-rate trace — shown when readings overlap the activity window.
            if (state.heartRateSamples.isNotEmpty()) {
                Spacer(modifier = Modifier.height(Dimens.spacingLarge))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
                    shape = RoundedCornerShape(Dimens.cornerRadiusMedium)
                ) {
                    Column(modifier = Modifier.padding(Dimens.spacingLarge)) {
                        Text(
                            stringResource(R.string.label_heart_rate),
                            color = OnSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))
                        ActivityHeartRateChart(
                            samples = state.heartRateSamples,
                            start = activity.startTime,
                            end = activity.endTime,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Optional fields — only shown when present.
            if (activity.title != null || activity.notes != null) {
                Spacer(modifier = Modifier.height(Dimens.spacingLarge))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
                    shape = RoundedCornerShape(Dimens.cornerRadiusMedium)
                ) {
                    Column(modifier = Modifier.padding(Dimens.spacingLarge)) {
                        Text(
                            stringResource(R.string.label_details),
                            color = OnSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))
                        activity.title?.let { DetailRow(stringResource(R.string.label_title), it) }
                        activity.notes?.let { DetailRow(stringResource(R.string.label_notes), it) }
                    }
                }
            }

            // Provenance — always available.
            Spacer(modifier = Modifier.height(Dimens.spacingLarge))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
                shape = RoundedCornerShape(Dimens.cornerRadiusMedium)
            ) {
                Column(modifier = Modifier.padding(Dimens.spacingLarge)) {
                    Text(
                        stringResource(R.string.label_origin),
                        color = OnSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))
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
            .padding(vertical = Dimens.spacingSmall),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = OnSurfaceVariant, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(Dimens.spacingMediumLarge))
        Text(
            value,
            color = OnSurface,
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
    durationMinutes = 90,
    heartRateSamples = (0..90 step 3).map { min ->
        HealthRecord.HeartRateSample(
            time = previewStart.plusSeconds(min * 60L),
            bpm = 110 + (min * 2) % 55
        )
    }
)

@LightDarkPreview
@Composable
private fun ActivityDetailContentFullPreview() {
    ThemedPreview {
        ActivityDetailContent(
            state = previewActivityState("Carrera matutina", "Ritmo suave por el parque"),
            onBack = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun ActivityDetailContentMinimalPreview() {
    ThemedPreview {
        ActivityDetailContent(
            state = previewActivityState(title = null, notes = null),
            onBack = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun ActivityDetailContentEmptyPreview() {
    ThemedPreview {
        ActivityDetailContent(state = ActivityDetailState(activity = null), onBack = {})
    }
}
