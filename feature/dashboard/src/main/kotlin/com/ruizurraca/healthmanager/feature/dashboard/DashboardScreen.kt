package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType

/**
 * The dashboard frame that exists at the end of 7.1: the title, the freshness line and an honest
 * empty state. The hero card, the six cards and the banners are P8; rendering fake cards here would
 * be worse than not rendering them, because "no data yet" and "0 steps" must never look alike.
 */
@Composable
@Suppress("FunctionNaming")
fun DashboardScreen(
    freshness: String,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.padding(HmSpacing.SCREEN_MARGIN.dp)) {
            Text(
                text = freshness,
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Health Manager",
                style = HmType.title,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = HmSpacing.GRID.dp),
            )
        }
    }
}

@Preview(name = "Dashboard, light", showBackground = true)
@Preview(name = "Dashboard, dark", showBackground = true, backgroundColor = 0xFF0A0B12)
@Composable
private fun DashboardScreenPreview() {
    HmTheme { DashboardScreen(freshness = "Not synced yet") }
}
