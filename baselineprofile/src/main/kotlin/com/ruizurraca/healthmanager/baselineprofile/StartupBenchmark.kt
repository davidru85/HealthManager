package com.ruizurraca.healthmanager.baselineprofile

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * P10-01's acceptance measurement: cold start until the dashboard reports fully drawn, with cached
 * data, on the release-like `benchmark` variant.
 *
 * `startupCompilationPartial` is the acceptance number; `startupCompilationNone` is diagnostic and
 * is explicitly not a substitute — an unprofiled release is not what ships.
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun startupCompilationPartial() =
        rule.measureRepeated(
            packageName = "com.ruizurraca.healthmanager",
            metrics = listOf(StartupTimingMetric()),
            compilationMode = CompilationMode.Partial(),
            startupMode = StartupMode.COLD,
            iterations = ITERATIONS,
            setupBlock = { pressHome() },
        ) {
            // The app reports fully drawn itself once cached rows render (ReportFullyDrawnEffect), so
            // the metric ends on content, not on an empty first frame.
            startActivityAndWait()
        }

    @Test
    fun startupCompilationNone() =
        rule.measureRepeated(
            packageName = "com.ruizurraca.healthmanager",
            metrics = listOf(StartupTimingMetric()),
            compilationMode = CompilationMode.None(),
            startupMode = StartupMode.COLD,
            iterations = ITERATIONS,
            setupBlock = { pressHome() },
        ) {
            startActivityAndWait()
        }

    private companion object {
        const val ITERATIONS = 10
    }
}
