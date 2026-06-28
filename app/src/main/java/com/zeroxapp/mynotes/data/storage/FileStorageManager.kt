package com.zeroxapp.mynotes.data.storage

import android.content.Context
import com.google.gson.Gson
import com.zeroxapp.mynotes.data.model.DrawingData
import com.zeroxapp.mynotes.data.model.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.util.UUID

class FileStorageManager(private val context: Context) {

    private val gson = Gson()

    // Subdirectories
    private val notesDir = File(context.filesDir, "Notes").apply { mkdirs() }
    private val drawingsDir = File(context.filesDir, "Drawings").apply { mkdirs() }
    private val voiceDir = File(context.filesDir, "Voice").apply { mkdirs() }
    private val imagesDir = File(context.filesDir, "Images").apply { mkdirs() }
    private val pdfDir = File(context.filesDir, "PDF").apply { mkdirs() }
    private val recycleBinDir = File(context.filesDir, "RecycleBin").apply { mkdirs() }
    private val backupsDir = File(context.filesDir, "Backups").apply { mkdirs() }

    init {
        // Run auto-cleanup in background when initialized
        autoDeleteOldRecycleBinNotes()
    }

    fun getNotesDir(): File = notesDir
    fun getDrawingsDir(): File = drawingsDir
    fun getVoiceDir(): File = voiceDir
    fun getImagesDir(): File = imagesDir
    fun getPdfDir(): File = pdfDir
    fun getRecycleBinDir(): File = recycleBinDir
    fun getBackupsDir(): File = backupsDir

    // --- Notes CRUD operations ---

    suspend fun saveNote(note: Note): File = withContext(Dispatchers.IO) {
        // Sanitize title to make it a safe file name
        var sanitizedTitle = sanitizeFileName(note.title)
        if (sanitizedTitle.isEmpty()) {
            sanitizedTitle = "Untitled"
        }

        // Find if this note already has a file on disk (matching by reading files, or matching by note.id)
        val existingFile = findNoteFileById(note.id, notesDir)
        
        // If file exists and title is unchanged, overwrite it.
        // If title changed, we should delete the old file and create a new one.
        var targetFile = File(notesDir, "$sanitizedTitle.json")
        
        if (existingFile != null) {
            if (existingFile.name != targetFile.name) {
                existingFile.delete()
            }
        }

        // Handle file name collisions (e.g. if another note has the same title)
        var counter = 1
        while (targetFile.exists() && existingFile?.name != targetFile.name) {
            targetFile = File(notesDir, "${sanitizedTitle}_$counter.json")
            counter++
        }

        val noteToSave = note.copy(modifiedDate = System.currentTimeMillis())
        FileWriter(targetFile).use { writer ->
            gson.toJson(noteToSave, writer)
        }
        
        targetFile
    }

