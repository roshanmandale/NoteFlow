package com.zeroxapp.mynotes

import com.google.gson.Gson
import com.zeroxapp.mynotes.data.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class NoteSerializationTest {

    private val gson = Gson()

    @Test
    fun testNoteSerializationAndDeserialization() {
        val originalNote = Note(
            id = "test-uuid-1234",
            title = "Meeting Notes",
            content = "This is a rich text note content.",
            folder = "Work",
            isFavourite = true,
            isPinned = false,
            isLocked = true,
            tags = listOf("work", "meeting", "important"),
            checklist = listOf(
                ChecklistItem(id = "item-1", text = "Discuss deliverables", isChecked = true, indentation = 0),
                ChecklistItem(id = "item-2", text = "Schedule follow-up", isChecked = false, indentation = 1)
            ),
            drawingPath = "drawing_123.json",
            audioAttachments = listOf(
                AudioAttachment(id = "audio-1", fileName = "voice_recording_1.m4a", durationMs = 12000L)
            ),
            imageAttachments = listOf(
                ImageAttachment(id = "img-1", fileName = "receipt.jpg", ocrText = "Invoice Total: $50")
            ),
            pdfAttachments = listOf(
                PdfAttachment(id = "pdf-1", fileName = "report.pdf", displayName = "Project Report")
            ),
            backgroundColor = "#2C201C"
        )

        // Serialize to JSON
        val jsonString = gson.toJson(originalNote)
        assertNotNull(jsonString)

        // Deserialize back to Note
        val deserializedNote = gson.fromJson(jsonString, Note::class.java)

        // Assert all fields are equal
        assertEquals(originalNote.id, deserializedNote.id)
        assertEquals(originalNote.title, deserializedNote.title)
        assertEquals(originalNote.content, deserializedNote.content)
        assertEquals(originalNote.folder, deserializedNote.folder)
        assertEquals(originalNote.isFavourite, deserializedNote.isFavourite)
        assertEquals(originalNote.isPinned, deserializedNote.isPinned)
        assertEquals(originalNote.isLocked, deserializedNote.isLocked)
        assertEquals(originalNote.tags, deserializedNote.tags)
        
        // Checklist assertion
        assertEquals(originalNote.checklist.size, deserializedNote.checklist.size)
        assertEquals(originalNote.checklist[0].text, deserializedNote.checklist[0].text)
        assertEquals(originalNote.checklist[0].isChecked, deserializedNote.checklist[0].isChecked)
        assertEquals(originalNote.checklist[1].indentation, deserializedNote.checklist[1].indentation)

        // Attachments assertion
        assertEquals(originalNote.drawingPath, deserializedNote.drawingPath)
        assertEquals(originalNote.audioAttachments[0].durationMs, deserializedNote.audioAttachments[0].durationMs)
        assertEquals(originalNote.imageAttachments[0].ocrText, deserializedNote.imageAttachments[0].ocrText)
        assertEquals(originalNote.pdfAttachments[0].displayName, deserializedNote.pdfAttachments[0].displayName)
        
        assertEquals(originalNote.backgroundColor, deserializedNote.backgroundColor)
    }
}
