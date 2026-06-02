package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.usecase.RequestAiAnalysisUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AiAnalysisViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val requestAiAnalysisUseCase: RequestAiAnalysisUseCase
) : ViewModel() {

    val category: String? = savedStateHandle["category"]
    val activityId: String? = savedStateHandle["activityId"]

    private val _uiState = MutableStateFlow<AiAnalysisUiState>(AiAnalysisUiState.Loading)
    val uiState: StateFlow<AiAnalysisUiState> = _uiState

    init {
        runAnalysis()
    }

    fun runAnalysis() {
        viewModelScope.launch {
            _uiState.value = AiAnalysisUiState.Loading
            val result = requestAiAnalysisUseCase.execute(
                userId = "test_user_id",
                category = category,
                activityId = activityId
            )
            result.fold(
                onSuccess = { response ->
                    _uiState.value = AiAnalysisUiState.Success(response)
                },
                onFailure = { error ->
                    _uiState.value = AiAnalysisUiState.Error(error.message ?: "Failed to generate report")
                }
            )
        }
    }
}

sealed interface AiAnalysisUiState {
    object Loading : AiAnalysisUiState
    data class Success(val response: AiAnalysisResponse) : AiAnalysisUiState
    data class Error(val message: String) : AiAnalysisUiState
}