    suspend fun loadNotes(): List<Note> = withContext(Dispatchers.IO) {
        notesDir.listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    FileReader(file).use { reader ->
                        gson.fromJson(reader, Note::class.java)
                    }
                } catch (e: Exception) {
                    file.delete() // delete corrupted files
                    null
                }
            } ?: emptyList()
    }

    suspend fun loadRecycleNotes(): List<Note> = withContext(Dispatchers.IO) {
        recycleBinDir.listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    FileReader(file).use { reader ->
                        gson.fromJson(reader, Note::class.java)
                    }
                } catch (e: Exception) {
                    file.delete()
                    null
                }
            } ?: emptyList()
    }

    suspend fun moveNoteToRecycleBin(noteId: String): Boolean = withContext(Dispatchers.IO) {
        val noteFile = findNoteFileById(noteId, notesDir) ?: return@withContext false
        val targetFile = File(recycleBinDir, noteFile.name)
        // Overwrite if it exists in recycle bin
        if (targetFile.exists()) {
            targetFile.delete()
        }
        val success = noteFile.renameTo(targetFile)
        if (success) {
            // Update modified timestamp inside file to track 30 days recycle age
            try {
                val note = FileReader(targetFile).use { gson.fromJson(it, Note::class.java) }
                val updatedNote = note.copy(modifiedDate = System.currentTimeMillis())
                FileWriter(targetFile).use { gson.toJson(updatedNote, it) }
            } catch (e: Exception) {
                // ignore
            }
        }
        success
    }

    suspend fun restoreNoteFromRecycleBin(noteId: String): Boolean = withContext(Dispatchers.IO) {
        val noteFile = findNoteFileById(noteId, recycleBinDir) ?: return@withContext false
        var targetFile = File(notesDir, noteFile.name)
        
        // Handle collisions in active notes folder upon restore
        var counter = 1
        val baseName = noteFile.nameWithoutExtension
        while (targetFile.exists()) {
            targetFile = File(notesDir, "${baseName}_$counter.json")
            counter++
        }
        
        val success = noteFile.renameTo(targetFile)
        if (success) {
            // Update modified timestamp inside file
            try {
                val note = FileReader(targetFile).use { gson.fromJson(it, Note::class.java) }
                val updatedNote = note.copy(modifiedDate = System.currentTimeMillis())
                FileWriter(targetFile).use { gson.toJson(updatedNote, it) }
            } catch (e: Exception) {
                // ignore
            }
        }
        success
    }

    suspend fun deleteNotePermanently(noteId: String): Boolean = withContext(Dispatchers.IO) {
        // Delete the JSON file from notes or recycle bin
        val fileInNotes = findNoteFileById(noteId, notesDir)
        val fileInRecycle = findNoteFileById(noteId, recycleBinDir)
        
        val fileToDelete = fileInNotes ?: fileInRecycle ?: return@withContext false
        
        // Delete attached media files if they are not shared (for simplicity, we delete them directly here)
        try {
            val note = FileReader(fileToDelete).use { gson.fromJson(it, Note::class.java) }
            note.drawingPath?.let { File(drawingsDir, it).delete() }
            note.audioAttachments.forEach { File(voiceDir, it.fileName).delete() }
            note.imageAttachments.forEach { File(imagesDir, it.fileName).delete() }
            note.pdfAttachments.forEach { File(pdfDir, it.fileName).delete() }
        } catch (e: Exception) {
            // ignore parsing error, just delete the main JSON
        }
        
        fileToDelete.delete()
    }

    suspend fun emptyRecycleBin() = withContext(Dispatchers.IO) {
        val notes = loadRecycleNotes()
        notes.forEach { note ->
            deleteNotePermanently(note.id)
        }
    }

    // --- Drawings CRUD ---

    suspend fun saveDrawing(drawingData: DrawingData): String = withContext(Dispatchers.IO) {
        val fileName = "drawing_${UUID.randomUUID()}.json"
        val file = File(drawingsDir, fileName)
        FileWriter(file).use { writer ->
            gson.toJson(drawingData, writer)
        }
        fileName
    }

    suspend fun loadDrawing(fileName: String): DrawingData? = withContext(Dispatchers.IO) {
        val file = File(drawingsDir, fileName)
        if (!file.exists()) return@withContext null
        try {
            FileReader(file).use { reader ->
                gson.fromJson(reader, DrawingData::class.java)
            }
        } catch (e: Exception) {
            null
        }
    }

    // --- Helper functions ---

    private fun findNoteFileById(noteId: String, directory: File): File? {
        return directory.listFiles()
            ?.filter { it.extension == "json" }
            ?.firstOrNull { file ->
                try {
                    FileReader(file).use { reader ->
                        val note = gson.fromJson(reader, Note::class.java)
                        note.id == noteId
                    }
                } catch (e: Exception) {
                    false
                }
            }
    }

    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .take(60) // Keep file name reasonably short
    }

    private fun autoDeleteOldRecycleBinNotes() {
        val thirtyDaysMs = 30L * 24 * 60 * 60 * 1000
        val now = System.currentTimeMillis()
        
        recycleBinDir.listFiles()
            ?.filter { it.extension == "json" }
            ?.forEach { file ->
                try {
                    val note = FileReader(file).use { gson.fromJson(it, Note::class.java) }
                    if (now - note.modifiedDate > thirtyDaysMs) {
                        // Delete permanently
                        file.delete()
                        note.drawingPath?.let { File(drawingsDir, it).delete() }
                        note.audioAttachments.forEach { File(voiceDir, it.fileName).delete() }
                        note.imageAttachments.forEach { File(imagesDir, it.fileName).delete() }
                        note.pdfAttachments.forEach { File(pdfDir, it.fileName).delete() }
                    }
                } catch (e: Exception) {
                    file.delete()
                }
            }
    }

    // Storage Statistics
    suspend fun getStorageStats(): Map<String, Long> = withContext(Dispatchers.IO) {
        mapOf(
            "Notes" to getFolderSize(notesDir),
            "Drawings" to getFolderSize(drawingsDir),
            "Voice" to getFolderSize(voiceDir),
            "Images" to getFolderSize(imagesDir),
            "PDF" to getFolderSize(pdfDir),
            "RecycleBin" to getFolderSize(recycleBinDir)
        )
    }

    private fun getFolderSize(dir: File): Long {
        var size: Long = 0
        dir.listFiles()?.forEach { file ->
            size += if (file.isDirectory) getFolderSize(file) else file.length()
        }
        return size
    }
}
