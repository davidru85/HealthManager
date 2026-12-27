package com.ruizurraca.healthmanager.feature.dashboard

import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.usecase.DegradedMode
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncStatus
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The banner matrix: status × degraded mode × freshness. Priority and the two-banner cap are the
 * parts a reviewer cannot eyeball, so each combination is asserted.
 */
class DashboardBannerMapperTest {
    private val age = Duration.ofHours(30)
    private val fresh = Freshness.Fresh(Duration.ofMinutes(5))
    private val stale = Freshness.Stale(age)
    private val never = Freshness.Never

    private fun failed(failure: SyncFailure) = SyncStatus.Failed(Instant.EPOCH, failure)

    @Test
    fun `given each failure then its exact message and action`() {
        val cases =
            listOf(
                SyncFailure.PermissionMissing to (DashboardBannerMessage.PERMISSION_MISSING to null),
                SyncFailure.Unavailable to (DashboardBannerMessage.UNAVAILABLE to BannerAction.RETRY),
                SyncFailure.QuotaExceeded to (DashboardBannerMessage.QUOTA_EXCEEDED to BannerAction.RETRY),
                SyncFailure.Transient to (DashboardBannerMessage.TRANSIENT to BannerAction.RETRY),
                SyncFailure.StorageError to (DashboardBannerMessage.STORAGE_ERROR to BannerAction.RETRY),
                SyncFailure.Unexpected("boom") to (DashboardBannerMessage.UNEXPECTED to BannerAction.RETRY),
            )

        cases.forEach { (failure, expected) ->
            val banners = DashboardBannerMapper.map(failed(failure), DegradedMode.NONE, fresh)

            assertEquals(1, banners.size, "one banner for $failure")
            assertEquals(expected.first, banners.single().message)
            assertEquals(expected.second, banners.single().action)
        }
    }

    @Test
    fun `given a permission failure then retry is not offered`() {
        val banners = DashboardBannerMapper.map(failed(SyncFailure.PermissionMissing), DegradedMode.NONE, fresh)

        // Retrying cannot grant a permission; the dialog is the only useful action.
        assertNull(banners.single().action)
    }

    @Test
    fun `given an unexpected failure then the error class never reaches the banner`() {
        val banners =
            DashboardBannerMapper.map(
                failed(SyncFailure.Unexpected("IllegalStateException")),
                DegradedMode.NONE,
                fresh,
            )

        // Only the enum is exposed; the class name is diagnostic, not user copy.
        assertEquals(DashboardBannerMessage.UNEXPECTED, banners.single().message)
    }

    @Test
    fun `given no failure and fresh data then no banner`() {
        assertTrue(DashboardBannerMapper.map(SyncStatus.Idle(Instant.EPOCH), DegradedMode.NONE, fresh).isEmpty())
    }

    @Test
    fun `given stale data then the stale banner offers retry`() {
        val banners = DashboardBannerMapper.map(SyncStatus.Idle(Instant.EPOCH), DegradedMode.NONE, stale)

        assertEquals(listOf(DashboardBannerKind.STALE), banners.map { it.kind })
        assertEquals(BannerAction.RETRY, banners.single().action)
    }

    @Test
    fun `given never synced then no stale banner`() {
        // Never is not stale: "not synced yet" is the freshness line, not a warning.
        assertTrue(DashboardBannerMapper.map(SyncStatus.Idle(null), DegradedMode.NONE, never).isEmpty())
    }

    @Test
    fun `given each degraded mode then the degraded banner offers background`() {
        listOf(DegradedMode.BACKGROUND_PERMISSION_MISSING, DegradedMode.BACKGROUND_UNAVAILABLE).forEach { mode ->
            val banners = DashboardBannerMapper.map(SyncStatus.Idle(Instant.EPOCH), mode, fresh)

            assertEquals(DashboardBannerMessage.DEGRADED, banners.single().message)
            val expected =
                BannerAction.TURN_ON_BACKGROUND.takeIf { mode == DegradedMode.BACKGROUND_PERMISSION_MISSING }
            assertEquals(expected, banners.single().action)
        }
    }

    @Test
    fun `given failure stale and degraded then the error comes first and at most two are shown`() {
        val banners =
            DashboardBannerMapper.map(
                failed(SyncFailure.Transient),
                DegradedMode.BACKGROUND_PERMISSION_MISSING,
                stale,
            )

        assertEquals(2, banners.size)
        assertEquals(DashboardBannerKind.ERROR, banners.first().kind)
        assertEquals(DashboardBannerKind.STALE, banners.last().kind)
    }

    @Test
    fun `given a permission failure and stale data then the error and the stale banner appear`() {
        val banners = DashboardBannerMapper.map(failed(SyncFailure.PermissionMissing), DegradedMode.NONE, stale)

        assertEquals(listOf(DashboardBannerKind.ERROR, DashboardBannerKind.STALE), banners.map { it.kind })
    }

    @Test
    fun `given running status then no error banner appears`() {
        val banners = DashboardBannerMapper.map(SyncStatus.Running(null, emptySet()), DegradedMode.NONE, fresh)

        assertTrue(banners.isEmpty())
    }

    @Test
    fun `given an error then freshness is not rewritten by it`() {
        // The freshness value is an input; the mapper must not turn failure into a freshness change.
        val banners = DashboardBannerMapper.map(failed(SyncFailure.Transient), DegradedMode.NONE, fresh)

        assertEquals(DashboardBannerKind.ERROR, banners.single().kind)
    }
}
