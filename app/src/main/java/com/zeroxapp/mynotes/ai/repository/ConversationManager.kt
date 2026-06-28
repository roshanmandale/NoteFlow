package com.zeroxapp.mynotes.ai.repository

import com.zeroxapp.mynotes.ai.model.AIConversation
import com.zeroxapp.mynotes.ai.model.AIMessage
import com.zeroxapp.mynotes.ai.model.AIRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConversationManager @Inject constructor() {

    private val _conversations = MutableStateFlow<List<AIConversation>>(emptyList())
    val conversations: StateFlow<List<AIConversation>> = _conversations.asStateFlow()

    private val _activeConversation = MutableStateFlow<AIConversation?>(null)
    val activeConversation: StateFlow<AIConversation?> = _activeConversation.asStateFlow()

    fun createConversation(title: String = "New Chat", model: String = "meta/llama-3.1-8b-instruct"): AIConversation {
        val conv = AIConversation(title = title, model = model)
        _conversations.update { listOf(conv) + it }
        _activeConversation.value = conv
        return conv
    }

    fun setActiveConversation(conversationId: String) {
        _activeConversation.value = _conversations.value.find { it.id == conversationId }
    }

    fun addMessage(conversationId: String, message: AIMessage): AIConversation? {
        var updated: AIConversation? = null
        _conversations.update { list ->
            list.map { conv ->
                if (conv.id == conversationId) {
                    val newConv = conv.copy(
                        messages = conv.messages + message,
                        modifiedDate = System.currentTimeMillis()
                    )
                    updated = newConv
                    newConv
                } else conv
            }
        }
        if (_activeConversation.value?.id == conversationId) {
            _activeConversation.value = updated
        }
        return updated
    }

    fun updateLastAssistantMessage(conversationId: String, newContent: String, isStreaming: Boolean = false) {
        _conversations.update { list ->
            list.map { conv ->
                if (conv.id == conversationId) {
                    val messages = conv.messages.toMutableList()
                    val lastIdx = messages.indexOfLast { it.role == AIRole.ASSISTANT }
                    if (lastIdx >= 0) {
                        messages[lastIdx] = messages[lastIdx].copy(
                            content = newContent,
                            isStreaming = isStreaming
                        )
                    }
                    val updated = conv.copy(messages = messages, modifiedDate = System.currentTimeMillis())
                    if (_activeConversation.value?.id == conversationId) {
                        _activeConversation.value = updated
                    }
                    updated
                } else conv
            }
        }
    }

    fun removeLastMessage(conversationId: String) {
        _conversations.update { list ->
            list.map { conv ->
                if (conv.id == conversationId && conv.messages.isNotEmpty()) {
                    val updated = conv.copy(messages = conv.messages.dropLast(1))
                    if (_activeConversation.value?.id == conversationId) {
                        _activeConversation.value = updated
                    }
                    updated
                } else conv
            }
        }
    }

    fun updateConversationTitle(conversationId: String, title: String) {
        _conversations.update { list ->
            list.map { conv ->
                if (conv.id == conversationId) {
                    val updated = conv.copy(title = title)
                    if (_activeConversation.value?.id == conversationId) {
                        _activeConversation.value = updated
                    }
                    updated
                } else conv
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        _conversations.update { it.filter { c -> c.id != conversationId } }
        if (_activeConversation.value?.id == conversationId) {
            _activeConversation.value = null
        }
    }

    fun clearHistory(conversationId: String) {
        _conversations.update { list ->
            list.map { conv ->
                if (conv.id == conversationId) {
                    val updated = conv.copy(messages = emptyList())
                    if (_activeConversation.value?.id == conversationId) {
                        _activeConversation.value = updated
                    }
                    updated
                } else conv
            }
        }
    }

    fun getMessagesForApi(conversationId: String): List<AIMessage> {
        return _conversations.value.find { it.id == conversationId }?.messages ?: emptyList()
    }
}
