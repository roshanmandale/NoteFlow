package com.zeroxapp.mynotes.ui.screens.drawing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeroxapp.mynotes.data.model.DrawingData
import com.zeroxapp.mynotes.data.model.DrawingStroke
import com.zeroxapp.mynotes.data.model.StrokeType
import com.zeroxapp.mynotes.data.storage.FileStorageManager
import com.zeroxapp.mynotes.domain.usecase.NoteUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Stack
import javax.inject.Inject

@HiltViewModel
class DrawingViewModel @Inject constructor(
    private val noteUseCases: NoteUseCases,
    private val fileStorageManager: FileStorageManager
) : ViewModel() {

    private val _strokes = MutableStateFlow<List<DrawingStroke>>(emptyList())
    val strokes = _strokes.asStateFlow()

    private val undoStack = Stack<List<DrawingStroke>>()
    private val redoStack = Stack<List<DrawingStroke>>()

    // Tool states
    private val _currentTool = MutableStateFlow(StrokeType.PEN)
    val currentTool = _currentTool.asStateFlow()

    private val _currentColor = MutableStateFlow(Color(0xFFFF7E36)) // Default Orange
    val currentColor = _currentColor.asStateFlow()

    private val _currentWidth = MutableStateFlow(8f)
    val currentWidth = _currentWidth.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    private var drawingFileName: String? = null

    fun loadDrawing(fileName: String?) {
        if (fileName == null) {
            _strokes.value = emptyList()
            undoStack.clear()
            redoStack.clear()
            drawingFileName = null
            return
        }
        
        drawingFileName = fileName
        viewModelScope.launch {
            val drawingData = noteUseCases.manageDrawingUseCase.loadDrawing(fileName)
            if (drawingData != null) {
                _strokes.value = drawingData.strokes
                undoStack.clear()
                redoStack.clear()
            }
        }
    }

    fun updateStrokes(newStrokes: List<DrawingStroke>) {
        undoStack.push(_strokes.value)
        redoStack.clear()
        _strokes.value = newStrokes
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            redoStack.push(_strokes.value)
            _strokes.value = undoStack.pop()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            undoStack.push(_strokes.value)
            _strokes.value = redoStack.pop()
        }
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun selectTool(tool: StrokeType) {
        _currentTool.value = tool
    }

    fun selectColor(color: Color) {
        _currentColor.value = color
    }

    fun selectWidth(width: Float) {
        _currentWidth.value = width
    }

    fun clearCanvas() {
        if (_strokes.value.isNotEmpty()) {
            updateStrokes(emptyList())
        }
    }

    fun saveDrawing(onComplete: (String) -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val strokesList = _strokes.value
            val drawingData = DrawingData(strokes = strokesList)

            // Save JSON representation
            val fileName = noteUseCases.manageDrawingUseCase.saveDrawing(drawingData)
            
            // Render strokes to PNG in background for note card preview
            renderAndSavePreview(strokesList, fileName)
            
            _isSaving.value = false
            onComplete(fileName)
        }
    }

    private suspend fun renderAndSavePreview(strokes: List<DrawingStroke>, jsonFileName: String) = withContext(Dispatchers.IO) {
        if (strokes.isEmpty()) return@withContext
        
        try {
            // Determine size of the canvas needed based on points (simplistic, default to 600x800)
            val width = 600
            val height = 800
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.TRANSPARENT) // transparent background so it overlays note color

            strokes.forEach { stroke ->
                if (stroke.points.size < 2) return@forEach
                
                val path = Path().apply {
                    val first = stroke.points.first()
                    moveTo(first.x, first.y)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        lineTo(pt.x, pt.y)
                    }
                }

                val paint = Paint().apply {
                    color = stroke.color
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    isAntiAlias = true
                }

                when (stroke.type) {
                    StrokeType.PEN -> {
                        paint.strokeWidth = stroke.width
                    }
                    StrokeType.PENCIL -> {
                        paint.strokeWidth = stroke.width * 0.7f
                        paint.alpha = (0.6f * 255).toInt()
                    }
                    StrokeType.MARKER -> {
                        paint.strokeWidth = stroke.width * 1.5f
                        paint.strokeCap = Paint.Cap.SQUARE
                        paint.strokeJoin = Paint.Join.BEVEL
                    }
                    StrokeType.HIGHLIGHTER -> {
                        paint.strokeWidth = stroke.width * 2.5f
                        paint.alpha = (0.3f * 255).toInt()
                        paint.strokeCap = Paint.Cap.SQUARE
                        paint.strokeJoin = Paint.Join.BEVEL
                    }
                    else -> {}
                }

                canvas.drawPath(path, paint)
            }

            // Save PNG with same base name under Drawings directory
            val pngName = jsonFileName.replace(".json", ".png")
            val targetFile = File(fileStorageManager.getDrawingsDir(), pngName)
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            bitmap.recycle()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
