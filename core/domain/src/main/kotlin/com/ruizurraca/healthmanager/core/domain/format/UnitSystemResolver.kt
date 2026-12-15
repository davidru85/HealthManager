package com.ruizurraca.healthmanager.core.domain.format

import com.ruizurraca.healthmanager.core.model.UnitSystem
import java.util.Locale

/**
 * Metric vs imperial (ADR-016): an explicit override wins, then the region decides. The region is the
 * only input — never the locale's language, because `en_GB` is metric and `en_US` is imperial.
 *
 * Countries that are metric despite their neighbours are listed explicitly rather than inferred:
 * a wrong guess here changes every number the user sees.
 */
class UnitSystemResolver {
    fun resolve(
        override: UnitSystem?,
        region: String?,
    ): UnitSystem {
        val normalised = region?.trim()?.uppercase(Locale.ROOT)
        val byRegion =
            if (normalised.isNullOrEmpty()) {
                UnitSystem.METRIC
            } else {
                if (normalised in IMPERIAL_REGIONS) UnitSystem.IMPERIAL else UnitSystem.METRIC
            }
        return override ?: byRegion
    }

    private companion object {
        /** The three countries that use imperial units for body weight and distance in practice. */
        val IMPERIAL_REGIONS = setOf("US", "LR", "MM")
    }
}
