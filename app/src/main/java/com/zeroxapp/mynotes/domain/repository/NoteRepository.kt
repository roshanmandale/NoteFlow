package com.zeroxapp.mynotes.domain.repository

import com.zeroxapp.mynotes.data.model.DrawingData
import com.zeroxapp.mynotes.data.model.Note
import kotlinx.coroutines.flow.Flow
import java.io.InputStream
import java.io.OutputStream

interface NoteRepository {
    fun getNotes(): Flow<List<Note>>
    fun getRecycleNotes(): Flow<List<Note>>
    suspend fun saveNote(note: Note)
    suspend fun deleteNotePermanently(noteId: String)
    suspend fun moveNoteToRecycle(noteId: String)
    suspend fun restoreNoteFromRecycle(noteId: String)
    suspend fun emptyRecycleBin()
    suspend fun getStorageStats(): Map<String, Long>
    suspend fun saveDrawing(drawingData: DrawingData): String
    suspend fun loadDrawing(fileName: String): DrawingData?
    suspend fun exportBackup(outputStream: OutputStream): Boolean
    suspend fun restoreBackup(inputStream: InputStream): Boolean
}
