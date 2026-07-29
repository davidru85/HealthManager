package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class WeightDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val healthRepository: HealthRepository
) : ViewModel() {

    private val recordId: String =
        savedStateHandle["recordId"] ?: throw IllegalArgumentException("Record ID required")

    private val _uiState = MutableStateFlow<WeightDetailUiState>(WeightDetailUiState.Loading)
    val uiState: StateFlow<WeightDetailUiState> = _uiState

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.value = WeightDetailUiState.Loading
            
            // We don't have a getWeightById, so we fetch a small window around the record's time
            // Or better, we fetch all and find it, but let's assume we can get it from the repo.
            // Since we don't have getById, I'll use a wide range to find this specific record.
            val allWeight = healthRepository.getWeightRecords(
                Instant.MIN, Instant.MAX
            )
            val weightRecord = allWeight.find { it.id == recordId }

            if (weightRecord == null) {
                _uiState.value = WeightDetailUiState.Error("Weight record not found")
                return@launch
            }

            // Find body fat within 5 minutes
            val start = weightRecord.time.minus(Duration.ofMinutes(5))
            val end = weightRecord.time.plus(Duration.ofMinutes(5))
            val bodyFatRecords = healthRepository.getBodyFatRecords(start, end)
            
            val closestFat = bodyFatRecords.minByOrNull { 
                Duration.between(it.time, weightRecord.time).abs().toMillis() 
            }

            _uiState.value = WeightDetailUiState.Success(
                weight = weightRecord,
                bodyFat = closestFat
            )
        }
    }
}

sealed interface WeightDetailUiState {
    object Loading : WeightDetailUiState
    data class Success(
        val weight: HealthRecord.Weight,
        val bodyFat: HealthRecord.BodyFat?
    ) : WeightDetailUiState
    data class Error(val message: String) : WeightDetailUiState
}
