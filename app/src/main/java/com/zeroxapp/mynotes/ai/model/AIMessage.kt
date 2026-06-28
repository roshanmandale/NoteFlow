package com.zeroxapp.mynotes.ai.model

data class AIMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val role: AIRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

enum class AIRole { USER, ASSISTANT, SYSTEM }
