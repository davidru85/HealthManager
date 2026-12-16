package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Instant

/**
 * Pagination is the difference between "the user's data is stored" and "the first 1000 records of
 * each block are stored". The SDK caps a page at 1000 and hands back a token; ignoring it was the
 * defect.
 */
class ReadAllTest {
    private val window = TimeWindow(Instant.EPOCH, Instant.EPOCH.plusSeconds(86_400))

    private class PagedSource(
        private val tokens: List<String?>,
    ) : HealthConnectDataSource by FailingSource() {
        val requestedTokens = mutableListOf<String?>()

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage {
            requestedTokens += pageToken
            val index = requestedTokens.size - 1
            return HcRecordsPage(emptyList(), tokens.getOrNull(index))
        }
    }

    @Test
    fun `given three pages then every page is delivered in order`() =
        runTest {
            val source = PagedSource(listOf("t2", "t3", null))
            val pages = mutableListOf<HcRecordsPage>()

            source.readAll(HealthDataType.STEPS, window, setOf(HcRecordClass.STEPS)) { pages += it }

            assertThat(pages.size).isEqualTo(3)
            assertThat(source.requestedTokens).isEqualTo(listOf(null, "t2", "t3"))
        }

    @Test
    fun `given a single page then it stops after one call`() =
        runTest {
            val source = PagedSource(listOf(null))
            var calls = 0

            source.readAll(HealthDataType.STEPS, window, setOf(HcRecordClass.STEPS)) { calls += 1 }

            assertThat(calls).isEqualTo(1)
        }

    @Test
    fun `given the last page then the loop ends even when it carries records`() =
        runTest {
            val source = PagedSource(listOf("t2", null))
            var calls = 0

            source.readAll(HealthDataType.STEPS, window, setOf(HcRecordClass.STEPS)) { calls += 1 }

            assertThat(calls).isEqualTo(2)
        }
}
