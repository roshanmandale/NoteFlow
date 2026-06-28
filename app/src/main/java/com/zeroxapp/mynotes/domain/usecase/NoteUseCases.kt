package com.zeroxapp.mynotes.domain.usecase

import com.zeroxapp.mynotes.data.model.DrawingData
import com.zeroxapp.mynotes.data.model.Note
import com.zeroxapp.mynotes.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import javax.inject.Inject

class NoteUseCases @Inject constructor(
    val getNotesUseCase: GetNotesUseCase,
    val saveNoteUseCase: SaveNoteUseCase,
    val deleteNoteUseCase: DeleteNoteUseCase,
    val manageDrawingUseCase: ManageDrawingUseCase,
    val getStatisticsUseCase: GetStatisticsUseCase,
    val backupRestoreUseCase: BackupRestoreUseCase
)

class GetNotesUseCase @Inject constructor(private val repository: NoteRepository) {
    operator fun invoke(
        folderId: String? = null,
        tag: String? = null,
        isFavouriteOnly: Boolean = false,
        isLockedOnly: Boolean = false,
        isPinnedOnly: Boolean = false,
        inRecycleBin: Boolean = false,
        searchQuery: String = "",
        sortType: String = "MODIFIED", // MODIFIED, CREATED, TITLE, SIZE
        sortOrder: String = "DESC", // ASC, DESC
        pinnedFirst: Boolean = true
    ): Flow<List<Note>> {
        val rawSourceFlow = if (inRecycleBin) {
            repository.getRecycleNotes()
        } else {
            repository.getNotes()
        }

        return rawSourceFlow.map { notes ->
            var filtered = notes

            // 1. Filter by folder
            if (folderId != null) {
                filtered = filtered.filter { it.folder == folderId }
            }

            // 2. Filter by tag
            if (tag != null) {
                filtered = filtered.filter { it.tags.contains(tag) }
            }

            // 3. Filter by favourite
            if (isFavouriteOnly) {
                filtered = filtered.filter { it.isFavourite }
            }

            // 4. Filter by locked
            if (isLockedOnly) {
                filtered = filtered.filter { it.isLocked }
            }

            // 5. Filter by pinned
            if (isPinnedOnly) {
                filtered = filtered.filter { it.isPinned }
            }

            // 6. Search query
            if (searchQuery.isNotEmpty()) {
                val query = searchQuery.lowercase(Locale.ROOT).trim()
                filtered = filtered.filter { note ->
                    note.title.lowercase(Locale.ROOT).contains(query) ||
                    note.content.lowercase(Locale.ROOT).contains(query) ||
                    note.tags.any { it.lowercase(Locale.ROOT).contains(query) } ||
                    note.checklist.any { it.text.lowercase(Locale.ROOT).contains(query) } ||
                    note.imageAttachments.any { it.ocrText?.lowercase(Locale.ROOT)?.contains(query) == true } ||
                    note.audioAttachments.any { it.transcript?.lowercase(Locale.ROOT)?.contains(query) == true }
                }
            }

            // 7. Sort
            val sorted = when (sortType) {
                "TITLE" -> {
                    if (sortOrder == "ASC") filtered.sortedBy { it.title.lowercase(Locale.ROOT) }
                    else filtered.sortedByDescending { it.title.lowercase(Locale.ROOT) }
                }
                "CREATED" -> {
                    if (sortOrder == "ASC") filtered.sortedBy { it.createdDate }
                    else filtered.sortedByDescending { it.createdDate }
                }
                "SIZE" -> {
                    // Sort by content size (rough estimate of details size)
                    if (sortOrder == "ASC") filtered.sortedBy { getNoteSizeEstimate(it) }
                    else filtered.sortedByDescending { getNoteSizeEstimate(it) }
                }
                else -> { // "MODIFIED" (default)
                    if (sortOrder == "ASC") filtered.sortedBy { it.modifiedDate }
                    else filtered.sortedByDescending { it.modifiedDate }
                }
            }

            // 8. Pinned first overrides (always pinned to top automatically if not in recycle bin)
            if (!inRecycleBin) {
                val pinned = sorted.filter { it.isPinned }
                val unpinned = sorted.filter { !it.isPinned }
                pinned + unpinned
            } else {
                sorted
            }
        }
    }

