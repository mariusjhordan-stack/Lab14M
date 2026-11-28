package dev.mindfuldays.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.mindfuldays.app.data.model.MindfulnessAttitude
import dev.mindfuldays.app.data.remote.GeminiApiService
import dev.mindfuldays.app.data.repository.AttitudeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MindfulnessUiState(
    val attitude: MindfulnessAttitude,
    val aiReflection: String = "Embracing the present moment is the starting point of all authentic transformation.",
    val isLoadingAi: Boolean = false,
    val recommendation: String = "",
    val word: String = "",
    val wordMeaning: String = "",
    val isOfflineFallback: Boolean = false
)

class MindfulnessViewModel(
    private val repository: AttitudeRepository = AttitudeRepository(),
    private val geminiService: GeminiApiService = GeminiApiService()
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        MindfulnessUiState(attitude = repository.getTodayAttitude())
    )
    val uiState: StateFlow<MindfulnessUiState> = _uiState.asStateFlow()

    fun generateAiReflection(
        attitudeTitle: String? = null,
        languageCode: String = "en"
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAi = true) }
            val titleToUse = attitudeTitle ?: _uiState.value.attitude.let {
                it.name.ifBlank { "Mindfulness" }
            }
            val reflection = geminiService.generateReflectionPackage(titleToUse, languageCode)
            _uiState.update {
                it.copy(
                    aiReflection = reflection.reflection,
                    recommendation = reflection.recommendation,
                    word = reflection.word,
                    wordMeaning = reflection.meaning,
                    isOfflineFallback = reflection.isFallback,
                    isLoadingAi = false
                )
            }
        }
    }
}
