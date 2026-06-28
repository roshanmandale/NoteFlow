package com.zeroxapp.mynotes.ai.ui.settings

import androidx.lifecycle.ViewModel
import com.zeroxapp.mynotes.ai.storage.AIKeyManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class AISettingsViewModel @Inject constructor(
    private val keyManager: AIKeyManager
) : ViewModel() {

    private val _apiKey = MutableStateFlow(keyManager.getApiKey() ?: "")
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _model = MutableStateFlow(keyManager.getModel())
    val model: StateFlow<String> = _model.asStateFlow()

    private val _temperature = MutableStateFlow(keyManager.getTemperature())
    val temperature: StateFlow<Float> = _temperature.asStateFlow()

    private val _maxTokens = MutableStateFlow(keyManager.getMaxTokens())
    val maxTokens: StateFlow<Int> = _maxTokens.asStateFlow()

    private val _streamingEnabled = MutableStateFlow(keyManager.isStreamingEnabled())
    val streamingEnabled: StateFlow<Boolean> = _streamingEnabled.asStateFlow()

    private val _autoTitle = MutableStateFlow(keyManager.isAutoTitleEnabled())
    val autoTitle: StateFlow<Boolean> = _autoTitle.asStateFlow()

    private val _autoTags = MutableStateFlow(keyManager.isAutoTagsEnabled())
    val autoTags: StateFlow<Boolean> = _autoTags.asStateFlow()

    private val _savedMessage = MutableStateFlow<String?>(null)
    val savedMessage: StateFlow<String?> = _savedMessage.asStateFlow()

    val availableModels = listOf(
        "meta/llama-3.1-8b-instruct",
        "meta/llama-3.1-70b-instruct",
        "meta/llama-3.1-405b-instruct",
        "mistralai/mistral-7b-instruct-v0.3",
        "mistralai/mixtral-8x7b-instruct-v0.1",
        "microsoft/phi-3-mini-128k-instruct",
        "google/gemma-2-9b-it"
    )

    fun setApiKey(key: String) { _apiKey.value = key }
    fun setModel(m: String) { _model.value = m }
    fun setTemperature(t: Float) { _temperature.value = t }
    fun setMaxTokens(t: Int) { _maxTokens.value = t }
    fun setStreamingEnabled(e: Boolean) { _streamingEnabled.value = e }
    fun setAutoTitle(e: Boolean) { _autoTitle.value = e }
    fun setAutoTags(e: Boolean) { _autoTags.value = e }

    fun saveSettings() {
        keyManager.setApiKey(_apiKey.value)
        keyManager.setModel(_model.value)
        keyManager.setTemperature(_temperature.value)
        keyManager.setMaxTokens(_maxTokens.value)
        keyManager.setStreamingEnabled(_streamingEnabled.value)
        keyManager.setAutoTitleEnabled(_autoTitle.value)
        keyManager.setAutoTagsEnabled(_autoTags.value)
        _savedMessage.value = "Settings saved!"
    }

    fun dismissSavedMessage() { _savedMessage.value = null }
}
