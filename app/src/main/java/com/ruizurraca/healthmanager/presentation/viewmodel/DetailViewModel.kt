package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.data.health.HealthConnectDataSource
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.SyncMetadata
import com.ruizurraca.healthmanager.domain.repository.SyncMetadataRepository
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import com.ruizurraca.healthmanager.domain.usecase.SyncHealthDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val getHealthDataUseCase: GetHealthDataUseCase,
    private val syncHealthDataUseCase: SyncHealthDataUseCase,
    private val syncMetadataRepository: SyncMetadataRepository,
    private val healthConnectDataSource: HealthConnectDataSource
) : ViewModel() {

    val category: String =
        savedStateHandle["category"] ?: throw IllegalArgumentException("Category required")

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing

    val syncMetadata: StateFlow<SyncMetadata?> =
        syncMetadataRepository.getSyncMetadataFlow(category)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val records: StateFlow<List<HealthRecord>> = when (category.lowercase()) {
        "steps" -> getHealthDataUseCase.getSteps()
        "weight" -> getHealthDataUseCase.getWeight()
        "sleep" -> getHealthDataUseCase.getSleep()
        "heart_rate" -> getHealthDataUseCase.getHeartRate()
        "calories" -> getHealthDataUseCase.getCalories()
        "activity" -> getHealthDataUseCase.getExercise()
        else -> flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        syncCategory()
    }

    fun syncCategory() {
        viewModelScope.launch {
            _isSyncing.value = true
            val hasHistoryPermission = healthConnectDataSource.hasHistoryPermission()
            syncHealthDataUseCase.syncCategory(
                category,
                hasHistoryPermission = hasHistoryPermission
            )
            _isSyncing.value = false
        }
    }
}
