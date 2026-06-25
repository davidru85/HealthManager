package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.presentation.viewmodel.AiAnalysisUiState
import com.ruizurraca.healthmanager.presentation.viewmodel.AiAnalysisViewModel
import com.ruizurraca.healthmanager.ui.theme.*

@Composable
fun AiAnalysisScreen(
    viewModel: AiAnalysisViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val titleRes = when {
        viewModel.activityId != null || viewModel.sessionId != null -> R.string.analysis_session_title
        viewModel.date != null -> R.string.analysis_daily_title
        viewModel.category != null -> R.string.analysis_trend_title
        else -> R.string.analysis_general_title
    }

    AiAnalysisContent(
        uiState = uiState,
        title = stringResource(titleRes),
        onBack = onBack,
        onRetry = { viewModel.retryAnalysis() },
        onSelectLocal = { viewModel.runAnalysis(AiChoice.LOCAL) },
        onSelectRemote = { viewModel.runAnalysis(AiChoice.REMOTE) },
        snackbarHostState = snackbarHostState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAnalysisContent(
    uiState: AiAnalysisUiState,
    title: String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectLocal: () -> Unit,
    onSelectRemote: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.content_desc_back),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfacePrimary
                )
            )
        },
        containerColor = SurfacePrimary
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                is AiAnalysisUiState.CheckingAvailability -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = AiPrimary,
                            strokeWidth = 4.dp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingLarge))
                        Text(
                            text = stringResource(R.string.checking_ai_availability),
                            color = OnSurfaceVariant,
                            fontSize = 16.sp
                        )
                    }
                }
                is AiAnalysisUiState.ShowProviderSelection -> {
                    ProviderSelectionDialog(
                        onSelectLocal = onSelectLocal,
                        onSelectRemote = onSelectRemote,
                        onDismiss = onBack
                    )
                }
                is AiAnalysisUiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = AiPrimary,
                            strokeWidth = 4.dp
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingLarge))
                        Text(
                            text = stringResource(R.string.generating_ai_analysis),
                            color = OnSurfaceVariant,
                            fontSize = 16.sp
                        )
                    }
                }
                is AiAnalysisUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(Dimens.spacingHuge),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = stringResource(R.string.content_desc_error),
                            tint = AccentHeartRate,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingLarge))
                        Text(
                            text = stringResource(R.string.ai_analysis_error_title),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingMedium))
                        Text(
                            text = state.message,
                            color = AccentHeartRate,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingHuge))
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = AiPrimary),
                            shape = RoundedCornerShape(Dimens.cornerRadiusMedium)
                        ) {
                            Text(stringResource(R.string.button_retry))
                        }
                    }
                }
                is AiAnalysisUiState.Success -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(Dimens.spacingLarge)
                    ) {
                        MarkdownText(state.response.markdownReport)
                        Spacer(modifier = Modifier.height(Dimens.spacingGiant))
                    }
                }
            }
        }
    }
}


@Composable
fun ProviderSelectionDialog(
    onSelectLocal: () -> Unit,
    onSelectRemote: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_select_provider_title),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Color.White
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMediumLarge)) {
                Text(
                    text = stringResource(R.string.dialog_select_provider_desc),
                    fontSize = 14.sp,
                    color = OnSurfaceVariant
                )

                Button(
                    onClick = onSelectLocal,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AiPrimary.copy(alpha = 0.15f),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
                    border = BorderStroke(1.dp, AiPrimary)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = Dimens.spacingSmall)
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_provider_local_title),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = stringResource(R.string.dialog_provider_local_desc),
                            fontSize = 12.sp,
                            color = AiPrimary
                        )
                    }
                }

                Button(
                    onClick = onSelectRemote,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfacePrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
                    border = BorderStroke(1.dp, OnSurfaceVariant.copy(alpha = 0.3f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = Dimens.spacingSmall)
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_provider_remote_title),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = stringResource(R.string.dialog_provider_remote_desc),
                            fontSize = 12.sp,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.button_cancel),
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        containerColor = SurfaceContainer,
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium)
    )
}

