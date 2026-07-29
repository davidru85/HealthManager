package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.presentation.ui.components.BespokeCard
import com.ruizurraca.healthmanager.presentation.ui.components.EditorialHeader
import com.ruizurraca.healthmanager.presentation.ui.components.SectionLabel
import com.ruizurraca.healthmanager.presentation.viewmodel.WeightDetailUiState
import com.ruizurraca.healthmanager.presentation.viewmodel.WeightDetailViewModel
import com.ruizurraca.healthmanager.ui.theme.AccentWeight
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.SurfacePrimary
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun WeightDetailScreen(
    viewModel: WeightDetailViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    WeightDetailContent(
        uiState = uiState,
        onBack = onBack
    )
}

@Composable
fun WeightDetailContent(
    uiState: WeightDetailUiState,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            EditorialHeader(
                title = stringResource(R.string.weight_detail_title),
                subtitle = stringResource(R.string.category_telemetry_subtitle),
                onBackClick = onBack
            )
        },
        containerColor = SurfacePrimary
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Dimens.spacingLarge)
                .verticalScroll(rememberScrollState())
        ) {
            when (uiState) {
                is WeightDetailUiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(Dimens.spacingHuge))
                        CircularProgressIndicator(color = AccentWeight)
                    }
                }

                is WeightDetailUiState.Success -> {
                    WeightDetailSuccess(uiState.weight, uiState.bodyFat)
                }

                is WeightDetailUiState.Error -> {
                    Text(
                        text = uiState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = Dimens.spacingLarge)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightDetailSuccess(
    weight: HealthRecord.Weight,
    bodyFat: HealthRecord.BodyFat?
) {
    Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))

    BespokeCard(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(
            text = stringResource(R.string.weight_value),
            accentColor = AccentWeight
        )
        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
        Text(
            text = stringResource(R.string.format_weight, weight.weightKg),
            color = OnSurface,
            fontSize = 32.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
        Text(
            text = stringResource(R.string.weight_time),
            color = OnSurfaceVariant,
            style = MaterialTheme.typography.labelMedium
        )
        Text(
            text = formatDateTime(weight.time),
            color = OnSurface,
            fontWeight = FontWeight.Bold
        )
    }

    Spacer(modifier = Modifier.height(Dimens.spacingHuge))

    BespokeCard(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(
            text = stringResource(R.string.body_fat_percentage),
            accentColor = AccentWeight
        )
        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
        if (bodyFat != null) {
            Text(
                text = stringResource(R.string.format_percentage, bodyFat.percentage),
                color = OnSurface,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )
        } else {
            Text(
                text = stringResource(R.string.no_body_fat_data),
                color = OnSurfaceVariant,
                fontSize = 16.sp
            )
        }
    }

    Spacer(modifier = Modifier.height(Dimens.spacingHuge))

    BespokeCard(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(
            text = stringResource(R.string.label_origin),
            accentColor = OnSurfaceVariant
        )
        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
        Text(
            text = weight.packageName,
            color = OnSurface,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatDateTime(instant: Instant): String {
    val formatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy HH:mm")
    val localDateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
    return localDateTime.format(formatter)
}

@LightDarkPreview
@Composable
private fun WeightDetailPreview() {
    val previewInstant = Instant.parse("2026-07-29T08:00:00Z")
    ThemedPreview {
        WeightDetailContent(
            uiState = WeightDetailUiState.Success(
                weight = HealthRecord.Weight("w1", previewInstant, "com.example.app", previewInstant, 78.4),
                bodyFat = HealthRecord.BodyFat("f1", previewInstant, "com.example.app", previewInstant, 18.2)
            ),
            onBack = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun WeightDetailNoFatPreview() {
    val previewInstant = Instant.parse("2026-07-29T08:00:00Z")
    ThemedPreview {
        WeightDetailContent(
            uiState = WeightDetailUiState.Success(
                weight = HealthRecord.Weight("w1", previewInstant, "com.example.app", previewInstant, 78.4),
                bodyFat = null
            ),
            onBack = {}
        )
    }
}
