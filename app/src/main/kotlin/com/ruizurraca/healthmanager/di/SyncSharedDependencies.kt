package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper

/**
 * The inputs every type syncer provider needs. It exists because six providers sat at the parameter
 * threshold and the seventh argument (the real exception mapper) would have tipped each one over;
 * grouping the shared inputs is better than raising a limit the codebase is already touching.
 */
class SyncSharedDependencies(
    val mapper: SyncExceptionMapper,
    val settings: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
    val time: SyncTimeConfig,
    /** Live: a grant or revocation is seen on the next run, not at process start. */
    val grantedPermissions: suspend () -> Set<String>,
    /** ADR-030: 30 days until the type's list is opened, then the configured range. */
    val historyWindows: com.ruizurraca.healthmanager.core.data.sync.HistoryWindowPolicy,
)
