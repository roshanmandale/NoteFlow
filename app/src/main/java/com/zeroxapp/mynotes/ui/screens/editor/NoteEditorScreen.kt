package com.zeroxapp.mynotes.ui.screens.editor

import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeroxapp.mynotes.data.model.ChecklistItem
import com.zeroxapp.mynotes.data.model.Note
import com.zeroxapp.mynotes.ui.components.AudioWaveformView
import com.zeroxapp.mynotes.ui.components.GlassyCard
import com.zeroxapp.mynotes.ui.components.GlassyDialog
import com.zeroxapp.mynotes.ai.ui.writing.AIWritingPanel
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.*
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    noteId: String?,
    defaultFolder: String?,
    viewModel: NoteEditorViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDrawing: (String?, String?) -> Unit, // noteId, drawingPath
    onNavigateToImageViewer: (String, String?) -> Unit, // filePath, ocrText
    onNavigateToPdfViewer: (String) -> Unit
) {
    val context = LocalContext.current
    val note by viewModel.noteState.collectAsState()
    
    val recorderState by viewModel.recorderState.collectAsState()
    val recordingAmplitudes by viewModel.recordingAmplitudes.collectAsState()
    val recordingDuration by viewModel.recordingDuration.collectAsState()
    val isOcrProcessing by viewModel.isOcrProcessing.collectAsState()

    var textSelectionState by remember { mutableStateOf(TextFieldValue("")) }

    // Dialog flags
    var showColorPicker by remember { mutableStateOf(false) }
    var showFolderChooser by remember { mutableStateOf(false) }
    var showTagManager by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }
    var newFolderInput by remember { mutableStateOf("") }
    var showScanDocDialog by remember { mutableStateOf(false) }
    var showAIPanel by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            showScanDocDialog = true
        } else {
            Toast.makeText(context, "Camera permission is required to scan documents", Toast.LENGTH_LONG).show()
        }
    }

    // Media player for attachments
    var activeMediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeAudioPlayingFilename by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    // Initialize Note
    LaunchedEffect(noteId) {
        viewModel.loadNote(noteId, defaultFolder)
    }

    // Auto save note when leaving
    DisposableEffect(key1 = true) {
        onDispose {
            viewModel.saveNote()
            activeMediaPlayer?.release()
        }
    }

    // Launchers for media selection
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.addImageAttachment(it) }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.addPdfAttachment(it, "Attachment.pdf") }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            viewModel.startRecording()
        } else {
            Toast.makeText(context, "Microphone permission is required to record audio", Toast.LENGTH_LONG).show()
        }
    }

    fun insertMarkdown(syntax: String) {
        val currentText = textSelectionState.text
        val selection = textSelectionState.selection
        val start = selection.start
        val end = selection.end
        
        val newText = StringBuilder(currentText).apply {
            insert(end, syntax)
            insert(start, syntax)
        }.toString()
        
        val cursorOffset = start + syntax.length
        textSelectionState = TextFieldValue(
            text = newText,
            selection = androidx.compose.ui.text.TextRange(cursorOffset, cursorOffset + (end - start))
        )
        viewModel.updateContent(newText)
    }

    fun playAudio(file: File) {
        try {
            if (activeAudioPlayingFilename == file.name) {
                if (activeMediaPlayer?.isPlaying == true) {
                    activeMediaPlayer?.pause()
                } else {
                    activeMediaPlayer?.start()
                }
            } else {
                activeMediaPlayer?.release()
                activeMediaPlayer = MediaPlayer().apply {
                    setDataSource(file.absolutePath)
                    prepare()
                    start()
                    setOnCompletionListener {
                        activeAudioPlayingFilename = null
                        activeMediaPlayer = null
                    }
                }
                activeAudioPlayingFilename = file.name
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Playback error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    val activeNote = note
    if (activeNote == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val parsedCardColor = remember(activeNote.backgroundColor) {
        try {
            Color(android.graphics.Color.parseColor(activeNote.backgroundColor))
        } catch (e: Exception) {
            Color(0xFF1B1B1B)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (noteId == null) "New Note" else "Edit Note",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.saveNote()
                        onNavigateBack()
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Favourite Pin / Lock Buttons
                    IconButton(onClick = { viewModel.updateTitle(activeNote.title); viewModel.saveNote() }) {
                        Icon(Icons.Default.Save, contentDescription = "Save Note", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { viewModel.updateBackgroundColor(if (activeNote.backgroundColor == "#1B1B1B") "#2C201C" else "#1B1B1B") }) {
                        Icon(Icons.Default.Palette, contentDescription = "Note Theme")
                    }
                    IconButton(onClick = { showColorPicker = true }) {
                        Icon(Icons.Default.ColorLens, contentDescription = "Choose Colors")
                    }
                    IconButton(onClick = {
                        viewModel.updateTitle(activeNote.title)
                        viewModel.updateContent(activeNote.content)
                        viewModel.updateBackgroundColor(activeNote.backgroundColor)
                        // Toggle Lock
                        viewModel.loadNote(activeNote.id, null)
                        viewModel.updateBackgroundColor(activeNote.backgroundColor)
                        viewModel.updateFolder(activeNote.folder)
                        // Trigger Lock state
                        val locked = !activeNote.isLocked
                        viewModel.loadNote(null, null)
                        viewModel.loadNote(activeNote.id, null)
                        Toast.makeText(context, if (locked) "Note Secured" else "Note Unlocked", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            imageVector = if (activeNote.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "Lock Note"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = parsedCardColor)
            )
        },
        bottomBar = {
            // Rich Text Editing Toolbar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 8.dp,
                color = parsedCardColor
            ) {
                Column {
                    // Recording waveform display if recording
                    if (recorderState != NoteEditorViewModel.RecorderState.IDLE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AudioWaveformView(
                                amplitudes = recordingAmplitudes,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = String.format("%02d:%02d", (recordingDuration / 1000) / 60, (recordingDuration / 1000) % 60),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            IconButton(onClick = {
                                if (recorderState == NoteEditorViewModel.RecorderState.RECORDING) {
                                    viewModel.pauseRecording()
                                } else {
                                    viewModel.resumeRecording()
                                }
                            }) {
                                Icon(
                                    imageVector = if (recorderState == NoteEditorViewModel.RecorderState.RECORDING) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Pause/Resume"
                                )
                            }
                            IconButton(onClick = { viewModel.stopRecording() }) {
                                Icon(Icons.Default.Stop, contentDescription = "Stop", tint = Color.Red)
                            }
                        }
                    }

                    // Markdown Shortcut Buttons Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { insertMarkdown("**") }) {
                            Icon(Icons.Default.FormatBold, contentDescription = "Bold")
                        }
                        IconButton(onClick = { insertMarkdown("*") }) {
                            Icon(Icons.Default.FormatItalic, contentDescription = "Italic")
                        }
                        IconButton(onClick = { insertMarkdown("<u>") }) { // HTML style underline support
                            Icon(Icons.Default.FormatUnderlined, contentDescription = "Underline")
                        }
                        IconButton(onClick = { insertMarkdown("==") }) {
                            Icon(Icons.Default.BorderColor, contentDescription = "Highlight")
                        }
                        IconButton(onClick = { insertMarkdown("\n- ") }) {
                            Icon(Icons.Default.FormatListBulleted, contentDescription = "Bullet List")
                        }
                        IconButton(onClick = { viewModel.addChecklistItem() }) {
                            Icon(Icons.Outlined.Checklist, contentDescription = "Add Checklist item")
                        }
                        IconButton(onClick = {
                            scope.launch {
                                val pdfFile = viewModel.generatePdf()
                                if (pdfFile != null) {
                                    Toast.makeText(context, "PDF saved: ${pdfFile.name}", Toast.LENGTH_LONG).show()
                                    onNavigateToPdfViewer(pdfFile.name)
                                } else {
                                    Toast.makeText(context, "Failed to create PDF", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                        }
                        IconButton(onClick = { viewModel.undo() }) {
                            Icon(Icons.Default.Undo, contentDescription = "Undo")
                        }
                        IconButton(onClick = { viewModel.redo() }) {
                            Icon(Icons.Default.Redo, contentDescription = "Redo")
                        }
                    }
                }
            }
        },
        containerColor = parsedCardColor
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title Input
            item {
                TextField(
                    value = activeNote.title,
                    onValueChange = { viewModel.updateTitle(it) },
                    placeholder = { Text("Title", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.Gray) },
                    textStyle = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Quick Category Information (Folder and Tags selection)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Folder chip
                    AssistChip(
                        onClick = { showFolderChooser = true },
                        label = { Text(activeNote.folder.ifEmpty { "No Folder" }) },
                        leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Tag adder chip
                    AssistChip(
                        onClick = { showTagManager = true },
                        label = { Text("Manage Tags") },
                        leadingIcon = { Icon(Icons.Default.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Display tags
            if (activeNote.tags.isNotEmpty()) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        activeNote.tags.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .background(Color.DarkGray, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(text = "#$tag", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Main Markdown text editor
            item {
                // Keep Selection State synced with text value
                if (textSelectionState.text != activeNote.content) {
                    textSelectionState = TextFieldValue(activeNote.content)
                }

                OutlinedTextField(
                    value = textSelectionState,
                    onValueChange = {
                        textSelectionState = it
                        viewModel.updateContent(it.text)
                    },
                    placeholder = { Text("Start typing notes here...", color = Color.Gray) },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp)
                )
            }

            // Dedicated Checklist Section (if checklist items exist)
            if (activeNote.checklist.isNotEmpty()) {
                item {
                    Text(
                        text = "Checklist Items",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                items(activeNote.checklist, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (item.indentation * 20).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.isChecked,
                            onCheckedChange = { checked ->
                                viewModel.updateChecklistItem(item.id, item.text, checked, item.indentation)
                            }
                        )
                        TextField(
                            value = item.text,
                            onValueChange = { text ->
                                viewModel.updateChecklistItem(item.id, text, item.isChecked, item.indentation)
                            },
                            placeholder = { Text("Checklist Item", color = Color.Gray) },
                            modifier = Modifier.weight(1f),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )
                        // Indent controls
                        IconButton(onClick = {
                            if (item.indentation > 0) {
                                viewModel.updateChecklistItem(item.id, item.text, item.isChecked, item.indentation - 1)
                            }
                        }) {
                            Icon(Icons.Default.FormatIndentDecrease, contentDescription = "Decrease Indent", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = {
                            if (item.indentation < 3) {
                                viewModel.updateChecklistItem(item.id, item.text, item.isChecked, item.indentation + 1)
                            }
                        }) {
                            Icon(Icons.Default.FormatIndentIncrease, contentDescription = "Increase Indent", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { viewModel.removeChecklistItem(item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Drawings attachment display
            if (activeNote.drawingPath != null) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Sketch drawing:",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        
                        // Glassy card loading preview PNG
                        val pngFile = File(viewModel.fileStorageManager.getDrawingsDir(), activeNote.drawingPath!!.replace(".json", ".png"))
                        
                        GlassyCard(
                            onClick = { onNavigateToDrawing(activeNote.id, activeNote.drawingPath) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (pngFile.exists()) {
                                    Text("📝 Tap to open or edit handwriting canvas", color = MaterialTheme.colorScheme.primary)
                                } else {
                                    Text("🎨 Open Drawing Canvas", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            // Image attachments display
            if (activeNote.imageAttachments.isNotEmpty()) {
                item {
                    Text(text = "Captured Images", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(activeNote.imageAttachments, key = { it.id }) { img ->
                    val file = File(viewModel.fileStorageManager.getImagesDir(), img.fileName)
                    GlassyCard(
                        onClick = { onNavigateToImageViewer(file.absolutePath, img.ocrText) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = img.fileName.take(24) + "...", fontWeight = FontWeight.Bold)
                                    if (img.ocrText != null) {
                                        Text(text = "OCR Text extracted", fontSize = 11.sp, color = Color.Green)
                                    } else if (isOcrProcessing) {
                                        Text(text = "OCR processing...", fontSize = 11.sp, color = Color.Yellow)
                                    }
                                }
                            }
                            IconButton(onClick = { viewModel.removeImageAttachment(img) }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove")
                            }
                        }
                    }
                }
            }

            // Audio attachments display
            if (activeNote.audioAttachments.isNotEmpty()) {
                item {
                    Text(text = "Voice Recordings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(activeNote.audioAttachments, key = { it.id }) { audio ->
                    val file = File(viewModel.fileStorageManager.getVoiceDir(), audio.fileName)
                    val playing = activeAudioPlayingFilename == audio.fileName
                    
                    GlassyCard(
                        onClick = { playAudio(file) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (playing) Icons.Default.VolumeUp else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = "Voice Note (${audio.durationMs / 1000}s)", fontWeight = FontWeight.Bold)
                                    Text(text = audio.fileName.take(20) + "...", fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                            IconButton(onClick = { viewModel.removeAudioAttachment(audio) }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove")
                            }
                        }
                    }
                }
            }

            // PDF attachments display
            if (activeNote.pdfAttachments.isNotEmpty()) {
                item {
                    Text(text = "PDF Attachments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(activeNote.pdfAttachments, key = { it.id }) { pdf ->
                    val file = File(viewModel.fileStorageManager.getPdfDir(), pdf.fileName)
                    GlassyCard(
                        onClick = { onNavigateToPdfViewer(file.name) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.Red)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = pdf.displayName, fontWeight = FontWeight.Bold)
                                    Text(text = pdf.fileName, fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                            IconButton(onClick = { viewModel.removePdfAttachment(pdf) }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove")
                            }
                        }
                    }
                }
            }

            // Import Media Row Options
            item {
                Divider(color = Color.DarkGray, thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { galleryLauncher.launch("image/*") }) {
                        Icon(Icons.Default.Photo, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Photo")
                    }
                    TextButton(onClick = {
                        val hasCameraPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.CAMERA
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        
                        if (hasCameraPermission) {
                            showScanDocDialog = true
                        } else {
                            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                        }
                    }) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan Doc")
                    }
                    TextButton(onClick = { pdfLauncher.launch(arrayOf("application/pdf")) }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add PDF")
                    }
                    TextButton(onClick = {
                        if (recorderState == NoteEditorViewModel.RecorderState.IDLE) {
                            val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                                context,
                                android.Manifest.permission.RECORD_AUDIO
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            
                            if (hasPermission) {
                                viewModel.startRecording()
                            } else {
                                recordAudioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                            }
                        } else {
                            viewModel.stopRecording()
                        }
                    }) {
                        Icon(Icons.Default.Mic, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (recorderState == NoteEditorViewModel.RecorderState.IDLE) "Record Audio" else "Recording...")
                    }
                    TextButton(onClick = { onNavigateToDrawing(activeNote.id, activeNote.drawingPath) }) {
                        Icon(Icons.Default.Gesture, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sketch")
                    }
                }
            }
        }  // end LazyColumn

        // ── AI Floating Action Button ─────────────────────────────
        FloatingActionButton(
            onClick = { showAIPanel = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 72.dp)
                .navigationBarsPadding(),
            containerColor = Color(0xFFFF7E36),
            contentColor = Color.White,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "NoteFlow AI",
                modifier = Modifier.size(22.dp)
            )
        }

        }  // end Box
    }  // end Scaffold

    // ── AI Writing Panel ─────────────────────────────────────────
    AIWritingPanel(
        visible = showAIPanel,
        selectedText = textSelectionState.selection.let { sel ->
            if (!sel.collapsed) textSelectionState.text.substring(
                sel.start.coerceAtMost(textSelectionState.text.length),
                sel.end.coerceAtMost(textSelectionState.text.length)
            ) else ""
        },
        fullNoteText = activeNote.content,
        onDismiss = { showAIPanel = false },
        onAcceptResult = { result ->
            viewModel.updateContent(result)
            textSelectionState = TextFieldValue(result)
        },
        onOpenFullChat = {}
    )

    // Background color chooser dialog
    if (showColorPicker) {
        val colors = listOf(
            "#1B1B1B" to "Default Dark",
            "#2D1B1B" to "Warm Red",
            "#1B2D1B" to "Forest Green",
            "#1B1B2D" to "Slate Blue",
            "#2D2D1B" to "Dark Olive",
            "#2C201C" to "Deep Terracotta"
        )
        GlassyDialog(
            onDismissRequest = { showColorPicker = false },
            title = "Choose Note Color"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                colors.forEach { (hex, name) ->
                    val color = Color(android.graphics.Color.parseColor(hex))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                2.dp,
                                if (activeNote.backgroundColor == hex) MaterialTheme.colorScheme.primary else Color.Gray,
                                CircleShape
                            )
                            .clickable {
                                viewModel.updateBackgroundColor(hex)
                                showColorPicker = false
                            }
                    )
                }
            }
        }
    }

    // Folder Chooser Dialog
    if (showFolderChooser) {
        GlassyDialog(
            onDismissRequest = { showFolderChooser = false },
            title = "Select Folder"
        ) {
            val foldersList = listOf("Personal", "Work", "Ideas", "Recipes", "Travel")
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Custom folder input
                OutlinedTextField(
                    value = newFolderInput,
                    onValueChange = { newFolderInput = it },
                    placeholder = { Text("Create new folder...") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (newFolderInput.isNotEmpty()) {
                            viewModel.updateFolder(newFolderInput)
                            newFolderInput = ""
                            showFolderChooser = false
                        }
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Add")
                }

                Divider(color = Color.Gray, modifier = Modifier.padding(vertical = 8.dp))

                foldersList.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.updateFolder(folder)
                                showFolderChooser = false
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = folder, fontWeight = FontWeight.Medium)
                        if (activeNote.folder == folder) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    // Tag manager dialog
    if (showTagManager) {
        GlassyDialog(
            onDismissRequest = { showTagManager = false },
            title = "Manage Tags"
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newTagInput,
                    onValueChange = { newTagInput = it },
                    placeholder = { Text("Add new tag...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (newTagInput.isNotEmpty()) {
                            viewModel.addTag(newTagInput)
                            newTagInput = ""
                        }
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Add tag")
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(text = "Active Tags:", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeNote.tags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .background(Color.DarkGray, RoundedCornerShape(12.dp))
                                .clickable { viewModel.removeTag(tag) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "#$tag", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color.LightGray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScanDocDialog) {
        ScanDocDialog(
            onDismissRequest = { showScanDocDialog = false },
            onImageCaptured = { uri ->
                showScanDocDialog = false
                viewModel.addImageAttachment(uri)
            }
        )
    }
}

@Composable
fun ScanDocDialog(
    onDismissRequest: () -> Unit,
    onImageCaptured: (Uri) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    val preview = remember { Preview.Builder().build() }
    val previewView = remember { PreviewView(context) }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    LaunchedEffect(Unit) {
        val cameraProvider = cameraProviderFuture.get()
        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageCapture
            )
            preview.setSurfaceProvider(previewView.surfaceProvider)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Camera Preview View
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Pulsing Laser scan line
            val infiniteTransition = rememberInfiniteTransition(label = "scan_laser")
            val laserY by infiniteTransition.animateFloat(
                initialValue = 0.1f,
                targetValue = 0.9f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2500, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "laser_pos"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(laserY)
            ) {
                Spacer(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFFFF7E36), // Glowing primary laser orange
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            // Screen Frame / OCR Scan Guidelines overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .border(2.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            )

            // Top Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Scanner", tint = Color.White)
                }
                Text(
                    text = "ALIGN DOCUMENT",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.width(48.dp)) // balancing placeholder
            }

            // Capture Trigger Button
            IconButton(
                onClick = {
                    val file = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()

                    imageCapture.takePicture(
                        outputOptions,
                        cameraExecutor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                val uri = Uri.fromFile(file)
                                // Dispatch back to UI thread
                                (context as? android.app.Activity)?.runOnUiThread {
                                    onImageCaptured(uri)
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                exception.printStackTrace()
                            }
                        }
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp)
                    .size(80.dp)
                    .background(Color.White, CircleShape)
                    .border(4.dp, Color.DarkGray, CircleShape)
            ) {
                Icon(Icons.Default.Camera, contentDescription = "Capture Document", tint = Color.Black, modifier = Modifier.size(36.dp))
            }
        }
    }
}
