package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.analytics.HourlyHeartRate
import com.ruizurraca.healthmanager.presentation.ui.components.BespokeStatTile
import com.ruizurraca.healthmanager.presentation.ui.components.BespokeHeroCard
import com.ruizurraca.healthmanager.presentation.ui.components.BespokeCard
import com.ruizurraca.healthmanager.presentation.ui.components.ChampagneButton
import com.ruizurraca.healthmanager.presentation.ui.components.EditorialHeader
import com.ruizurraca.healthmanager.presentation.ui.components.HeartRateHourlyChart
import com.ruizurraca.healthmanager.presentation.ui.components.SectionLabel
import com.ruizurraca.healthmanager.presentation.viewmodel.HeartRateDayState
import com.ruizurraca.healthmanager.presentation.viewmodel.HeartRateDayViewModel
import com.ruizurraca.healthmanager.ui.theme.AccentHeartRate
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.fabEnter
import com.ruizurraca.healthmanager.ui.theme.fabExit
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.SurfaceContainer
import com.ruizurraca.healthmanager.ui.theme.SurfacePrimary
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HeartRateDayScreen(
    viewModel: HeartRateDayViewModel,
    onBack: () -> Unit,
    onConsultAi: (String) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    HeartRateDayContent(
        date = viewModel.date,
        state = state,
        onBack = onBack,
        onConsultAi = onConsultAi
    )
}

/**
 * Stateless body of the heart-rate detail screen. Driven entirely by the selected
 * [date] and [HeartRateDayState], so it is fully previewable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeartRateDayContent(
    date: LocalDate,
    state: HeartRateDayState,
    onBack: () -> Unit,
    onConsultAi: (String) -> Unit = {}
) {
    val datePattern = stringResource(R.string.date_header_format)
    val dateLabel = date.format(
        DateTimeFormatter.ofPattern(datePattern, Locale.getDefault())
    ).replaceFirstChar { it.uppercase() }

    Scaffold(
        topBar = {
            EditorialHeader(
                title = stringResource(R.string.heart_rate_day_title),
                subtitle = dateLabel,
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            // The button only exists once the day has readings, so it grows into
            // place rather than appearing abruptly when the data lands.
            AnimatedVisibility(
                visible = state.sampleCount > 0,
                enter = fabEnter(),
                exit = fabExit()
            ) {
                ChampagneButton(
                    text = stringResource(R.string.button_consult_ai),
                    onClick = { onConsultAi(date.toString()) },
                    icon = Icons.Default.Star
                )
            }
        },
        containerColor = SurfacePrimary
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Dimens.spacingLarge)
        ) {
            BespokeHeroCard(
                title = stringResource(R.string.category_heart_rate_detail),
                subtitle = dateLabel,
                value = if (state.sampleCount > 0) {
                    "${state.avgBpm}"
                } else {
                    stringResource(R.string.no_data_placeholder)
                },
                unit = if (state.sampleCount > 0) stringResource(R.string.unit_bpm) else "",
                accentColor = AccentHeartRate,
                badgeText = if (state.sampleCount > 0) {
                    stringResource(R.string.stat_avg_today)
                } else {
                    null
                }
            )
            Spacer(modifier = Modifier.height(Dimens.spacingExtraLarge))

            BespokeCard(modifier = Modifier.fillMaxWidth()) {
                SectionLabel(stringResource(R.string.chart_hourly_hr_title))
                Spacer(modifier = Modifier.height(Dimens.spacingLarge))
                HeartRateHourlyChart(
                    hourly = state.hourly,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingLarge))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingLarge)
            ) {
                StatCardHr(
                    label = stringResource(R.string.stat_minimum),
                    value = if (state.sampleCount > 0) stringResource(
                        R.string.bpm_format,
                        state.minBpm
                    ) else stringResource(R.string.no_data_placeholder),
                    modifier = Modifier.weight(1f)
                )
                StatCardHr(
                    label = stringResource(R.string.stat_maximum),
                    value = if (state.sampleCount > 0) stringResource(
                        R.string.bpm_format,
                        state.maxBpm
                    ) else stringResource(R.string.no_data_placeholder),
                    modifier = Modifier.weight(1f)
                )
                StatCardHr(
                    label = stringResource(R.string.stat_readings),
                    value = "${state.sampleCount}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}


@Composable
private fun StatCardHr(label: String, value: String, modifier: Modifier = Modifier) {
    BespokeStatTile(
        label = label,
        value = value,
        modifier = modifier,
        accentColor = AccentHeartRate
    )
}

private fun previewHeartRateState(): HeartRateDayState = HeartRateDayState(
    hourly = listOf(
        HourlyHeartRate(0, 58, 52, 64, 12),
        HourlyHeartRate(6, 62, 55, 70, 14),
        HourlyHeartRate(8, 78, 65, 95, 20),
        HourlyHeartRate(12, 84, 70, 110, 22),
        HourlyHeartRate(18, 105, 80, 140, 24),
        HourlyHeartRate(23, 61, 54, 70, 11)
    ),
    avgBpm = 74,
    minBpm = 52,
    maxBpm = 140,
    sampleCount = 103,
    peakHour = 18
)

@LightDarkPreview
@Composable
private fun HeartRateDayContentPreview() {
    ThemedPreview {
        HeartRateDayContent(
            date = LocalDate.of(2026, 5, 10),
            state = previewHeartRateState(),
            onBack = {})
    }
}

@LightDarkPreview
@Composable
private fun HeartRateDayContentEmptyPreview() {
    ThemedPreview {
        HeartRateDayContent(date = LocalDate.of(2026, 5, 10), state = HeartRateDayState(), onBack = {})
    }
}
