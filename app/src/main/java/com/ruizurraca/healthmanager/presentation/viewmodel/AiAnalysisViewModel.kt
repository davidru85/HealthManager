package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.domain.repository.AiRoutingEvent
import com.ruizurraca.healthmanager.domain.repository.LocalAiProvider
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import com.ruizurraca.healthmanager.domain.usecase.RequestAiAnalysisUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AiAnalysisViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val requestAiAnalysisUseCase: RequestAiAnalysisUseCase,
    private val localAiProvider: LocalAiProvider,
    private val remoteProviders: List<@JvmSuppressWildcards RemoteAiProvider>,
    private val aiAnalysisProvider: AiAnalysisProvider
) : ViewModel() {

    val category: String? = savedStateHandle["category"]
    val activityId: String? = savedStateHandle["activityId"]
    val date: String? = savedStateHandle["date"]
    val sessionId: String? = savedStateHandle["sessionId"]

    private val _uiState =
        MutableStateFlow<AiAnalysisUiState>(AiAnalysisUiState.CheckingAvailability)
    val uiState: StateFlow<AiAnalysisUiState> = _uiState

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val snackbarMessages: Flow<String> = _snackbarMessages.asSharedFlow()

    private var lastSelectedChoice: AiChoice? = null

    init {
        viewModelScope.launch {
            aiAnalysisProvider.events.collect { event ->
                val message = when (event) {
                    is AiRoutingEvent.Attempt -> "Intentando análisis con ${event.displayName}..."
                    is AiRoutingEvent.Success -> "¡Análisis completado con éxito usando ${event.displayName}!"
                    is AiRoutingEvent.Failure -> "Fallo en ${event.displayName}: ${event.errorMessage}"
                }
                _snackbarMessages.emit(message)
            }
        }
        checkAvailabilityAndInitialize()
    }

    private fun checkAvailabilityAndInitialize() {
        viewModelScope.launch {
            val available = mutableListOf<AiProviderInfo>()
            if (localAiProvider.isAvailable()) {
                available.add(
                    AiProviderInfo(
                        id = localAiProvider.id,
                        displayName = localAiProvider.displayName,
                        isLocal = true,
                        choice = AiChoice.LOCAL
                    )
                )
            }
            remoteProviders.forEach { remote ->
                if (remote.isAvailable()) {
                    val choice = when (remote.id) {
                        "gemini_remote_ai_provider" -> AiChoice.GEMINI_REMOTE
                        "chatgpt_remote_ai_provider" -> AiChoice.CHATGPT_REMOTE
                        "openrouter_remote_ai_provider" -> AiChoice.OPENROUTER_REMOTE
                        else -> null
                    }
                    if (choice != null) {
                        available.add(
                            AiProviderInfo(
                                id = remote.id,
                                displayName = remote.displayName,
                                isLocal = false,
                                choice = choice
                            )
                        )
                    }
                }
            }

            if (available.isEmpty()) {
                _uiState.value =
                    AiAnalysisUiState.Error("No AI providers are available or configured.")
            } else if (available.size == 1) {
                runAnalysis(available.first().choice)
            } else {
                _uiState.value = AiAnalysisUiState.ShowProviderSelection(available)
            }
        }
    }

    fun runAnalysis(choice: AiChoice) {
        lastSelectedChoice = choice
        viewModelScope.launch {
            _uiState.value = AiAnalysisUiState.Loading
            val result = requestAiAnalysisUseCase.execute(
                userId = "test_user_id",
                category = category,
                activityId = activityId,
                date = date,
                sessionId = sessionId,
                aiChoice = choice
            )
            result.fold(
                onSuccess = { response ->
                    _uiState.value = AiAnalysisUiState.Success(response)
                },
                onFailure = { error ->
                    _uiState.value =
                        AiAnalysisUiState.Error(error.message ?: "Failed to generate report")
                }
            )
        }
    }

    fun retryAnalysis() {
        val choice = lastSelectedChoice
        if (choice != null) {
            runAnalysis(choice)
        } else {
            checkAvailabilityAndInitialize()
        }
    }
}

data class AiProviderInfo(
    val id: String,
    val displayName: String,
    val isLocal: Boolean,
    val choice: AiChoice
)

sealed interface AiAnalysisUiState {
    object CheckingAvailability : AiAnalysisUiState
    data class ShowProviderSelection(val providers: List<AiProviderInfo>) : AiAnalysisUiState
    object Loading : AiAnalysisUiState
    data class Success(val response: AiAnalysisResponse) : AiAnalysisUiState
    data class Error(val message: String) : AiAnalysisUiState
}
