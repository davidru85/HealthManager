package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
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
import com.ruizurraca.healthmanager.domain.analytics.SleepAnalytics
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.presentation.ui.components.BespokeHeroCard
import com.ruizurraca.healthmanager.presentation.ui.components.ActivityHeartRateChart
import com.ruizurraca.healthmanager.presentation.ui.components.BespokeCard
import com.ruizurraca.healthmanager.presentation.ui.components.ChampagneButton
import com.ruizurraca.healthmanager.presentation.ui.components.EditorialHeader
import com.ruizurraca.healthmanager.presentation.ui.components.SectionLabel
import com.ruizurraca.healthmanager.presentation.ui.components.SleepHypnogram
import com.ruizurraca.healthmanager.presentation.ui.components.SleepPhaseLegendRow
import com.ruizurraca.healthmanager.presentation.ui.components.SleepProportionBar
import com.ruizurraca.healthmanager.presentation.viewmodel.SleepDayState
import com.ruizurraca.healthmanager.presentation.viewmodel.SleepDayViewModel
import com.ruizurraca.healthmanager.ui.theme.AccentSleep
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.fabEnter
import com.ruizurraca.healthmanager.ui.theme.fabExit
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.SurfaceContainer
import com.ruizurraca.healthmanager.ui.theme.SurfacePrimary
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SleepDayScreen(
    viewModel: SleepDayViewModel,
    onBack: () -> Unit,
    onConsultAi: (String) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    SleepDayContent(state = state, onBack = onBack, onConsultAi = onConsultAi)
}

/**
 * Stateless body of the sleep-detail screen. Driven entirely by [SleepDayState]
 * and an [onBack] callback, so it is fully previewable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepDayContent(
    state: SleepDayState,
    onBack: () -> Unit,
    onConsultAi: (String) -> Unit = {}
) {
    val zone = ZoneId.systemDefault()
    val datePattern = stringResource(R.string.date_header_format)
    val dateFormatter = DateTimeFormatter.ofPattern(datePattern, Locale.getDefault())
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    Scaffold(
        topBar = {
            EditorialHeader(
                title = stringResource(R.string.sleep_day_title),
                subtitle = state.session?.startTime?.atZone(zone)?.format(dateFormatter)
                    ?.replaceFirstChar { it.uppercase() },
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            // The button only exists once a session has loaded, so it grows into
            // place rather than appearing abruptly when the data lands.
            AnimatedVisibility(
                visible = state.session != null,
                enter = fabEnter(),
                exit = fabExit()
            ) {
                val session = state.session
                if (session != null) {
                    ChampagneButton(
                        text = stringResource(R.string.button_consult_ai),
                        onClick = { onConsultAi(session.id) },
                        icon = Icons.Default.Star
                    )
                }
            }
        },
        containerColor = SurfacePrimary
    ) { innerPadding ->
        val session = state.session
        if (session == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.session_not_found),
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
            val dateLabel = session.startTime.atZone(zone).toLocalDate()
                .format(dateFormatter).replaceFirstChar { it.uppercase() }
            BespokeHeroCard(
                title = stringResource(R.string.category_sleep),
                subtitle = "${session.startTime.atZone(zone).format(timeFormatter)} - " +
                    session.endTime.atZone(zone).format(timeFormatter),
                value = formatDuration(session.durationMinutes),
                unit = "",
                accentColor = AccentSleep,
                badgeText = dateLabel
            )
            Spacer(modifier = Modifier.height(Dimens.spacingExtraLarge))

            if (state.slices.isEmpty()) {
                BespokeCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.session_no_phases),
                        color = OnSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(Dimens.spacingLarge)
                    )
                }
                return@Column
            }

            BespokeCard(modifier = Modifier.fillMaxWidth()) {
                SectionLabel(stringResource(R.string.chart_phases_proportion_title))
                Spacer(modifier = Modifier.height(Dimens.spacingLarge))
                SleepProportionBar(slices = state.slices)
                Spacer(modifier = Modifier.height(Dimens.spacingExtraLarge))
                SectionLabel(stringResource(R.string.chart_phases_progression_title))
                Spacer(modifier = Modifier.height(Dimens.spacingMedium))
                SleepHypnogram(stages = session.stages)
            }

            Spacer(modifier = Modifier.height(Dimens.spacingLarge))

            BespokeCard(modifier = Modifier.fillMaxWidth()) {
                SectionLabel(stringResource(R.string.label_breakdown))
                Spacer(modifier = Modifier.height(Dimens.spacingMedium))
                state.slices.forEach { slice ->
                    SleepPhaseLegendRow(slice)
                }
            }

            if (state.heartRateSamples.isNotEmpty()) {
                Spacer(modifier = Modifier.height(Dimens.spacingLarge))
                BespokeCard(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel(stringResource(R.string.label_heart_rate))
                    Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))
                    ActivityHeartRateChart(
                        samples = state.heartRateSamples,
                        start = session.startTime,
                        end = session.endTime,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun formatDuration(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) {
        stringResource(R.string.format_duration_hours_minutes, h, m)
    } else {
        stringResource(R.string.format_duration_minutes, m)
    }
}


private fun previewSleepState(): SleepDayState {
    val base = java.time.Instant.parse("2026-05-10T23:00:00Z")
    val plan = listOf(
        HealthRecord.SleepStageType.AWAKE to 15L,
        HealthRecord.SleepStageType.LIGHT to 60L,
        HealthRecord.SleepStageType.DEEP to 50L,
        HealthRecord.SleepStageType.LIGHT to 40L,
        HealthRecord.SleepStageType.REM to 35L,
        HealthRecord.SleepStageType.LIGHT to 55L,
        HealthRecord.SleepStageType.DEEP to 30L,
        HealthRecord.SleepStageType.REM to 40L,
        HealthRecord.SleepStageType.AWAKE to 10L
    )
    var cursor = base
    val stages = plan.map { (type, minutes) ->
        val end = cursor.plusSeconds(minutes * 60)
        HealthRecord.SleepStage(type, cursor, end, minutes).also { cursor = end }
    }
    val total = stages.sumOf { it.durationMinutes }
    val session = HealthRecord.Sleep("sl1", base, "pkg", base, cursor, total, stages)
    return SleepDayState(
        session = session,
        slices = SleepAnalytics.phaseDurations(stages),
        totalStageMinutes = total,
        heartRateSamples = (0..total.toInt() step 10).map { min ->
            HealthRecord.HeartRateSample(
                time = base.plusSeconds(min * 60L),
                bpm = 55 + (min % 15)
            )
        }
    )
}

@LightDarkPreview
@Composable
private fun SleepDayContentPreview() {
    ThemedPreview {
        SleepDayContent(state = previewSleepState(), onBack = {})
    }
}

@LightDarkPreview
@Composable
private fun SleepDayContentEmptyPreview() {
    ThemedPreview {
        SleepDayContent(state = SleepDayState(session = null), onBack = {})
    }
}
