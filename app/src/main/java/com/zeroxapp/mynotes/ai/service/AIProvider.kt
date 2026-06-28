package com.zeroxapp.mynotes.ai.service

import com.zeroxapp.mynotes.ai.model.AIMessage
import kotlinx.coroutines.flow.Flow

interface AIProvider {
    /**
     * Send messages and stream back response tokens as a Flow<String>.
     * Each emission is a partial text token.
     */
    fun streamChat(
        messages: List<AIMessage>,
        model: String = "meta/llama-3.1-8b-instruct",
        temperature: Float = 0.7f,
        maxTokens: Int = 2048
    ): Flow<String>

    /**
     * Non-streaming single completion — for short AI tasks like title generation.
     */
    suspend fun complete(
        prompt: String,
        model: String = "meta/llama-3.1-8b-instruct",
        temperature: Float = 0.5f,
        maxTokens: Int = 512
    ): Result<String>

    /**
     * Return the name of this provider for display in settings.
     */
    fun providerName(): String
}
