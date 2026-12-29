package com.ruizurraca.healthmanager.core.ui

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.TypePhase
import kotlin.test.Test

/** The mapping table of P16-25, one row per case. */
class MetricsStateForTest {
    @Test
    fun `given permission missing then PermissionMissing keeps the content`() {
        assertThat(metricsStateFor("rows", TypePhase.PERMISSION_MISSING, null))
            .isEqualTo(MetricsUiState.PermissionMissing("rows"))
    }

    @Test
    fun `given failed then Failed carries the cached content and the reason`() {
        assertThat(metricsStateFor("rows", TypePhase.FAILED, SyncFailure.Transient))
            .isEqualTo(MetricsUiState.Failed("rows", SyncFailure.Transient))
    }

    @Test
    fun `given failed with no reason then Failed says Unknown`() {
        assertThat(metricsStateFor(null, TypePhase.FAILED, null))
            .isEqualTo(MetricsUiState.Failed(null, SyncFailure.Unexpected("Unknown")))
    }

    @Test
    fun `given never synced and no content then NotSynced`() {
        assertThat(metricsStateFor<String>(null, TypePhase.NEVER_SYNCED, null))
            .isEqualTo(MetricsUiState.NotSynced)
    }

    @Test
    fun `given importing and no content then NoData`() {
        assertThat(metricsStateFor<String>(null, TypePhase.IMPORTING, null))
            .isEqualTo(MetricsUiState.NoData)
    }

    @Test
    fun `given up to date and no content then NoData`() {
        assertThat(metricsStateFor<String>(null, TypePhase.UP_TO_DATE, null))
            .isEqualTo(MetricsUiState.NoData)
    }

    @Test
    fun `given content then Content whatever the phase`() {
        assertThat(metricsStateFor("rows", TypePhase.UP_TO_DATE, null))
            .isEqualTo(MetricsUiState.Content("rows"))
        assertThat(metricsStateFor("rows", TypePhase.NEVER_SYNCED, null))
            .isEqualTo(MetricsUiState.Content("rows"))
        assertThat(metricsStateFor("rows", TypePhase.IMPORTING, null))
            .isEqualTo(MetricsUiState.Content("rows"))
    }
}
