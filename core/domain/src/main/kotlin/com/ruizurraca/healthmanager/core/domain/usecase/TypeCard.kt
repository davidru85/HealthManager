package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.TypePhase
import java.time.Instant

/** One data type's card: its content, plus the sync state that decorates it. */
data class TypeCard<T>(
    val content: T?,
    val phase: TypePhase,
    val importProgress: ImportProgress?,
    val lastSuccessAt: Instant?,
)
