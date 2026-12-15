package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType

/**
 * The onboarding entry point at the end of 7.1: the explanation screen only. The permission request,
 * the type selection and the completion flag are P7-01..P7-05, so this screen makes no promise it
 * cannot keep yet.
 */
@Composable
@Suppress("FunctionNaming")
fun OnboardingScreen(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.padding(HmSpacing.SCREEN_MARGIN.dp)) {
            Text(text = title, style = HmType.title, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = body,
                style = HmType.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HmSpacing.CARD_GAP.dp),
            )
        }
    }
}
