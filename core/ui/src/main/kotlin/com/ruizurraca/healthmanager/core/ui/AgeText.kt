package com.ruizurraca.healthmanager.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.core.domain.AgeBucket
import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.toAgeBucket

/**
 * The freshness line's text, shared by the dashboard and the six lists (P16-24): the same words and
 * the same 24-hour warning, so a list's age cannot say something the dashboard does not.
 */
@Composable
fun ageText(freshness: Freshness): String {
    val bucket =
        when (freshness) {
            Freshness.Never -> null
            is Freshness.Fresh -> freshness.age.toAgeBucket()
            is Freshness.Stale -> freshness.age.toAgeBucket()
        }
    return when {
        bucket == null -> stringResource(R.string.not_synced)
        else -> ageTextFor(bucket)
    }
}

@Composable
fun ageTextFor(bucket: AgeBucket): String =
    when (bucket) {
        AgeBucket.JustNow -> stringResource(R.string.updated_just_now)
        is AgeBucket.Minutes -> stringResource(R.string.updated_minutes, bucket.n)
        is AgeBucket.Hours -> stringResource(R.string.updated_hours, bucket.n)
        is AgeBucket.Days -> stringResource(R.string.updated_days, bucket.n)
    }
