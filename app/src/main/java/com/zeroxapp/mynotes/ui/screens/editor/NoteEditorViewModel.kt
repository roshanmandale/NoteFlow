package com.zeroxapp.mynotes.ui.screens.editor

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.media.MediaRecorder
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.zeroxapp.mynotes.data.model.*
import com.zeroxapp.mynotes.data.storage.FileStorageManager
import com.zeroxapp.mynotes.domain.usecase.NoteUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Stack
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class NoteEditorViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val noteUseCases: NoteUseCases,
    val fileStorageManager: FileStorageManager
) : ViewModel() {

    private val _noteState = MutableStateFlow<Note?>(null)
    val noteState = _noteState.asStateFlow()

    // Undo / Redo Stacks for Text Content
    private val undoStack = Stack<String>()
    private val redoStack = Stack<String>()
    private var isUndoRedoAction = false

    // Voice Recorder States
    enum class RecorderState { IDLE, RECORDING, PAUSED }
    private val _recorderState = MutableStateFlow(RecorderState.IDLE)
    val recorderState = _recorderState.asStateFlow()

    private val _recordingAmplitudes = MutableStateFlow<List<Float>>(emptyList())
    val recordingAmplitudes = _recordingAmplitudes.asStateFlow()

    private val _recordingDuration = MutableStateFlow(0L)
    val recordingDuration = _recordingDuration.asStateFlow()

    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingStartTime = 0L
    private var accumulatedDuration = 0L
    private var recorderJob: Job? = null

    // OCR State
    private val _isOcrProcessing = MutableStateFlow(false)
    val isOcrProcessing = _isOcrProcessing.asStateFlow()

    fun loadNote(noteId: String?, defaultFolder: String?) {
        viewModelScope.launch {
            if (noteId == null) {
                // Initialize new note
                _noteState.value = Note(
                    id = UUID.randomUUID().toString(),
                    folder = defaultFolder ?: "",
                    createdDate = System.currentTimeMillis(),
                    modifiedDate = System.currentTimeMillis()
                )
                undoStack.clear()
                redoStack.clear()
            } else {
                // Load existing note
                noteUseCases.getNotesUseCase().collect { notes ->
                    val note = notes.firstOrNull { it.id == noteId }
                    if (note != null) {
                        _noteState.value = note
                    }
                }
            }
        }
    }

    // --- Content modifications with Undo/Redo ---

    fun updateTitle(title: String) {
        val current = _noteState.value ?: return
        _noteState.value = current.copy(title = title)
    }

    fun updateContent(content: String) {
        val current = _noteState.value ?: return
        if (current.content == content) return
        
        if (!isUndoRedoAction) {
            undoStack.push(current.content)
            redoStack.clear()
        }
        _noteState.value = current.copy(content = content)
    }

    fun undo() {
        val current = _noteState.value ?: return
        if (undoStack.isNotEmpty()) {
            isUndoRedoAction = true
            redoStack.push(current.content)
            val previousContent = undoStack.pop()
            _noteState.value = current.copy(content = previousContent)
            isUndoRedoAction = false
        }
    }

    fun redo() {
        val current = _noteState.value ?: return
        if (redoStack.isNotEmpty()) {
            isUndoRedoAction = true
            undoStack.push(current.content)
            val nextContent = redoStack.pop()
            _noteState.value = current.copy(content = nextContent)
            isUndoRedoAction = false
        }
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    // --- Background theme ---

    fun updateBackgroundColor(colorHex: String) {
        val current = _noteState.value ?: return
        _noteState.value = current.copy(backgroundColor = colorHex)
    }

    // --- Folders & Tags ---

    fun updateFolder(folderName: String) {
        val current = _noteState.value ?: return
        _noteState.value = current.copy(folder = folderName)
    }

    fun addTag(tag: String) {
        val current = _noteState.value ?: return
        if (tag.isNotEmpty() && !current.tags.contains(tag)) {
            _noteState.value = current.copy(tags = current.tags + tag)
        }
    }

    fun removeTag(tag: String) {
        val current = _noteState.value ?: return
        _noteState.value = current.copy(tags = current.tags - tag)
    }

    // --- Checklist items ---

    fun addChecklistItem() {
        val current = _noteState.value ?: return
        val newItem = ChecklistItem(
            id = UUID.randomUUID().toString(),
            order = current.checklist.size
        )
        _noteState.value = current.copy(checklist = current.checklist + newItem)
    }

    fun updateChecklistItem(itemId: String, text: String, checked: Boolean, indent: Int) {
        val current = _noteState.value ?: return
        val updatedList = current.checklist.map { item ->
            if (item.id == itemId) {
                item.copy(text = text, isChecked = checked, indentation = indent)
            } else {
                item
            }
        }
        _noteState.value = current.copy(checklist = updatedList)
    }

    fun removeChecklistItem(itemId: String) {
        val current = _noteState.value ?: return
        _noteState.value = current.copy(checklist = current.checklist.filterNot { it.id == itemId })
    }

    // --- Media and attachments ---

    fun addDrawingAttachment(fileName: String) {
        val current = _noteState.value ?: return
        _noteState.value = current.copy(drawingPath = fileName)
    }

    fun addPdfAttachment(uri: Uri, displayName: String) {
        viewModelScope.launch {
            val current = _noteState.value ?: return@launch
            val fileName = "pdf_${UUID.randomUUID()}.pdf"
            val targetFile = File(fileStorageManager.getPdfDir(), fileName)
            
            withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            val attachment = PdfAttachment(fileName = fileName, displayName = displayName)
            _noteState.value = current.copy(pdfAttachments = current.pdfAttachments + attachment)
        }
    }

    fun removePdfAttachment(pdf: PdfAttachment) {
        val current = _noteState.value ?: return
        File(fileStorageManager.getPdfDir(), pdf.fileName).delete()
        _noteState.value = current.copy(pdfAttachments = current.pdfAttachments - pdf)
    }

    fun addImageAttachment(uri: Uri) {
        viewModelScope.launch {
            val current = _noteState.value ?: return@launch
            val fileName = "image_${UUID.randomUUID()}.jpg"
            val targetFile = File(fileStorageManager.getImagesDir(), fileName)

            withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }

            val attachment = ImageAttachment(fileName = fileName)
            _noteState.value = current.copy(imageAttachments = current.imageAttachments + attachment)
            
            // Run OCR in background
            performOcrForImage(attachment, targetFile)
        }
    }

    fun removeImageAttachment(image: ImageAttachment) {
        val current = _noteState.value ?: return
        File(fileStorageManager.getImagesDir(), image.fileName).delete()
        _noteState.value = current.copy(imageAttachments = current.imageAttachments - image)
    }

    // --- Voice Recording Logic ---

    fun startRecording() {
        if (_recorderState.value != RecorderState.IDLE) return
        val filename = "voice_${UUID.randomUUID()}.m4a"
        val file = File(fileStorageManager.getVoiceDir(), filename)
        recordingFile = file

        mediaRecorder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }

        recordingStartTime = System.currentTimeMillis()
        accumulatedDuration = 0L
        _recorderState.value = RecorderState.RECORDING
        _recordingAmplitudes.value = emptyList()

        startRecorderMetricsJob()
    }

    fun pauseRecording() {
        if (_recorderState.value != RecorderState.RECORDING) return
        try {
            mediaRecorder?.pause()
            accumulatedDuration += System.currentTimeMillis() - recordingStartTime
            _recorderState.value = RecorderState.PAUSED
            recorderJob?.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun resumeRecording() {
        if (_recorderState.value != RecorderState.PAUSED) return
        try {
            mediaRecorder?.resume()
            recordingStartTime = System.currentTimeMillis()
            _recorderState.value = RecorderState.RECORDING
            startRecorderMetricsJob()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopRecording() {
        if (_recorderState.value == RecorderState.IDLE) return
        try {
            recorderJob?.cancel()
            mediaRecorder?.apply {
                stop()
                release()
            }
            val duration = if (_recorderState.value == RecorderState.RECORDING) {
                accumulatedDuration + (System.currentTimeMillis() - recordingStartTime)
            } else {
                accumulatedDuration
            }

            val file = recordingFile
            val note = _noteState.value
            if (file != null && note != null && file.exists()) {
                val attachment = AudioAttachment(
                    fileName = file.name,
                    durationMs = duration
                )
                _noteState.value = note.copy(audioAttachments = note.audioAttachments + attachment)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            mediaRecorder = null
            recordingFile = null
            _recorderState.value = RecorderState.IDLE
            _recordingAmplitudes.value = emptyList()
            _recordingDuration.value = 0L
        }
    }

    private fun startRecorderMetricsJob() {
        recorderJob?.cancel()
        recorderJob = viewModelScope.launch {
            while (true) {
                delay(100)
                // Capture amplitude (normalize from 0-32767 to 0.0-1.0)
                val amp = (mediaRecorder?.maxAmplitude ?: 0) / 32767f
                _recordingAmplitudes.value = _recordingAmplitudes.value + amp
                
                val currentDur = if (_recorderState.value == RecorderState.RECORDING) {
                    accumulatedDuration + (System.currentTimeMillis() - recordingStartTime)
                } else {
                    accumulatedDuration
                }
                _recordingDuration.value = currentDur
            }
        }
    }

    fun removeAudioAttachment(audio: AudioAttachment) {
        val current = _noteState.value ?: return
        File(fileStorageManager.getVoiceDir(), audio.fileName).delete()
        _noteState.value = current.copy(audioAttachments = current.audioAttachments - audio)
    }

    // --- OCR Extraction using ML Kit ---

    private fun performOcrForImage(attachment: ImageAttachment, file: File) {
        viewModelScope.launch {
            _isOcrProcessing.value = true
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    BitmapFactory.decodeFile(file.absolutePath)
                }
                if (bitmap == null) return@launch
                
                val image = InputImage.fromBitmap(bitmap, 0)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        val text = visionText.text
                        if (text.isNotEmpty()) {
                            // Update ocrText inside note State
                            val currentNote = _noteState.value
                            if (currentNote != null) {
                                val updatedImages = currentNote.imageAttachments.map { img ->
                                    if (img.id == attachment.id) img.copy(ocrText = text) else img
                                }
                                _noteState.value = currentNote.copy(imageAttachments = updatedImages)
                                saveNote() // Save note immediately with OCR text
                            }
                        }
                    }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isOcrProcessing.value = false
            }
        }
    }

    // --- Save note to Storage ---

    fun saveNote() {
        val current = _noteState.value ?: return
        // Do not save completely empty notes
        if (current.title.isEmpty() && current.content.isEmpty() && current.checklist.isEmpty() && current.drawingPath == null && current.imageAttachments.isEmpty() && current.audioAttachments.isEmpty()) {
            return
        }
        viewModelScope.launch {
            noteUseCases.saveNoteUseCase(current)
        }
    }

    // --- PDF Generator ---

    suspend fun generatePdf(): File? = withContext(Dispatchers.IO) {
        val current = _noteState.value ?: return@withContext null
        try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 Size
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas
            
            val paint = Paint().apply {
                color = AndroidColor.BLACK
                textSize = 14f
                isAntiAlias = true
            }

            val titlePaint = Paint().apply {
                color = AndroidColor.BLACK
                textSize = 22f
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                isAntiAlias = true
            }

            var y = 60f
            // Title
            canvas.drawText(current.title.ifEmpty { "Untitled" }, 50f, y, titlePaint)
            y += 40f

            // Content text
            val contentLines = current.content.split("\n")
            for (line in contentLines) {
                if (y > 800f) break // simplicity: single page A4 layout, or create multiple pages
                canvas.drawText(line, 50f, y, paint)
                y += 20f
            }

            // Checklists
            if (current.checklist.isNotEmpty()) {
                y += 20f
                canvas.drawText("Checklist:", 50f, y, titlePaint.apply { textSize = 16f })
                y += 25f
                for (item in current.checklist) {
                    if (y > 800f) break
                    val prefix = if (item.isChecked) "[x] " else "[ ] "
                    val indent = "    ".repeat(item.indentation)
                    canvas.drawText("$indent$prefix${item.text}", 50f, y, paint)
                    y += 20f
                }
            }

            pdfDocument.finishPage(page)
            
            val fileName = "${current.title.ifEmpty { "Note" }}_${current.id}.pdf"
            val file = File(fileStorageManager.getPdfDir(), fileName)
            FileOutputStream(file).use { outputStream ->
                pdfDocument.writeTo(outputStream)
            }
            pdfDocument.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
