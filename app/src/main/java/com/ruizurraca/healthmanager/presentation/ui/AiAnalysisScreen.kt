package com.ruizurraca.healthmanager.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.presentation.ui.components.EditorialHeader
import com.ruizurraca.healthmanager.presentation.viewmodel.AiAnalysisUiState
import com.ruizurraca.healthmanager.presentation.viewmodel.AiAnalysisViewModel
import com.ruizurraca.healthmanager.presentation.viewmodel.AiProviderInfo
import com.ruizurraca.healthmanager.ui.theme.AccentCalories
import com.ruizurraca.healthmanager.ui.theme.AccentExercise
import com.ruizurraca.healthmanager.ui.theme.AccentHeartRate
import com.ruizurraca.healthmanager.ui.theme.AccentSleep
import com.ruizurraca.healthmanager.ui.theme.AccentSteps
import com.ruizurraca.healthmanager.ui.theme.AiPrimary
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.Motion
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.SurfaceContainer
import com.ruizurraca.healthmanager.ui.theme.SurfacePrimary
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview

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
        onSelectProvider = { choice -> viewModel.runAnalysis(choice) },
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
    onSelectProvider: (AiChoice) -> Unit,
    snackbarHostState: SnackbarHostState
) {
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            EditorialHeader(
                title = title,
                subtitle = stringResource(R.string.analysis_report_subtitle),
                onBackClick = onBack
            )
        },
        containerColor = SurfacePrimary
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // The screen moves through checking -> loading -> result; crossing
            // between them on a spring keeps the change from flashing.
            AnimatedContent(
                targetState = uiState,
                transitionSpec = {
                    (fadeIn(animationSpec = Motion.effects()) +
                            scaleIn(animationSpec = Motion.spatial(), initialScale = 0.92f))
                        .togetherWith(fadeOut(animationSpec = Motion.effects()))
                },
                label = "analysisState"
            ) { state ->
                when (state) {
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
                            providers = state.providers,
                            onSelectProvider = onSelectProvider,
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
                                color = OnSurface,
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
}


@Composable
fun ProviderSelectionDialog(
    providers: List<AiProviderInfo>,
    onSelectProvider: (AiChoice) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_select_provider_title),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = OnSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMediumLarge)) {
                Text(
                    text = stringResource(R.string.dialog_select_provider_desc),
                    fontSize = 14.sp,
                    color = OnSurfaceVariant
                )

                providers.forEach { provider ->
                    val isLocal = provider.isLocal
                    val containerColor =
                        if (isLocal) AiPrimary.copy(alpha = 0.15f) else SurfacePrimary
                    val borderColor =
                        if (isLocal) AiPrimary else OnSurfaceVariant.copy(alpha = 0.3f)
                    val descRes =
                        if (isLocal) R.string.dialog_provider_local_desc else R.string.dialog_provider_remote_desc

                    Button(
                        onClick = { onSelectProvider(provider.choice) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = containerColor,
                            contentColor = OnSurface
                        ),
                        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = Dimens.spacingSmall)
                        ) {
                            Text(
                                text = provider.displayName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = stringResource(descRes),
                                fontSize = 12.sp,
                                color = if (isLocal) AiPrimary else OnSurfaceVariant
                            )
                        }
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

sealed interface MarkdownBlock {
    data class Header(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class ListBlock(val items: List<String>) : MarkdownBlock
    data class AlertBlock(val type: AlertType, val text: String) : MarkdownBlock
    object Divider : MarkdownBlock
}

enum class AlertType {
    TIP, NOTE, IMPORTANT, WARNING, CAUTION, GENERIC
}

private fun getAlertHeaderType(content: String): AlertType? {
    return when {
        content.startsWith("[!TIP]", ignoreCase = true) -> AlertType.TIP
        content.startsWith("[!NOTE]", ignoreCase = true) -> AlertType.NOTE
        content.startsWith("[!IMPORTANT]", ignoreCase = true) -> AlertType.IMPORTANT
        content.startsWith("[!WARNING]", ignoreCase = true) -> AlertType.WARNING
        content.startsWith("[!CAUTION]", ignoreCase = true) -> AlertType.CAUTION
        else -> null
    }
}

private fun getAlertHeaderPrefix(content: String): String {
    return when {
        content.startsWith("[!TIP]", ignoreCase = true) -> "[!TIP]"
        content.startsWith("[!NOTE]", ignoreCase = true) -> "[!NOTE]"
        content.startsWith("[!IMPORTANT]", ignoreCase = true) -> "[!IMPORTANT]"
        content.startsWith("[!WARNING]", ignoreCase = true) -> "[!WARNING]"
        content.startsWith("[!CAUTION]", ignoreCase = true) -> "[!CAUTION]"
        else -> ""
    }
}

fun parseMarkdown(markdown: String): List<MarkdownBlock> {
    val lines = markdown.split("\n")
    val blocks = mutableListOf<MarkdownBlock>()

    var currentListItems: MutableList<String>? = null
    var currentAlertLines: MutableList<String>? = null
    var currentAlertType: AlertType? = null

    fun finalizeList() {
        currentListItems?.let {
            if (it.isNotEmpty()) {
                blocks.add(MarkdownBlock.ListBlock(it.toList()))
            }
            currentListItems = null
        }
    }

    fun finalizeAlert() {
        currentAlertLines?.let {
            if (it.isNotEmpty()) {
                blocks.add(
                    MarkdownBlock.AlertBlock(
                        currentAlertType ?: AlertType.GENERIC,
                        it.joinToString("\n")
                    )
                )
            }
            currentAlertLines = null
            currentAlertType = null
        }
    }

    for (line in lines) {
        val trimmed = line.trim()
        val isQuote = trimmed.startsWith(">")
        val isListItem =
            !isQuote && (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith(
                "+ "
            ))

        if (isQuote) {
            finalizeList()
            var content = trimmed.removePrefix(">").trim()
            val alertHeaderType = getAlertHeaderType(content)
            if (alertHeaderType != null) {
                finalizeAlert()
                currentAlertType = alertHeaderType
                val headerPrefix = getAlertHeaderPrefix(content)
                content = content.removePrefix(headerPrefix).trim()
            } else if (currentAlertLines == null) {
                currentAlertType = AlertType.GENERIC
            }
            if (currentAlertLines == null) {
                currentAlertLines = mutableListOf()
            }
            if (content.isNotEmpty()) {
                currentAlertLines?.add(content)
            }
        } else if (isListItem) {
            finalizeAlert()
            if (currentListItems == null) {
                currentListItems = mutableListOf()
            }
            val content = when {
                trimmed.startsWith("- ") -> trimmed.removePrefix("- ")
                trimmed.startsWith("* ") -> trimmed.removePrefix("* ")
                else -> trimmed.removePrefix("+ ")
            }.trim()
            currentListItems?.add(content)
        } else {
            finalizeList()
            finalizeAlert()

            when {
                trimmed.startsWith("# ") -> {
                    blocks.add(MarkdownBlock.Header(1, trimmed.removePrefix("# ").trim()))
                }

                trimmed.startsWith("## ") -> {
                    blocks.add(MarkdownBlock.Header(2, trimmed.removePrefix("## ").trim()))
                }

                trimmed.startsWith("### ") -> {
                    blocks.add(MarkdownBlock.Header(3, trimmed.removePrefix("### ").trim()))
                }

                trimmed.startsWith("#### ") -> {
                    blocks.add(MarkdownBlock.Header(4, trimmed.removePrefix("#### ").trim()))
                }

                trimmed == "---" || trimmed == "***" -> {
                    blocks.add(MarkdownBlock.Divider)
                }

                trimmed.isNotEmpty() -> {
                    blocks.add(MarkdownBlock.Paragraph(trimmed))
                }
            }
        }
    }

    finalizeList()
    finalizeAlert()

    return blocks
}

/**
 * Parses inline markdown (bold, italic, code) into an [AnnotatedString].
 *
 * Deliberately not a composable: this is pure text processing and is covered by unit
 * tests. The two colours the code span needs are passed in instead, defaulting to
 * [Color.Unspecified] so callers that only care about the parsed text — the tests —
 * can ignore them and inherit whatever style is in force.
 */
fun parseMarkdownInline(
    text: String,
    codeColor: Color = Color.Unspecified,
    codeBackground: Color = Color.Unspecified
): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        val length = text.length
        while (i < length) {
            when {
                // Triple star/underscore (Bold Italic)
                text.startsWith("***", i) -> {
                    val endIdx = text.indexOf("***", i + 3)
                    if (endIdx != -1) {
                        withStyle(
                            style = SpanStyle(
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic
                            )
                        ) {
                            append(text.substring(i + 3, endIdx))
                        }
                        i = endIdx + 3
                    } else {
                        append("***")
                        i += 3
                    }
                }

                text.startsWith("___", i) -> {
                    val endIdx = text.indexOf("___", i + 3)
                    if (endIdx != -1) {
                        withStyle(
                            style = SpanStyle(
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic
                            )
                        ) {
                            append(text.substring(i + 3, endIdx))
                        }
                        i = endIdx + 3
                    } else {
                        append("___")
                        i += 3
                    }
                }
                // Double star/underscore (Bold)
                text.startsWith("**", i) -> {
                    val endIdx = text.indexOf("**", i + 2)
                    if (endIdx != -1) {
                        withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(text.substring(i + 2, endIdx))
                        }
                        i = endIdx + 2
                    } else {
                        append("**")
                        i += 2
                    }
                }

                text.startsWith("__", i) -> {
                    val endIdx = text.indexOf("__", i + 2)
                    if (endIdx != -1) {
                        withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(text.substring(i + 2, endIdx))
                        }
                        i = endIdx + 2
                    } else {
                        append("__")
                        i += 2
                    }
                }
                // Single star/underscore (Italic)
                text.startsWith("*", i) -> {
                    val endIdx = text.indexOf("*", i + 1)
                    if (endIdx != -1) {
                        withStyle(style = SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(text.substring(i + 1, endIdx))
                        }
                        i = endIdx + 1
                    } else {
                        append("*")
                        i += 1
                    }
                }

                text.startsWith("_", i) -> {
                    val endIdx = text.indexOf("_", i + 1)
                    if (endIdx != -1) {
                        withStyle(style = SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(text.substring(i + 1, endIdx))
                        }
                        i = endIdx + 1
                    } else {
                        append("_")
                        i += 1
                    }
                }
                // Backtick (Code)
                text.startsWith("`", i) -> {
                    val endIdx = text.indexOf("`", i + 1)
                    if (endIdx != -1) {
                        withStyle(
                            style = SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                color = codeColor,
                                background = codeBackground
                            )
                        ) {
                            append(text.substring(i + 1, endIdx))
                        }
                        i = endIdx + 1
                    } else {
                        append("`")
                        i += 1
                    }
                }

                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }
}