@Composable
fun MarkdownText(markdown: String) {
    val lines = markdown.split("\n")
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)
    ) {
        var inTipBlock = false
        val tipLines = mutableListOf<String>()

        lines.forEach { line ->
            val trimmed = line.trim()
            
            // Check for tip blocks
            if (trimmed.startsWith("> [!TIP]") || (inTipBlock && trimmed.startsWith(">"))) {
                inTipBlock = true
                val cleanLine = trimmed.removePrefix("> [!TIP]").removePrefix(">").trim()
                if (cleanLine.isNotEmpty()) {
                    tipLines.add(cleanLine)
                }
                return@forEach
            } else if (inTipBlock && !trimmed.startsWith(">")) {
                // Render accumulated tip block
                if (tipLines.isNotEmpty()) {
                    TipBlock(tipLines.joinToString("\n"))
                    tipLines.clear()
                }
                inTipBlock = false
            }

            when {
                trimmed.startsWith("# ") -> {
                    Text(
                        text = trimmed.removePrefix("# ").trim(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        modifier = Modifier.padding(top = Dimens.spacingLarge, bottom = Dimens.spacingSmall)
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = trimmed.removePrefix("## ").trim(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AiPrimary,
                        modifier = Modifier.padding(top = Dimens.spacingMediumLarge, bottom = Dimens.spacingSmall)
                    )
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        text = trimmed.removePrefix("### ").trim(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentSleep,
                        modifier = Modifier.padding(top = Dimens.spacingMedium, bottom = Dimens.spacingExtraSmall)
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    val raw = trimmed.removePrefix("- ").removePrefix("* ").trim()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = Dimens.spacingMedium, top = Dimens.spacingExtraSmall, bottom = Dimens.spacingExtraSmall),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text("• ", color = AiPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            text = raw,
                            color = Color.White,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
                trimmed.startsWith("---") -> {
                    HorizontalDivider(
                        color = OnSurfaceVariant.copy(alpha = 0.2f),
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = Dimens.spacingMediumLarge)
                    )
                }
                trimmed.isNotEmpty() -> {
                    Text(
                        text = trimmed,
                        color = Color.White,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                }
            }
        }
        
        // Render any trailing tip block
        if (tipLines.isNotEmpty()) {
            TipBlock(tipLines.joinToString("\n"))
        }
    }
}

@Composable
fun TipBlock(text: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.spacingMedium),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        border = BorderStroke(1.dp, AiPrimary)
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingLarge)
        ) {
            Text(
                text = stringResource(R.string.ai_tip_title),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = AiPrimary
            )
            Spacer(modifier = Modifier.height(Dimens.spacingSmall))
            Text(
                text = text,
                fontSize = 14.sp,
                color = Color.White,
                lineHeight = 20.sp
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun MarkdownTextPreview() {
    val sample = """
        # Reporte de Salud
        ## Resumen
        Tu actividad ha sido **constante** esta semana.
        - Pasos promedio: 8.500
        - Sueño promedio: 7h 20m
        ---
        > [!TIP]
        > Intenta acostarte 30 minutos antes para mejorar el sueño profundo.
    """.trimIndent()
    Column(modifier = Modifier.padding(Dimens.spacingLarge)) {
        MarkdownText(sample)
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun TipBlockPreview() {
    Column(modifier = Modifier.padding(Dimens.spacingLarge)) {
        TipBlock("Mantén un horario de sueño regular para estabilizar tu ritmo circadiano.")
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun AiAnalysisContentSuccessPreview() {
    val sample = """
        # Reporte de Salud
        ## Resumen
        Tu actividad ha sido **constante** esta semana.
        - Pasos promedio: 8.500
        - Sueño promedio: 7h 20m
        ---
        > [!TIP]
        > Intenta acostarte 30 minutos antes para mejorar el sueño profundo.
    """.trimIndent()
    AiAnalysisContent(
        uiState = AiAnalysisUiState.Success(
            response = com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse(
                reportId = "r1",
                timestampIso = "2026-06-25T15:30:00Z",
                markdownReport = sample
            )
        ),
        title = "Reporte de Salud General",
        onBack = {},
        onRetry = {},
        onSelectLocal = {},
        onSelectRemote = {},
        snackbarHostState = SnackbarHostState()
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun AiAnalysisContentLoadingPreview() {
    AiAnalysisContent(
        uiState = AiAnalysisUiState.Loading,
        title = "Reporte de Salud General",
        onBack = {},
        onRetry = {},
        onSelectLocal = {},
        onSelectRemote = {},
        snackbarHostState = SnackbarHostState()
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF13131B)
@Composable
private fun AiAnalysisContentErrorPreview() {
    AiAnalysisContent(
        uiState = AiAnalysisUiState.Error("Fallo de red: sin conexión a internet"),
        title = "Reporte de Salud General",
        onBack = {},
        onRetry = {},
        onSelectLocal = {},
        onSelectRemote = {},
        snackbarHostState = SnackbarHostState()
    )
}