    private fun getNoteSizeEstimate(note: Note): Int {
        var size = note.title.length + note.content.length
        note.checklist.forEach { size += it.text.length }
        size += note.tags.sumOf { it.length }
        size += note.audioAttachments.size * 100
        size += note.imageAttachments.size * 100
        size += note.pdfAttachments.size * 100
        return size
    }
}

class SaveNoteUseCase @Inject constructor(private val repository: NoteRepository) {
    suspend operator fun invoke(note: Note) {
        repository.saveNote(note)
    }
}

class DeleteNoteUseCase @Inject constructor(private val repository: NoteRepository) {
    suspend fun moveToRecycle(noteId: String) {
        repository.moveNoteToRecycle(noteId)
    }

    suspend fun restoreFromRecycle(noteId: String) {
        repository.restoreNoteFromRecycle(noteId)
    }

    suspend fun deletePermanently(noteId: String) {
        repository.deleteNotePermanently(noteId)
    }

    suspend fun emptyRecycleBin() {
        repository.emptyRecycleBin()
    }
}

class ManageDrawingUseCase @Inject constructor(private val repository: NoteRepository) {
    suspend fun saveDrawing(drawingData: DrawingData): String {
        return repository.saveDrawing(drawingData)
    }

    suspend fun loadDrawing(fileName: String): DrawingData? {
        return repository.loadDrawing(fileName)
    }
}

class GetStatisticsUseCase @Inject constructor(private val repository: NoteRepository) {
    suspend operator fun invoke(): NoteStatistics {
        val notes = repository.getNotes().map { list -> list }.run {
            // Emulate flow collecting inside coroutine
            var res = emptyList<Note>()
            repository.getNotes().collect { res = it }
            res
        }

        val totalNotes = notes.size
        val folderCounts = notes.groupBy { it.folder }.mapValues { it.value.size }
        
        var textNotes = 0
        var checklists = 0
        var drawings = 0
        var voiceNotes = 0
        var imageNotes = 0
        
        notes.forEach { note ->
            var isText = note.content.isNotEmpty()
            var isCheck = note.checklist.isNotEmpty()
            var isDraw = note.drawingPath != null
            var isVoice = note.audioAttachments.isNotEmpty()
            var isImg = note.imageAttachments.isNotEmpty()

            if (isCheck) checklists++
            if (isDraw) drawings++
            if (isVoice) voiceNotes++
            if (isImg) imageNotes++
            if (isText || (!isCheck && !isDraw && !isVoice && !isImg)) textNotes++
        }

        val storageStats = repository.getStorageStats()

        return NoteStatistics(
            totalNotes = totalNotes,
            folderCounts = folderCounts,
            typeCounts = mapOf(
                "Text Notes" to textNotes,
                "Checklists" to checklists,
                "Drawings" to drawings,
                "Voice Notes" to voiceNotes,
                "Image Notes" to imageNotes
            ),
            storageStatsBytes = storageStats
        )
    }
}

data class NoteStatistics(
    val totalNotes: Int,
    val folderCounts: Map<String, Int>,
    val typeCounts: Map<String, Int>,
    val storageStatsBytes: Map<String, Long>
)

class BackupRestoreUseCase @Inject constructor(private val repository: NoteRepository) {
    suspend fun exportBackup(outputStream: OutputStream): Boolean {
        return repository.exportBackup(outputStream)
    }

    suspend fun restoreBackup(inputStream: InputStream): Boolean {
        return repository.restoreBackup(inputStream)
    }
}
