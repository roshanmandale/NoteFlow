package com.zeroxapp.mynotes.ai.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeroxapp.mynotes.ai.model.AIConversation
import com.zeroxapp.mynotes.ai.model.AIMessage
import com.zeroxapp.mynotes.ai.model.AIRole
import com.zeroxapp.mynotes.ai.repository.AIRepository
import com.zeroxapp.mynotes.ai.repository.ConversationManager
import com.zeroxapp.mynotes.ai.storage.AIKeyManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AIChatViewModel @Inject constructor(
    private val aiRepository: AIRepository,
    private val conversationManager: ConversationManager,
    private val keyManager: AIKeyManager
) : ViewModel() {

    val conversations: StateFlow<List<AIConversation>> = conversationManager.conversations
    val activeConversation: StateFlow<AIConversation?> = conversationManager.activeConversation

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val isConfigured: Boolean get() = aiRepository.isConfigured()

    private var streamingJob: Job? = null
    private var currentConversationId: String? = null

    init {
        // Start with one active conversation
        val conv = conversationManager.createConversation()
        currentConversationId = conv.id
    }

    fun startNewConversation() {
        val conv = conversationManager.createConversation()
        currentConversationId = conv.id
    }

    fun setInput(text: String) {
        _inputText.value = text
    }

    fun sendMessage(text: String = _inputText.value) {
        val convId = currentConversationId ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isStreaming.value) return
        if (!isConfigured) {
            _errorMessage.value = "Please configure your NVIDIA NIMs API key in AI Settings."
            return
        }

        _inputText.value = ""
        _errorMessage.value = null

        // Add user message
        conversationManager.addMessage(convId, AIMessage(role = AIRole.USER, content = trimmed))

        // Add placeholder AI message
        val assistantMsg = AIMessage(role = AIRole.ASSISTANT, content = "", isStreaming = true)
        conversationManager.addMessage(convId, assistantMsg)

        _isStreaming.value = true
        var accumulated = ""

        streamingJob = viewModelScope.launch {
            try {
                aiRepository.chat(convId, trimmed).collect { token ->
                    if (token.startsWith("[ERROR:")) {
                        val errCode = token.removePrefix("[ERROR:").removeSuffix("]")
                        val msg = when {
                            errCode == "NO_KEY" -> "No API key configured. Go to AI Settings to add your NVIDIA NIMs key."
                            errCode == "INVALID_KEY" -> "Invalid API key. Please check your NVIDIA NIMs key in AI Settings."
                            errCode == "RATE_LIMIT" -> "Rate limit reached. Please wait a moment and try again."
                            else -> "Network error: $errCode"
                        }
                        conversationManager.updateLastAssistantMessage(convId, msg, isStreaming = false)
                        _errorMessage.value = msg
                    } else {
                        accumulated += token
                        conversationManager.updateLastAssistantMessage(convId, accumulated, isStreaming = true)
                    }
                }
                conversationManager.updateLastAssistantMessage(convId, accumulated, isStreaming = false)
            } catch (e: Exception) {
                conversationManager.updateLastAssistantMessage(
                    convId, "Error: ${e.message}", isStreaming = false
                )
            } finally {
                _isStreaming.value = false
            }
        }
    }

    fun stopGeneration() {
        streamingJob?.cancel()
        val convId = currentConversationId ?: return
        _isStreaming.value = false
        // Finalize current accumulated text
        val conv = activeConversation.value ?: return
        val lastMsg = conv.messages.lastOrNull { it.role == AIRole.ASSISTANT } ?: return
        conversationManager.updateLastAssistantMessage(convId, lastMsg.content + " ◼", isStreaming = false)
    }

    fun regenerateLast() {
        val convId = currentConversationId ?: return
        val conv = activeConversation.value ?: return
        val userMessages = conv.messages.filter { it.role == AIRole.USER }
        val lastUserText = userMessages.lastOrNull()?.content ?: return

        // Remove last AI response
        conversationManager.removeLastMessage(convId)
        conversationManager.removeLastMessage(convId)

        sendMessage(lastUserText)
    }

    fun clearHistory() {
        currentConversationId?.let { conversationManager.clearHistory(it) }
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    fun sendQuickPrompt(prompt: String) {
        sendMessage(prompt)
    }
}