@Composable
fun MarkdownHeader(level: Int, text: String) {
    val fontSize = when (level) {
        1 -> 24.sp
        2 -> 19.sp
        3 -> 16.sp
        else -> 15.sp
    }
    val fontWeight = when (level) {
        1 -> FontWeight.Black
        2 -> FontWeight.Bold
        3 -> FontWeight.Bold
        else -> FontWeight.Bold
    }
    val color = when (level) {
        1 -> OnSurface
        2 -> AiPrimary
        3 -> AccentSleep
        else -> OnSurfaceVariant
    }
    val topPadding = when (level) {
        1 -> Dimens.spacingLarge
        2 -> Dimens.spacingMediumLarge
        3 -> Dimens.spacingMedium
        else -> Dimens.spacingMedium
    }
    val bottomPadding = when (level) {
        1 -> Dimens.spacingSmall
        2 -> Dimens.spacingSmall
        3 -> Dimens.spacingExtraSmall
        else -> Dimens.spacingExtraSmall
    }

    Text(
        text = parseMarkdownInline(
            text,
            codeColor = AiPrimary,
            codeBackground = OnSurface.copy(alpha = 0.08f)
        ),
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        modifier = Modifier.padding(top = topPadding, bottom = bottomPadding)
    )
}

@Composable
fun MarkdownList(items: List<String>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingExtraSmall)
    ) {
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Dimens.spacingMedium),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "• ",
                    color = AiPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 1.dp)
                )
                Text(
                    text = parseMarkdownInline(
                        item,
                        codeColor = AiPrimary,
                        codeBackground = OnSurface.copy(alpha = 0.08f)
                    ),
                    color = OnSurface.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
fun MarkdownAlert(type: AlertType, text: String) {
    val (accentColor, icon, titleText) = when (type) {
        AlertType.TIP -> Triple(
            AiPrimary,
            Icons.Default.Stars,
            stringResource(R.string.ai_tip_title)
        )

        AlertType.NOTE -> Triple(AccentSteps, Icons.Default.Info, "NOTE")
        AlertType.IMPORTANT -> Triple(AccentExercise, Icons.Default.Star, "IMPORTANT")
        AlertType.WARNING -> Triple(AccentCalories, Icons.Default.Warning, "WARNING")
        AlertType.CAUTION -> Triple(AccentHeartRate, Icons.Default.Warning, "CAUTION")
        AlertType.GENERIC -> Triple(OnSurfaceVariant, Icons.Default.Info, "INFO")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(SurfaceContainer, shape = RoundedCornerShape(Dimens.cornerRadiusMedium))
            .border(
                BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(Dimens.cornerRadiusMedium)
            )
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accentColor)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(Dimens.spacingLarge)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                Text(
                    text = titleText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    letterSpacing = 0.5.sp
                )
            }
            Spacer(modifier = Modifier.height(Dimens.spacingSmall))
            Text(
                text = parseMarkdownInline(
                    text,
                    codeColor = AiPrimary,
                    codeBackground = OnSurface.copy(alpha = 0.08f)
                ),
                fontSize = 14.sp,
                color = OnSurface.copy(alpha = 0.9f),
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
fun MarkdownText(markdown: String) {
    val blocks = remember(markdown) { parseMarkdown(markdown) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Header -> {
                    MarkdownHeader(block.level, block.text)
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = parseMarkdownInline(
                            block.text,
                            codeColor = AiPrimary,
                            codeBackground = OnSurface.copy(alpha = 0.08f)
                        ),
                        color = OnSurface.copy(alpha = 0.9f),
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                }

                is MarkdownBlock.ListBlock -> {
                    MarkdownList(block.items)
                }

                is MarkdownBlock.AlertBlock -> {
                    MarkdownAlert(block.type, block.text)
                }

                MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        color = OnSurfaceVariant.copy(alpha = 0.2f),
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = Dimens.spacingMediumLarge)
                    )
                }
            }
        }
    }
}

