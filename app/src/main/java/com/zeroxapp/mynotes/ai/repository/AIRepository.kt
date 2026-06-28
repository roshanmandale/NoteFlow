package com.zeroxapp.mynotes.ai.repository

import com.zeroxapp.mynotes.ai.model.AIMessage
import com.zeroxapp.mynotes.ai.model.AIRole
import com.zeroxapp.mynotes.ai.prompt.PromptTemplates
import com.zeroxapp.mynotes.ai.service.AIProvider
import com.zeroxapp.mynotes.ai.storage.AIKeyManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AIRepository @Inject constructor(
    private val provider: AIProvider,
    private val keyManager: AIKeyManager,
    private val conversationManager: ConversationManager
) {

    fun isConfigured(): Boolean = keyManager.hasApiKey()

    // ────────────────────────────────────────────
    // CHAT
    // ────────────────────────────────────────────

    fun chat(conversationId: String, userText: String): Flow<String> {
        val conv = conversationManager.activeConversation.value ?: return flow {}

        // Build system + history messages
        val systemMsg = AIMessage(role = AIRole.SYSTEM, content = PromptTemplates.SYSTEM_CHAT)
        val history = conversationManager.getMessagesForApi(conversationId)
        val userMsg = AIMessage(role = AIRole.USER, content = userText)

        val allMessages = listOf(systemMsg) + history + userMsg

        return provider.streamChat(
            messages = allMessages,
            model = keyManager.getModel(),
            temperature = keyManager.getTemperature(),
            maxTokens = keyManager.getMaxTokens()
        )
    }

    // ────────────────────────────────────────────
    // WRITING ASSISTANT
    // ────────────────────────────────────────────

    fun streamWritingAction(action: WritingAction, text: String): Flow<String> {
        val prompt = when (action) {
            WritingAction.CONTINUE -> PromptTemplates.continueWriting(text)
            WritingAction.REWRITE -> PromptTemplates.rewrite(text)
            WritingAction.IMPROVE_GRAMMAR -> PromptTemplates.improveGrammar(text)
            WritingAction.FIX_SPELLING -> PromptTemplates.fixSpelling(text)
            WritingAction.PROFESSIONAL_TONE -> PromptTemplates.changeTone(text, "professional")
            WritingAction.CASUAL_TONE -> PromptTemplates.changeTone(text, "casual and conversational")
            WritingAction.FRIENDLY_TONE -> PromptTemplates.changeTone(text, "friendly and warm")
            WritingAction.ACADEMIC_TONE -> PromptTemplates.changeTone(text, "formal academic")
            WritingAction.SHORTEN -> PromptTemplates.shorten(text)
            WritingAction.EXPAND -> PromptTemplates.expand(text)
            WritingAction.PARAPHRASE -> PromptTemplates.paraphrase(text)
            WritingAction.SIMPLIFY -> PromptTemplates.simplify(text)
            WritingAction.BULLET_POINTS -> PromptTemplates.generateBulletPoints(text)
            WritingAction.ADD_HEADINGS -> PromptTemplates.generateHeadings(text)
            WritingAction.CONCLUSION -> PromptTemplates.generateConclusion(text)
            WritingAction.INTRODUCTION -> PromptTemplates.generateIntroduction(text)
        }

        return provider.streamChat(
            messages = listOf(
                AIMessage(role = AIRole.SYSTEM, content = PromptTemplates.SYSTEM_WRITING_ASSISTANT),
                AIMessage(role = AIRole.USER, content = prompt)
            ),
            model = keyManager.getModel(),
            temperature = 0.6f,
            maxTokens = 1024
        )
    }

    // ────────────────────────────────────────────
    // SUMMARIZATION
    // ────────────────────────────────────────────

    fun streamSummarize(text: String, mode: SummarizeMode): Flow<String> {
        val prompt = when (mode) {
            SummarizeMode.QUICK -> PromptTemplates.quickSummary(text)
            SummarizeMode.BULLET -> PromptTemplates.bulletSummary(text)
            SummarizeMode.DETAILED -> PromptTemplates.detailedSummary(text)
            SummarizeMode.EXECUTIVE -> PromptTemplates.executiveSummary(text)
            SummarizeMode.KEY_TAKEAWAYS -> PromptTemplates.keyTakeaways(text)
        }
        return provider.streamChat(
            messages = listOf(
                AIMessage(role = AIRole.SYSTEM, content = PromptTemplates.SYSTEM_SUMMARIZER),
                AIMessage(role = AIRole.USER, content = prompt)
            ),
            model = keyManager.getModel(),
            temperature = 0.4f,
            maxTokens = 1024
        )
    }

    // ────────────────────────────────────────────
    // SMART TOOLS (Non-streaming)
    // ────────────────────────────────────────────

    suspend fun generateTitle(content: String): Result<String> =
        provider.complete(PromptTemplates.generateTitle(content), maxTokens = 50, temperature = 0.4f)

    suspend fun generateTags(content: String): Result<List<String>> {
        val result = provider.complete(PromptTemplates.generateTags(content), maxTokens = 80, temperature = 0.4f)
        return result.map { raw ->
            raw.split(",").map { it.trim().lowercase().replace("#", "") }.filter { it.isNotEmpty() }
        }
    }

    suspend fun extractTasks(content: String): Result<String> =
        provider.complete(PromptTemplates.extractTasks(content), maxTokens = 512, temperature = 0.3f)

    // ────────────────────────────────────────────
    // STUDY TOOLS
    // ────────────────────────────────────────────

    fun streamFlashcards(text: String, count: Int = 10): Flow<String> =
        provider.streamChat(
            messages = listOf(
                AIMessage(role = AIRole.SYSTEM, content = PromptTemplates.SYSTEM_STUDY_ASSISTANT),
                AIMessage(role = AIRole.USER, content = PromptTemplates.generateFlashcards(text, count))
            ),
            model = keyManager.getModel(),
            temperature = 0.5f,
            maxTokens = 2048
        )

    fun streamMCQ(text: String, count: Int = 5): Flow<String> =
        provider.streamChat(
            messages = listOf(
                AIMessage(role = AIRole.SYSTEM, content = PromptTemplates.SYSTEM_STUDY_ASSISTANT),
                AIMessage(role = AIRole.USER, content = PromptTemplates.generateMCQ(text, count))
            ),
            model = keyManager.getModel(),
            temperature = 0.5f,
            maxTokens = 2048
        )

    fun streamRevisionNotes(text: String): Flow<String> =
        provider.streamChat(
            messages = listOf(
                AIMessage(role = AIRole.SYSTEM, content = PromptTemplates.SYSTEM_STUDY_ASSISTANT),
                AIMessage(role = AIRole.USER, content = PromptTemplates.generateRevisionNotes(text))
            ),
            model = keyManager.getModel(),
            temperature = 0.4f,
            maxTokens = 2048
        )
}

enum class WritingAction {
    CONTINUE, REWRITE, IMPROVE_GRAMMAR, FIX_SPELLING,
    PROFESSIONAL_TONE, CASUAL_TONE, FRIENDLY_TONE, ACADEMIC_TONE,
    SHORTEN, EXPAND, PARAPHRASE, SIMPLIFY,
    BULLET_POINTS, ADD_HEADINGS, CONCLUSION, INTRODUCTION
}

enum class SummarizeMode {
    QUICK, BULLET, DETAILED, EXECUTIVE, KEY_TAKEAWAYS
}
