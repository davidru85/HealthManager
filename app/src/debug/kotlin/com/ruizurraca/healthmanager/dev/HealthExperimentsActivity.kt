package com.ruizurraca.healthmanager.dev

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint

/**
 * Debug-only bench for the V-01..V-04 experiments. It shows counts, type names and exception class
 * names; it never prints health values, ids, dates or tokens, and it never fakes a result.
 */
@AndroidEntryPoint
class HealthExperimentsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ExperimentsScreen(viewModel = viewModels<ExperimentsViewModel>().value) }
    }
}

@Composable
private fun ExperimentsScreen(viewModel: ExperimentsViewModel) {
    val lines by viewModel.log.collectAsStateWithLifecycle()
    val launcher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { result ->
            viewModel.recordGranted(result.filterValues { it }.keys)
        }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Health experiments (debug)", style = MaterialTheme.typography.titleMedium)
            Button(onClick = { launcher.launch(viewModel.requestPermissions().toTypedArray()) }) {
                Text("Request permissions")
            }
            Button(onClick = viewModel::showGranted) { Text("Show granted") }
            Button(onClick = viewModel::availability) { Text("Availability") }
            Button(onClick = viewModel::tokenSteps) { Text("Token steps") }
            Button(onClick = viewModel::changes) { Text("Changes (last token)") }
            Button(onClick = viewModel::readStepsLast30Days) { Text("Read steps last 30 days") }
            Button(onClick = viewModel::readStepsLast60Days) { Text("Read steps last 60 days") }
            Button(onClick = viewModel::aggregateStepsLast7Days) { Text("Aggregate steps last 7 days") }
            Button(onClick = viewModel::syncStepsNow) { Text("Sync steps now") }
            Button(onClick = viewModel::showState) { Text("Show state") }
            Button(onClick = viewModel::wipeLocalSteps) { Text("Wipe local steps") }
            Button(onClick = viewModel::syncCalories) { Text("Sync calories now") }
            Button(onClick = viewModel::showCaloriesState) { Text("Show calories state") }
            Button(onClick = viewModel::readInBackgroundAfter15s) { Text("Read in 15 s (go to background)") }
            Button(onClick = viewModel::quotaLoop) { Text("Quota loop") }
            Button(onClick = viewModel::armSyncFailure) { Text("Inject next sync IOException") }
            Button(onClick = viewModel::armTokenInvalidation) { Text("Invalidate steps token") }
            Button(onClick = viewModel::setLastSuccess25DaysAgo) { Text("Set last steps success 25 days ago") }
            Button(onClick = viewModel::resetOverrides) { Text("Reset debug overrides") }
            Text("Log", style = MaterialTheme.typography.titleSmall)
            lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
