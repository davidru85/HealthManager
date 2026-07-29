package com.ruizurraca.healthmanager.presentation.ui

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.analytics.DailyHeartRateSummary
import com.ruizurraca.healthmanager.domain.analytics.DailyStepsSummary
import com.ruizurraca.healthmanager.domain.analytics.HeartRateAnalytics
import com.ruizurraca.healthmanager.domain.analytics.SleepAnalytics
import com.ruizurraca.healthmanager.domain.analytics.StepsAnalytics
import com.ruizurraca.healthmanager.domain.analytics.WeightAnalytics
import com.ruizurraca.healthmanager.domain.analytics.WeightSeries
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.SyncMetadata
import com.ruizurraca.healthmanager.presentation.ui.components.BespokeCard
import com.ruizurraca.healthmanager.presentation.ui.components.ChampagneButton
import com.ruizurraca.healthmanager.presentation.ui.components.EditorialHeader
import com.ruizurraca.healthmanager.presentation.ui.components.SectionLabel
import com.ruizurraca.healthmanager.presentation.ui.components.SleepDurationBarChart
import com.ruizurraca.healthmanager.presentation.ui.components.WeightEvolutionChart
import com.ruizurraca.healthmanager.presentation.viewmodel.DetailViewModel
import com.ruizurraca.healthmanager.ui.theme.AccentCalories
import com.ruizurraca.healthmanager.ui.theme.AccentExercise
import com.ruizurraca.healthmanager.ui.theme.AccentHeartRate
import com.ruizurraca.healthmanager.ui.theme.AccentSleep
import com.ruizurraca.healthmanager.ui.theme.AccentSteps
import com.ruizurraca.healthmanager.ui.theme.AccentWeight
import com.ruizurraca.healthmanager.ui.theme.AiPrimary
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceDisabled
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.OnWarningContainer
import com.ruizurraca.healthmanager.ui.theme.SurfaceContainer
import com.ruizurraca.healthmanager.ui.theme.SurfacePrimary
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview
import com.ruizurraca.healthmanager.ui.theme.Warning
import com.ruizurraca.healthmanager.ui.theme.WarningContainer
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
    onNavigateToActivityDetail: (String) -> Unit = {},
    onNavigateToWeightDetail: (String) -> Unit = {}
) {
    val records by viewModel.records.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncMetadata by viewModel.syncMetadata.collectAsState()

    DetailContent(
        category = viewModel.category,
        records = records,
        isSyncing = isSyncing,
        syncMetadata = syncMetadata,
        onBack = onBack,
        onSyncCategory = { viewModel.syncCategory() },
        onNavigateToAnalysis = onNavigateToAnalysis,
        onNavigateToStepDay = onNavigateToStepDay,
        onNavigateToSleepDay = onNavigateToSleepDay,
        onNavigateToHeartRateDay = onNavigateToHeartRateDay,
        onNavigateToActivityDetail = onNavigateToActivityDetail,
        onNavigateToWeightDetail = onNavigateToWeightDetail
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailContent(
    category: String,
    records: List<HealthRecord>,
    isSyncing: Boolean,
    syncMetadata: SyncMetadata?,
    onBack: () -> Unit,
    onSyncCategory: () -> Unit,
    onNavigateToAnalysis: (String) -> Unit,
    onNavigateToStepDay: (Long) -> Unit,
    onNavigateToSleepDay: (String) -> Unit,
    onNavigateToHeartRateDay: (Long) -> Unit,
    onNavigateToActivityDetail: (String) -> Unit,
    onNavigateToWeightDetail: (String) -> Unit
) {
    Scaffold(
        topBar = {
            EditorialHeader(
                title = getCategoryTitle(category),
                subtitle = stringResource(R.string.category_telemetry_subtitle),
                onBackClick = onBack,
                onSyncClick = onSyncCategory,
                isSyncing = isSyncing
            )
        },
        floatingActionButton = {
            ChampagneButton(
                text = stringResource(R.string.dashboard_ai_analysis_button),
                onClick = { onNavigateToAnalysis(category) },
                icon = Icons.Default.Stars
            )
        },
        containerColor = SurfacePrimary
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Dimens.spacingLarge)
        ) {
            // Show sync status / warnings
            syncMetadata?.let { meta ->
                val limitDays = java.time.Duration.between(
                    meta.fullSyncStartBoundary ?: Instant.now(),
                    meta.fullSyncEndBoundary ?: Instant.now()
                ).toDays()

                if (limitDays <= 31 && meta.lastFullSyncStatus == SyncMetadata.SyncStatus.COMPLETED) {
                    BespokeCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Dimens.spacingMedium),
                        backgroundColor = WarningContainer,
                        borderColor = Warning.copy(alpha = 0.3f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = stringResource(R.string.content_desc_history_limit_notice),
                                tint = Warning,
                                modifier = Modifier.size(Dimens.spacingHuge)
                            )
                            Spacer(modifier = Modifier.width(Dimens.spacingMediumLarge))
                            Text(
                                text = stringResource(R.string.history_limit_notice),
                                color = OnWarningContainer,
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
                        .padding(vertical = Dimens.spacingMedium),
                    color = AiPrimary,
                    trackColor = SurfaceContainer
                )
            }

            if (records.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(R.string.no_records_local),
                        color = OnSurfaceVariant,
                        fontSize = 16.sp
                    )
                }
            } else {
                val isSteps = category.equals("steps", ignoreCase = true)
                val isSleep = category.equals("sleep", ignoreCase = true)
                val isWeight = category.equals("weight", ignoreCase = true)
                val isHeartRate = category.equals("heart_rate", ignoreCase = true)
                val isActivity = category.equals("activity", ignoreCase = true)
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
                    contentPadding = PaddingValues(vertical = Dimens.spacingMediumLarge),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMediumLarge)
                ) {
                    when {
                        isSteps -> {
                            items(stepSummaries, key = { it.date.toEpochDay() }) { summary ->
                                DailyStepsItem(
                                    summary = summary,
                                    onClick = { onNavigateToStepDay(summary.date.toEpochDay()) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        isSleep -> {
                            if (sleepDurations.any { it.hasData }) {
                                item(key = "sleep_chart") {
                                    BespokeCard(modifier = Modifier.fillMaxWidth()) {
                                        SectionLabel(
                                            text = stringResource(
                                                R.string.chart_sleep_duration_title
                                            ),
                                            accentColor = AccentSleep
                                        )
                                        Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))
                                        SleepDurationBarChart(days = sleepDurations)
                                    }
                                }
                            }
                            items(records, key = { it.id }) { record ->
                                RecordItem(
                                    record = record,
                                    onClick = { onNavigateToSleepDay(record.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        isHeartRate -> {
                            items(heartRateSummaries, key = { it.date.toEpochDay() }) { summary ->
                                DailyHeartRateItem(
                                    summary = summary,
                                    onClick = {
                                        onNavigateToHeartRateDay(summary.date.toEpochDay())
                                    },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        isWeight -> {
                            if (!weightSeries.isEmpty) {
                                item(key = "weight_chart") {
                                    BespokeCard(modifier = Modifier.fillMaxWidth()) {
                                        SectionLabel(
                                            text = stringResource(
                                                R.string.chart_weight_evolution_title
                                            ),
                                            accentColor = AccentWeight
                                        )
                                        Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))
                                        WeightEvolutionChart(series = weightSeries)
                                    }
                                }
                            }
                            items(records, key = { it.id }) { record ->
                                RecordItem(
                                    record = record,
                                    onClick = { onNavigateToWeightDetail(record.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        isActivity -> {
                            items(records, key = { it.id }) { record ->
                                RecordItem(
                                    record = record,
                                    onClick = { onNavigateToActivityDetail(record.id) },
                                    modifier = Modifier.animateItem()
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
fun DailyStepsItem(
    summary: DailyStepsSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val label = when (summary.date) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> summary.date.format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale.getDefault()))
            .replaceFirstChar { it.uppercase() }
    }
    BespokeCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = AccentSteps.copy(alpha = 0.2f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(text = label, accentColor = AccentSteps)
                Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                Text(
                    stringResource(R.string.steps_count, summary.totalSteps),
                    color = OnSurface,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(Dimens.spacingExtraSmall))
                Text(
                    summary.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    color = OnSurfaceVariant,
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = stringResource(R.string.content_desc_view_hourly_detail),
                tint = OnSurfaceDisabled
            )
        }
    }
}

@Composable
fun DailyHeartRateItem(
    summary: DailyHeartRateSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val label = when (summary.date) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> summary.date.format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale.getDefault()))
            .replaceFirstChar { it.uppercase() }
    }
    BespokeCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = AccentHeartRate.copy(alpha = 0.2f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(text = label, accentColor = AccentHeartRate)
                Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                Text(
                    if (summary.hasData) stringResource(
                        R.string.bpm_format,
                        summary.avgBpm
                    ) else stringResource(R.string.bpm_empty),
                    color = OnSurface,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(Dimens.spacingExtraSmall))
                if (summary.hasData) {
                    Text(
                        stringResource(R.string.bpm_range_format, summary.minBpm, summary.maxBpm),
                        color = OnSurfaceVariant,
                        fontSize = 12.sp
                    )
                } else {
                    Text(
                        stringResource(R.string.chart_hr_no_readings),
                        color = OnSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = stringResource(R.string.content_desc_view_hourly_detail),
                tint = OnSurfaceDisabled
            )
        }
    }
}

@Composable
fun RecordItem(
    record: HealthRecord,
    onClick: (() -> Unit)? = null,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier
) {
    BespokeCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                when (record) {
                    is HealthRecord.Steps -> {
                        Text(
                            stringResource(R.string.category_steps),
                            fontWeight = FontWeight.Bold,
                            color = AccentSteps,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            stringResource(R.string.steps_count, record.count),
                            color = OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            "${formatTime(record.startTime)} - ${formatTime(record.endTime)} (${
                                formatDate(
                                    record.startTime
                                )
                            })",
                            color = OnSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    is HealthRecord.Weight -> {
                        Text(
                            stringResource(R.string.weight_corporal),
                            fontWeight = FontWeight.Bold,
                            color = AccentWeight,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            stringResource(R.string.format_weight, record.weightKg),
                            color = OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            formatDateTime(record.time),
                            color = OnSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    is HealthRecord.Sleep -> {
                        Text(
                            stringResource(R.string.sleep_session),
                            fontWeight = FontWeight.Bold,
                            color = AccentSleep,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            formatSleepDuration(record.durationMinutes),
                            color = OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            "${formatDateTime(record.startTime)} a ${formatDateTime(record.endTime)}",
                            color = OnSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    is HealthRecord.HeartRate -> {
                        Text(
                            stringResource(R.string.category_heart_rate_detail),
                            fontWeight = FontWeight.Bold,
                            color = AccentHeartRate,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            stringResource(R.string.bpm_avg_format, record.avgBpm),
                            color = OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingExtraSmall))
                        Text(
                            stringResource(
                                R.string.bpm_range_stat_format,
                                record.minBpm,
                                record.maxBpm
                            ), color = OnSurface.copy(alpha = 0.8f), fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            "${formatDateTime(record.startTime)} (${
                                stringResource(
                                    R.string.stat_readings_format,
                                    record.samples.size
                                )
                            })",
                            color = OnSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    is HealthRecord.Calories -> {
                        val color =
                            if (record.type == HealthRecord.Calories.CalorieType.ACTIVE) AccentCalories else OnSurfaceVariant
                        Text(
                            if (record.type == HealthRecord.Calories.CalorieType.ACTIVE) stringResource(
                                R.string.calories_active
                            ) else stringResource(R.string.calories_basal),
                            fontWeight = FontWeight.Bold,
                            color = color,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            stringResource(R.string.kcal_format, record.calories.toInt()),
                            color = OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            formatDateTime(record.startTime),
                            color = OnSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    is HealthRecord.BodyFat -> {
                        Text(
                            stringResource(R.string.body_fat_percentage),
                            fontWeight = FontWeight.Bold,
                            color = AccentWeight,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            stringResource(R.string.format_percentage, record.percentage),
                            color = OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            formatDateTime(record.time),
                            color = OnSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    is HealthRecord.ExerciseActivity -> {
                        Text(
                            stringResource(R.string.activity_recorded),
                            fontWeight = FontWeight.Bold,
                            color = AccentExercise,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            record.exerciseType,
                            color = OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        record.title?.let {
                            Text(it, color = OnSurface.copy(alpha = 0.8f), fontSize = 14.sp)
                        }
                        record.notes?.let {
                            Text(it, color = OnSurfaceVariant, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                        Text(
                            "${formatDateTime(record.startTime)} - ${formatDateTime(record.endTime)}",
                            color = OnSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            if (onClick != null) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = stringResource(R.string.content_desc_view_detail),
                    tint = OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun getCategoryTitle(category: String): String {
    return when (category.lowercase()) {
        "steps" -> stringResource(R.string.category_steps)
        "weight" -> stringResource(R.string.category_weight)
        "sleep" -> stringResource(R.string.category_sleep)
        "heart_rate" -> stringResource(R.string.category_heart_rate)
        "calories" -> stringResource(R.string.category_calories)
        "activity" -> stringResource(R.string.category_exercises)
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

@Composable
private fun formatSleepDuration(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) {
        stringResource(R.string.format_duration_hours_minutes, h, m)
    } else {
        stringResource(R.string.format_duration_minutes, m)
    }
}


private val previewInstant: Instant = Instant.parse("2026-05-10T08:30:00Z")

@LightDarkPreview
@Composable
private fun RecordItemStepsPreview() {
    ThemedPreview {
        RecordItem(
            HealthRecord.Steps(
                "s1",
                previewInstant,
                "pkg",
                previewInstant,
                previewInstant.plusSeconds(3600),
                4200
            )
        )
    }
}

@LightDarkPreview
@Composable
private fun RecordItemWeightPreview() {
    ThemedPreview {
        RecordItem(HealthRecord.Weight("w1", previewInstant, "pkg", previewInstant, 78.4))
    }
}

@LightDarkPreview
@Composable
private fun RecordItemSleepPreview() {
    ThemedPreview {
        RecordItem(
            HealthRecord.Sleep(
                "sl1",
                previewInstant,
                "pkg",
                previewInstant,
                previewInstant.plusSeconds(27000),
                450
            ),
            onClick = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun RecordItemHeartRatePreview() {
    ThemedPreview {
        RecordItem(
            HealthRecord.HeartRate(
                "h1",
                previewInstant,
                "pkg",
                previewInstant,
                previewInstant.plusSeconds(600),
                58,
                142,
                72,
                emptyList()
            )
        )
    }
}

@LightDarkPreview
@Composable
private fun RecordItemCaloriesPreview() {
    ThemedPreview {
        RecordItem(
            HealthRecord.Calories(
                "c1",
                previewInstant,
                "pkg",
                previewInstant,
                previewInstant.plusSeconds(3600),
                320.0,
                HealthRecord.Calories.CalorieType.ACTIVE
            )
        )
    }
}

@LightDarkPreview
@Composable
private fun RecordItemExercisePreview() {
    ThemedPreview {
        RecordItem(
            HealthRecord.ExerciseActivity(
                "e1",
                previewInstant,
                "pkg",
                previewInstant,
                previewInstant.plusSeconds(3600),
                "Carrera",
                "Carrera matutina",
                "Ritmo suave"
            )
        )
    }
}

@LightDarkPreview
@Composable
private fun DailyStepsItemPreview() {
    ThemedPreview {
        DailyStepsItem(
            summary = DailyStepsSummary(LocalDate.of(2026, 5, 10), 9820, emptyList()),
            onClick = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DailyHeartRateItemPreview() {
    ThemedPreview {
        DailyHeartRateItem(
            summary = DailyHeartRateSummary(LocalDate.of(2026, 5, 10), 74, 52, 140, 103),
            onClick = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DailyHeartRateItemEmptyPreview() {
    ThemedPreview {
        DailyHeartRateItem(
            summary = DailyHeartRateSummary(LocalDate.now(), 0, 0, 0, 0),
            onClick = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DetailContentStepsPreview() {
    ThemedPreview {
        DetailContent(
            category = "steps",
            records = listOf(
                HealthRecord.Steps(
                    "s1",
                    previewInstant,
                    "pkg",
                    previewInstant,
                    previewInstant.plusSeconds(3600),
                    4200
                )
            ),
            isSyncing = false,
            syncMetadata = null,
            onBack = {},
            onSyncCategory = {},
            onNavigateToAnalysis = {},
            onNavigateToStepDay = {},
            onNavigateToSleepDay = {},
            onNavigateToHeartRateDay = {},
            onNavigateToActivityDetail = {},
            onNavigateToWeightDetail = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DetailContentWeightPreview() {
    ThemedPreview {
        DetailContent(
            category = "weight",
            records = listOf(
                HealthRecord.Weight("w1", previewInstant, "pkg", previewInstant, 78.4)
            ),
            isSyncing = false,
            syncMetadata = null,
            onBack = {},
            onSyncCategory = {},
            onNavigateToAnalysis = {},
            onNavigateToStepDay = {},
            onNavigateToSleepDay = {},
            onNavigateToHeartRateDay = {},
            onNavigateToActivityDetail = {},
            onNavigateToWeightDetail = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DetailContentSleepPreview() {
    ThemedPreview {
        DetailContent(
            category = "sleep",
            records = listOf(
                HealthRecord.Sleep(
                    "sl1",
                    previewInstant,
                    "pkg",
                    previewInstant,
                    previewInstant.plusSeconds(27000),
                    450
                )
            ),
            isSyncing = false,
            syncMetadata = null,
            onBack = {},
            onSyncCategory = {},
            onNavigateToAnalysis = {},
            onNavigateToStepDay = {},
            onNavigateToSleepDay = {},
            onNavigateToHeartRateDay = {},
            onNavigateToActivityDetail = {},
            onNavigateToWeightDetail = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DetailContentHeartRatePreview() {
    ThemedPreview {
        DetailContent(
            category = "heart_rate",
            records = listOf(
                HealthRecord.HeartRate(
                    "h1",
                    previewInstant,
                    "pkg",
                    previewInstant,
                    previewInstant.plusSeconds(600),
                    58,
                    142,
                    72,
                    emptyList()
                )
            ),
            isSyncing = false,
            syncMetadata = null,
            onBack = {},
            onSyncCategory = {},
            onNavigateToAnalysis = {},
            onNavigateToStepDay = {},
            onNavigateToSleepDay = {},
            onNavigateToHeartRateDay = {},
            onNavigateToActivityDetail = {},
            onNavigateToWeightDetail = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DetailContentCaloriesPreview() {
    ThemedPreview {
        DetailContent(
            category = "calories",
            records = listOf(
                HealthRecord.Calories(
                    "c1",
                    previewInstant,
                    "pkg",
                    previewInstant,
                    previewInstant.plusSeconds(3600),
                    320.0,
                    HealthRecord.Calories.CalorieType.ACTIVE
                )
            ),
            isSyncing = false,
            syncMetadata = null,
            onBack = {},
            onSyncCategory = {},
            onNavigateToAnalysis = {},
            onNavigateToStepDay = {},
            onNavigateToSleepDay = {},
            onNavigateToHeartRateDay = {},
            onNavigateToActivityDetail = {},
            onNavigateToWeightDetail = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun DetailContentExercisePreview() {
    ThemedPreview {
        DetailContent(
            category = "activity",
            records = listOf(
                HealthRecord.ExerciseActivity(
                    "e1",
                    previewInstant,
                    "pkg",
                    previewInstant,
                    previewInstant.plusSeconds(3600),
                    "Carrera",
                    "Carrera matutina",
                    "Ritmo suave"
                )
            ),
            isSyncing = false,
            syncMetadata = null,
            onBack = {},
            onSyncCategory = {},
            onNavigateToAnalysis = {},
            onNavigateToStepDay = {},
            onNavigateToSleepDay = {},
            onNavigateToHeartRateDay = {},
            onNavigateToActivityDetail = {},
            onNavigateToWeightDetail = {}
        )
    }
}

