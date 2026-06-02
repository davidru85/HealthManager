package com.ruizurraca.healthmanager.data.ai

import com.ruizurraca.healthmanager.domain.model.AiActivityRecord
import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiMetrics
import com.ruizurraca.healthmanager.domain.model.AiStepRecord
import com.ruizurraca.healthmanager.domain.model.AiSyncRange
import com.ruizurraca.healthmanager.domain.model.AiWeightRecord
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class MockRemoteAiAnalysisProviderTest {

    private val provider = MockRemoteAiAnalysisProvider()

    private fun request(metrics: AiMetrics) = AiAnalysisRequest(
        userId = "user_1",
        syncRange = AiSyncRange("2026-04-01T00:00:00Z", "2026-05-01T00:00:00Z"),
        metrics = metrics
    )

    @Test
    fun analyzeReturnsStepsReportWhenOnlyStepsPresent() = runTest {
        val result = provider.analyzeHealthData(
            request(AiMetrics(steps = listOf(AiStepRecord("2026-04-10", 9000))))
        )

        assertTrue(result.markdownReport.contains("Pasos"))
        assertTrue(result.reportId.isNotBlank())
        // timestamp must be a valid Instant (throws if not)
        Instant.parse(result.timestampIso)
    }

    @Test
    fun analyzeReturnsWeightReportWhenOnlyWeightPresent() = runTest {
        val result = provider.analyzeHealthData(
            request(AiMetrics(weight = listOf(AiWeightRecord("2026-04-10T08:00:00Z", 80.0))))
        )

        assertTrue(result.markdownReport.contains("Peso"))
    }

    @Test
    fun analyzeReturnsGeneralReportWhenMultipleMetricsPresent() = runTest {
        val result = provider.analyzeHealthData(
            request(
                AiMetrics(
                    steps = listOf(AiStepRecord("2026-04-10", 9000)),
                    activities = listOf(AiActivityRecord("2026-04-10", "Running", 45))
                )
            )
        )

        assertTrue(result.markdownReport.contains("Reporte de Salud General"))
    }
}
