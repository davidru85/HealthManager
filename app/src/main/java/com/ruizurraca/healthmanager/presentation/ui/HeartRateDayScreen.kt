package com.ruizurraca.healthmanager.presentation.ui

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
import com.ruizurraca.healthmanager.domain.analytics.HourlyHeartRate
import com.ruizurraca.healthmanager.presentation.ui.components.HeartRateHourlyChart
import com.ruizurraca.healthmanager.presentation.viewmodel.HeartRateDayState
import com.ruizurraca.healthmanager.presentation.viewmodel.HeartRateDayViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HeartRateDayScreen(
    viewModel: HeartRateDayViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    HeartRateDayContent(date = viewModel.date, state = state, onBack = onBack)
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
    onBack: () -> Unit
) {
    val dateLabel = date.format(
        DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("es", "ES"))
    ).replaceFirstChar { it.uppercase() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Detalle de Ritmo Cardíaco", fontWeight = FontWeight.Bold, color = Color.White)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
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
                if (state.sampleCount > 0) "${state.avgBpm} lpm" else "-- lpm",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )
            if (state.sampleCount > 0) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Promedio del día",
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Pulsaciones por hora (24h)",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    HeartRateHourlyChart(
                        hourly = state.hourly,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCardHr(
                    label = "Mínimo",
                    value = if (state.sampleCount > 0) "${state.minBpm} lpm" else "--",
                    modifier = Modifier.weight(1f)
                )
                StatCardHr(
                    label = "Máximo",
                    value = if (state.sampleCount > 0) "${state.maxBpm} lpm" else "--",
                    modifier = Modifier.weight(1f)
                )
                StatCardHr(
                    label = "Lecturas",
                    value = "${state.sampleCount}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatCardHr(label: String, value: String, modifier: Modifier = Modifier) {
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

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun HeartRateDayContentPreview() {
    HeartRateDayContent(date = LocalDate.of(2026, 5, 10), state = previewHeartRateState(), onBack = {})
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun HeartRateDayContentEmptyPreview() {
    HeartRateDayContent(date = LocalDate.of(2026, 5, 10), state = HeartRateDayState(), onBack = {})
}
