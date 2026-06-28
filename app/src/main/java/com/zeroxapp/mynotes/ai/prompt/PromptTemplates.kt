package com.zeroxapp.mynotes.ai.prompt

object PromptTemplates {

    const val SYSTEM_CHAT = """You are NoteFlow AI, a premium intelligent assistant deeply integrated into a notes application. 
You help users write better, think clearer, and organize their knowledge. 
Be concise, insightful, and direct. Use markdown formatting in your responses.
Always respond in the same language as the user's message."""

    const val SYSTEM_WRITING_ASSISTANT = """You are an expert writing assistant. 
You help improve notes, essays, and documents. 
Always return ONLY the improved text without any explanation, preamble, or metadata.
Preserve the original structure and meaning while improving the requested aspect."""

    const val SYSTEM_SUMMARIZER = """You are an expert at summarizing text clearly and concisely.
Return well-structured, informative summaries using markdown formatting.
Always respond in the same language as the source text."""

    const val SYSTEM_STUDY_ASSISTANT = """You are an expert tutor and study guide creator.
Generate high-quality educational content including flashcards, MCQs, and study notes.
Format all output using clear markdown with proper structure."""

    const val SYSTEM_RESEARCH_ASSISTANT = """You are an expert research assistant.
Provide thorough, accurate, well-structured research content with clear markdown formatting.
Cite key concepts clearly. Be factual and informative."""

    // Writing operations
    fun continueWriting(existingText: String) = """Continue writing the following text naturally, matching the author's voice and style. 
Return ONLY the new continuation text (do not repeat the existing text):

$existingText"""

    fun rewrite(text: String) = """Rewrite the following text to be clearer and more engaging while preserving the meaning:

$text"""

    fun improveGrammar(text: String) = """Fix all grammar, punctuation, and spelling errors in the following text. 
Return ONLY the corrected text:

$text"""

    fun fixSpelling(text: String) = """Fix only spelling errors in the following text. 
Do not change any other aspect. Return ONLY the corrected text:

$text"""

    fun changeTone(text: String, tone: String) = """Rewrite the following text in a $tone tone.
Return ONLY the rewritten text:

$text"""

    fun shorten(text: String) = """Shorten the following text by 40-50% while keeping all key information:

$text"""

    fun expand(text: String) = """Expand and enrich the following text with more detail, examples, and depth:

$text"""

    fun paraphrase(text: String) = """Paraphrase the following text using different words and sentence structures:

$text"""

    fun simplify(text: String) = """Simplify the following text so it is easy to understand for a general audience:

$text"""

    fun generateBulletPoints(text: String) = """Convert the following text into a clear, organized bullet point list:

$text"""

    fun generateHeadings(text: String) = """Add appropriate markdown headings and structure to organize the following text:

$text"""

    fun generateConclusion(text: String) = """Write a strong conclusion paragraph for the following text:

$text"""

    fun generateIntroduction(text: String) = """Write an engaging introduction paragraph for the following text:

$text"""

    // Summarization
    fun quickSummary(text: String) = """Provide a concise 2-3 sentence summary of the following text:

$text"""

    fun bulletSummary(text: String) = """Summarize the following text as a structured bullet point list with key points:

$text"""

    fun detailedSummary(text: String) = """Provide a comprehensive, detailed summary of the following text with all important information:

$text"""

    fun executiveSummary(text: String) = """Write an executive summary of the following text suitable for a business audience:

$text"""

    fun keyTakeaways(text: String) = """Extract the 5-7 most important key takeaways from the following text:

$text"""

    // Smart tools
    fun generateTitle(content: String) = """Generate a short, descriptive title (max 8 words) for the following note. 
Return ONLY the title, nothing else:

$content"""

    fun generateTags(content: String) = """Generate 3-6 relevant tags/keywords for the following note.
Return ONLY the tags as a comma-separated list (e.g: tag1, tag2, tag3), nothing else:

$content"""

    fun suggestFolder(content: String, existingFolders: List<String>) = """Suggest the best folder for this note from the list: ${existingFolders.joinToString(", ")}.
If none fit, suggest a new folder name.
Return ONLY the folder name, nothing else:

$content"""

    fun extractTasks(content: String) = """Extract all actionable tasks and to-dos from the following text.
Format as a markdown checklist. Return ONLY the checklist:

$content"""

    // Study tools
    fun generateFlashcards(text: String, count: Int = 10) = """Generate $count flashcards from the following content.
Format each flashcard as:
**Q:** [Question]
**A:** [Answer]

Content:
$text"""

    fun generateMCQ(text: String, count: Int = 5) = """Generate $count multiple-choice questions from the following content.
Format each question with 4 options (A, B, C, D) and mark the correct answer.

Content:
$text"""

    fun generateRevisionNotes(text: String) = """Create comprehensive revision notes from the following content.
Use clear headings, bullet points, and highlight key terms in **bold**:

$text"""

    // Smart search
    fun semanticSearch(query: String, notesSummaries: String) = """Based on the user's search query: "$query"
And these note summaries:
$notesSummaries

Return the IDs of the most relevant notes (comma-separated). Only return IDs, nothing else."""

    // AI Home suggestions
    fun generateHomeSuggestions(recentNotesTitles: List<String>, currentTime: String) = """Given these recent note titles: ${recentNotesTitles.joinToString(", ")}
And the current time: $currentTime

Suggest 4 helpful, personalized AI actions the user might want to take right now.
Format as a JSON array of objects with "label" and "prompt" fields. Return ONLY the JSON array."""
}
