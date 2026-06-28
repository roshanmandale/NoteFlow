package com.zeroxapp.mynotes.data.repository

import com.zeroxapp.mynotes.data.model.DrawingData
import com.zeroxapp.mynotes.data.model.Note
import com.zeroxapp.mynotes.data.storage.BackupManager
import com.zeroxapp.mynotes.data.storage.FileStorageManager
import com.zeroxapp.mynotes.domain.repository.NoteRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.InputStream
import java.io.OutputStream

class NoteRepositoryImpl(
    private val fileStorageManager: FileStorageManager,
    private val backupManager: BackupManager
) : NoteRepository {

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    private val _recycleNotes = MutableStateFlow<List<Note>>(emptyList())
    private val scope = CoroutineScope(Dispatchers.IO)

    init {
        scope.launch {
            refresh()
        }
    }

    private suspend fun refresh() {
        _notes.value = fileStorageManager.loadNotes()
        _recycleNotes.value = fileStorageManager.loadRecycleNotes()
    }

    override fun getNotes(): Flow<List<Note>> = _notes.asStateFlow()

    override fun getRecycleNotes(): Flow<List<Note>> = _recycleNotes.asStateFlow()

    override suspend fun saveNote(note: Note) {
        fileStorageManager.saveNote(note)
        refresh()
    }

    override suspend fun deleteNotePermanently(noteId: String) {
        fileStorageManager.deleteNotePermanently(noteId)
        refresh()
    }

    override suspend fun moveNoteToRecycle(noteId: String) {
        fileStorageManager.moveNoteToRecycleBin(noteId)
        refresh()
    }

    override suspend fun restoreNoteFromRecycle(noteId: String) {
        fileStorageManager.restoreNoteFromRecycleBin(noteId)
        refresh()
    }

    override suspend fun emptyRecycleBin() {
        fileStorageManager.emptyRecycleBin()
        refresh()
    }

    override suspend fun getStorageStats(): Map<String, Long> {
        return fileStorageManager.getStorageStats()
    }

    override suspend fun saveDrawing(drawingData: DrawingData): String {
        return fileStorageManager.saveDrawing(drawingData)
    }

    override suspend fun loadDrawing(fileName: String): DrawingData? {
        return fileStorageManager.loadDrawing(fileName)
    }

    override suspend fun exportBackup(outputStream: OutputStream): Boolean {
        return backupManager.createBackup(outputStream)
    }

    override suspend fun restoreBackup(inputStream: InputStream): Boolean {
        val success = backupManager.restoreBackup(inputStream)
        if (success) {
            refresh()
        }
        return success
    }
}
