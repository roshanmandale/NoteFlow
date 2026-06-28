package com.zeroxapp.mynotes.ai.model

data class AIConversation(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String = "New Chat",
    val messages: List<AIMessage> = emptyList(),
    val createdDate: Long = System.currentTimeMillis(),
    val modifiedDate: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val model: String = "meta/llama-3.1-8b-instruct"
)

data class AIResponse(
    val content: String = "",
    val isStreaming: Boolean = false,
    val error: String? = null,
    val isComplete: Boolean = false
)

sealed class AIError {
    data class NetworkError(val message: String) : AIError()
    data class ApiError(val code: Int, val message: String) : AIError()
    object RateLimitError : AIError()
    object NoKeyError : AIError()
    data class UnknownError(val message: String) : AIError()
}
