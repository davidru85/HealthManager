package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.R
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.presentation.ui.components.StepsHourlyChart
import com.ruizurraca.healthmanager.presentation.viewmodel.StepDayState
import com.ruizurraca.healthmanager.presentation.viewmodel.StepDayViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StepDayScreen(
    viewModel: StepDayViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    StepDayContent(
        date = viewModel.date,
        state = state,
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepDayContent(
    date: LocalDate,
    state: StepDayState,
    onBack: () -> Unit
) {
    val datePattern = stringResource(R.string.date_header_format)
    val dateLabel = date.format(
        DateTimeFormatter.ofPattern(datePattern, Locale.getDefault())
    ).replaceFirstChar { it.uppercase() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.step_day_title), fontWeight = FontWeight.Bold, color = Color.White)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.content_desc_back), tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F172A))
            )
        },
        containerColor = Color(0xFF0F172A)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            Text(dateLabel, color = Color(0xFF94A3B8), fontSize = 14.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                stringResource(R.string.steps_count, state.totalSteps),
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.chart_hourly_steps_title),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    StepsHourlyChart(
                        hourly = state.hourly,
                        cumulative = state.cumulative,
                        totalSteps = state.totalSteps,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCard(
                    label = stringResource(R.string.stat_peak_hour),
                    value = state.peakHour?.let { "${it}:00 - ${it + 1}:00" } ?: stringResource(R.string.no_data_placeholder),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = stringResource(R.string.stat_peak_steps),
                    value = state.peakHour?.let { "${state.hourly[it]}" } ?: stringResource(R.string.no_data_placeholder),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}


@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, color = Color(0xFF94A3B8), fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A, widthDp = 200)
@Composable
private fun StatCardPreview() {
    StatCard(label = "Hora pico", value = "18:00 - 19:00", modifier = Modifier.padding(16.dp))
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun StepDayContentPreview() {
    StepDayContent(
        date = LocalDate.of(2026, 5, 10),
        state = StepDayState(
            hourly = LongArray(24).apply {
                this[8] = 450
                this[12] = 1200
                this[18] = 2300
            },
            cumulative = LongArray(24).apply {
                this[8] = 450
                this[12] = 1650
                this[18] = 3950
            },
            totalSteps = 3950,
            peakHour = 18
        ),
        onBack = {}
    )
}

