package com.zeroxapp.mynotes.ai.ui.writing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeroxapp.mynotes.ai.repository.AIRepository
import com.zeroxapp.mynotes.ai.repository.SummarizeMode
import com.zeroxapp.mynotes.ai.repository.WritingAction
import com.zeroxapp.mynotes.ai.storage.AIKeyManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AIWritingViewModel @Inject constructor(
    private val aiRepository: AIRepository,
    private val keyManager: AIKeyManager
) : ViewModel() {

    private val _resultText = MutableStateFlow("")
    val resultText: StateFlow<String> = _resultText.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _currentAction = MutableStateFlow<String?>(null)
    val currentAction: StateFlow<String?> = _currentAction.asStateFlow()

    val isConfigured: Boolean get() = aiRepository.isConfigured()

    private var streamingJob: Job? = null

    fun applyWritingAction(action: WritingAction, text: String) {
        if (_isStreaming.value) return
        _resultText.value = ""
        _errorMessage.value = null
        _currentAction.value = action.name
        _isStreaming.value = true

        streamingJob = viewModelScope.launch {
            try {
                aiRepository.streamWritingAction(action, text).collect { token ->
                    if (token.startsWith("[ERROR:")) {
                        _errorMessage.value = parseError(token)
                        _isStreaming.value = false
                    } else {
                        _resultText.value += token
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isStreaming.value = false
            }
        }
    }

    fun applySummarize(mode: SummarizeMode, text: String) {
        if (_isStreaming.value) return
        _resultText.value = ""
        _errorMessage.value = null
        _currentAction.value = "SUMMARIZE_${mode.name}"
        _isStreaming.value = true

        streamingJob = viewModelScope.launch {
            try {
                aiRepository.streamSummarize(text, mode).collect { token ->
                    if (token.startsWith("[ERROR:")) {
                        _errorMessage.value = parseError(token)
                        _isStreaming.value = false
                    } else {
                        _resultText.value += token
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isStreaming.value = false
            }
        }
    }

    fun stopGeneration() {
        streamingJob?.cancel()
        _isStreaming.value = false
    }

    fun clearResult() {
        _resultText.value = ""
        _errorMessage.value = null
        _currentAction.value = null
    }

    private fun parseError(token: String): String {
        val code = token.removePrefix("[ERROR:").removeSuffix("]")
        return when (code) {
            "NO_KEY" -> "No API key. Add your NVIDIA NIMs key in AI Settings."
            "INVALID_KEY" -> "Invalid API key. Check AI Settings."
            "RATE_LIMIT" -> "Rate limit reached. Please wait a moment."
            else -> "Error: $code"
        }
    }
}
