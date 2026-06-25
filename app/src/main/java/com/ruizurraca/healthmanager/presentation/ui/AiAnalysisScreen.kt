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

    AiAnalysisContent(
        uiState = uiState,
        isGeneralAnalysis = viewModel.category == null,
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
    isGeneralAnalysis: Boolean,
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
                        text = if (!isGeneralAnalysis) stringResource(R.string.analysis_trend_title) else stringResource(R.string.analysis_general_title),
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
                    containerColor = Color(0xFF0F172A)
                )
            )
        },
        containerColor = Color(0xFF0F172A)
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
                            color = Color(0xFF6366F1), // Indigo
                            strokeWidth = 4.dp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.checking_ai_availability),
                            color = Color(0xFF94A3B8),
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
                            color = Color(0xFF6366F1), // Indigo
                            strokeWidth = 4.dp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.generating_ai_analysis),
                            color = Color(0xFF94A3B8),
                            fontSize = 16.sp
                        )
                    }
                }
                is AiAnalysisUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = stringResource(R.string.content_desc_error),
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.ai_analysis_error_title),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.message,
                            color = Color(0xFFEF4444),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))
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
                            .padding(16.dp)
                    ) {
                        MarkdownText(state.response.markdownReport)
                        Spacer(modifier = Modifier.height(32.dp))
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dialog_select_provider_desc),
                    fontSize = 14.sp,
                    color = Color(0xFF94A3B8)
                )

                Button(
                    onClick = onSelectLocal,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF312E81), // Dark Indigo
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF6366F1))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_provider_local_title),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = stringResource(R.string.dialog_provider_local_desc),
                            fontSize = 12.sp,
                            color = Color(0xFFC7D2FE)
                        )
                    }
                }

                Button(
                    onClick = onSelectRemote,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1E293B), // Slate 800
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF475569))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_provider_remote_title),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = stringResource(R.string.dialog_provider_remote_desc),
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.button_cancel),
                    color = Color(0xFF94A3B8),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        containerColor = Color(0xFF0F172A), // Slate 900
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun MarkdownText(markdown: String) {
    val lines = markdown.split("\n")
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = trimmed.removePrefix("## ").trim(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF818CF8), // Indigo 400
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                    )
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        text = trimmed.removePrefix("### ").trim(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFC084FC), // Purple 400
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    val raw = trimmed.removePrefix("- ").removePrefix("* ").trim()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text("• ", color = Color(0xFF818CF8), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            text = raw,
                            color = Color(0xFFE2E8F0),
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
                trimmed.startsWith("---") -> {
                    HorizontalDivider(
                        color = Color(0xFF334155),
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                trimmed.isNotEmpty() -> {
                    Text(
                        text = trimmed,
                        color = Color(0xFFE2E8F0),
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
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)), // Dark Indigo
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFF4338CA))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.ai_tip_title),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF818CF8)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = text,
                fontSize = 14.sp,
                color = Color(0xFFE2E8F0),
                lineHeight = 20.sp
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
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
    Column(modifier = Modifier.padding(16.dp)) {
        MarkdownText(sample)
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun TipBlockPreview() {
    Column(modifier = Modifier.padding(16.dp)) {
        TipBlock("Mantén un horario de sueño regular para estabilizar tu ritmo circadiano.")
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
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
        isGeneralAnalysis = true,
        onBack = {},
        onRetry = {},
        onSelectLocal = {},
        onSelectRemote = {},
        snackbarHostState = SnackbarHostState()
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0F172A)
@Composable
private fun AiAnalysisContentLoadingPreview() {
    AiAnalysisContent(
        uiState = AiAnalysisUiState.Loading,
        isGeneralAnalysis = true,
        onBack = {},
        onRetry = {},
        onSelectLocal = {},
        onSelectRemote = {},
        snackbarHostState = SnackbarHostState()
    )
}

