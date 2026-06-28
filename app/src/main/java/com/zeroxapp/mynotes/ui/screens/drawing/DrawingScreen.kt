package com.zeroxapp.mynotes.ui.screens.drawing

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeroxapp.mynotes.data.model.StrokeType
import com.zeroxapp.mynotes.ui.components.DrawingCanvas
import com.zeroxapp.mynotes.ui.components.GlassyCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawingScreen(
    noteId: String?,
    drawingPath: String?,
    viewModel: DrawingViewModel,
    onNavigateBack: () -> Unit,
    onSaveSuccess: (String) -> Unit // returns drawingPath filename saved
) {
    val context = LocalContext.current
    val strokes by viewModel.strokes.collectAsState()
    val currentTool by viewModel.currentTool.collectAsState()
    val currentColor by viewModel.currentColor.collectAsState()
    val currentWidth by viewModel.currentWidth.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    var showWidthSlider by remember { mutableStateOf(false) }

    LaunchedEffect(drawingPath) {
        viewModel.loadDrawing(drawingPath)
    }

    val colors = listOf(
        Color(0xFFFF7E36), // Orange
        Color.White,
        Color.Red,
        Color.Green,
        Color.Blue,
        Color.Yellow,
        Color.Magenta,
        Color.Cyan
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sketch Canvas", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.undo() }, enabled = viewModel.canUndo()) {
                        Icon(Icons.Default.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = { viewModel.redo() }, enabled = viewModel.canRedo()) {
                        Icon(Icons.Default.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = { viewModel.clearCanvas() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Canvas")
                    }
                    Button(
                        onClick = {
                            viewModel.saveDrawing { path ->
                                Toast.makeText(context, "Drawing saved successfully!", Toast.LENGTH_SHORT).show()
                                onSaveSuccess(path)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Text("Save")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Tool details slider (width slider)
                    if (showWidthSlider) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Width: ${currentWidth.toInt()}px", fontSize = 12.sp, modifier = Modifier.width(80.dp))
                            Slider(
                                value = currentWidth,
                                onValueChange = { viewModel.selectWidth(it) },
                                valueRange = 2f..80f,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { showWidthSlider = false }) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Brush / Tool Type Picker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.selectTool(StrokeType.PEN); showWidthSlider = false },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (currentTool == StrokeType.PEN) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Pen", tint = if (currentTool == StrokeType.PEN) MaterialTheme.colorScheme.primary else Color.Gray)
                        }

                        IconButton(
                            onClick = { viewModel.selectTool(StrokeType.PENCIL); showWidthSlider = false },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (currentTool == StrokeType.PENCIL) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
                        ) {
                            Icon(Icons.Default.Create, contentDescription = "Pencil", tint = if (currentTool == StrokeType.PENCIL) MaterialTheme.colorScheme.primary else Color.Gray)
                        }

                        IconButton(
                            onClick = { viewModel.selectTool(StrokeType.MARKER); showWidthSlider = false },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (currentTool == StrokeType.MARKER) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
                        ) {
                            Icon(Icons.Default.Brush, contentDescription = "Marker", tint = if (currentTool == StrokeType.MARKER) MaterialTheme.colorScheme.primary else Color.Gray)
                        }

                        IconButton(
                            onClick = { viewModel.selectTool(StrokeType.HIGHLIGHTER); showWidthSlider = false },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (currentTool == StrokeType.HIGHLIGHTER) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
                        ) {
                            Icon(Icons.Default.BorderColor, contentDescription = "Highlighter", tint = if (currentTool == StrokeType.HIGHLIGHTER) MaterialTheme.colorScheme.primary else Color.Gray)
                        }

                        IconButton(
                            onClick = { viewModel.selectTool(StrokeType.ERASER); showWidthSlider = false },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (currentTool == StrokeType.ERASER) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
                        ) {
                            Icon(Icons.Default.LayersClear, contentDescription = "Eraser", tint = if (currentTool == StrokeType.ERASER) MaterialTheme.colorScheme.primary else Color.Gray)
                        }

                        IconButton(onClick = { showWidthSlider = !showWidthSlider }) {
                            Icon(Icons.Default.LineWeight, contentDescription = "Stroke Width")
                        }
                    }

                    // Color palette chooser
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        colors.forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        2.dp,
                                        if (currentColor == color && currentTool != StrokeType.ERASER) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        CircleShape
                                    )
                                    .clickable {
                                        viewModel.selectColor(color)
                                        if (currentTool == StrokeType.ERASER) {
                                            viewModel.selectTool(StrokeType.PEN)
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        },
        containerColor = Color.Black // Pitch Black infinite canvas background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFF0F0F0F)) // Subtle off-black contrast for the sketch surface
        ) {
            DrawingCanvas(
                strokes = strokes,
                onStrokesChanged = { viewModel.updateStrokes(it) },
                currentColor = currentColor,
                currentWidth = currentWidth,
                currentTool = currentTool,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
