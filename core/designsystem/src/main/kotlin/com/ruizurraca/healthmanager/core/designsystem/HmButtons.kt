package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

/**
 * DESIGN §14.6: every button in the app is the Material button of its kind with the expressive pressed
 * shape morph — round at rest, `medium` (12 dp) while pressed — at least 48 dp high and labelled with
 * `labelLargeEmphasized`. Colours are the library's defaults: a filled button is `primary`, a tonal
 * `secondaryContainer` (the control tone), and an outlined one its outline.
 *
 * The wrappers exist so the shape and the label are decided once. A call site that reaches for
 * `Button` directly skips both, and the tests of this file are what notice.
 */
@Composable
fun hmButtonShapes(): ButtonShapes =
    ButtonDefaults.shapes(shape = CircleShape, pressedShape = MaterialTheme.shapes.medium)

@Composable
fun HmButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        shapes = hmButtonShapes(),
        modifier = modifier.heightIn(min = HmShape.minTouchTarget),
        enabled = enabled,
    ) {
        val row = this
        ProvideTextStyle(MaterialTheme.typography.labelLargeEmphasized) { row.content() }
    }
}

@Composable
fun HmTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        shapes = hmButtonShapes(),
        modifier = modifier.heightIn(min = HmShape.minTouchTarget),
        enabled = enabled,
    ) {
        val row = this
        ProvideTextStyle(MaterialTheme.typography.labelLargeEmphasized) { row.content() }
    }
}

@Composable
fun HmOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        shapes = hmButtonShapes(),
        modifier = modifier.heightIn(min = HmShape.minTouchTarget),
        enabled = enabled,
    ) {
        val row = this
        ProvideTextStyle(MaterialTheme.typography.labelLargeEmphasized) { row.content() }
    }
}

@Composable
fun HmTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = onClick,
        shapes = hmButtonShapes(),
        modifier = modifier.heightIn(min = HmShape.minTouchTarget),
        enabled = enabled,
    ) {
        val row = this
        ProvideTextStyle(MaterialTheme.typography.labelLargeEmphasized) { row.content() }
    }
}

@Preview(name = "Buttons, light", showBackground = true)
@Composable
private fun HmButtonsLightPreview() = HmButtonsBoard(dark = false)

@Preview(name = "Buttons, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HmButtonsDarkPreview() = HmButtonsBoard(dark = true)

@Composable
private fun HmButtonsBoard(dark: Boolean) {
    HmTheme(darkTheme = dark, dynamicColor = false) {
        androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HmSpacing.screenMargin),
                verticalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
            ) {
                HmButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Sync now") }
                HmTonalButton(onClick = {}) { Text("Load older") }
                HmOutlinedButton(onClick = {}) { Text("Request access") }
                HmTextButton(onClick = {}) { Text("Cancel") }
            }
        }
    }
}