@Composable
fun TipBlock(text: String) {
    MarkdownAlert(type = AlertType.TIP, text = text)
}

@LightDarkPreview
@Composable
private fun MarkdownTextPreview() {
    ThemedPreview {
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
}

@LightDarkPreview
@Composable
private fun TipBlockPreview() {
    ThemedPreview {
        Column(modifier = Modifier.padding(Dimens.spacingLarge)) {
            TipBlock("Mantén un horario de sueño regular para estabilizar tu ritmo circadiano.")
        }
    }
}

@LightDarkPreview
@Composable
private fun AiAnalysisContentSuccessPreview() {
    ThemedPreview {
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
            onSelectProvider = {},
            snackbarHostState = SnackbarHostState()
        )
    }
}

@LightDarkPreview
@Composable
private fun AiAnalysisContentLoadingPreview() {
    ThemedPreview {
        AiAnalysisContent(
            uiState = AiAnalysisUiState.Loading,
            title = "Reporte de Salud General",
            onBack = {},
            onRetry = {},
            onSelectProvider = {},
            snackbarHostState = SnackbarHostState()
        )
    }
}

@LightDarkPreview
@Composable
private fun AiAnalysisContentErrorPreview() {
    ThemedPreview {
        AiAnalysisContent(
            uiState = AiAnalysisUiState.Error("Fallo de red: sin conexión a internet"),
            title = "Reporte de Salud General",
            onBack = {},
            onRetry = {},
            onSelectProvider = {},
            snackbarHostState = SnackbarHostState()
        )
    }
}

