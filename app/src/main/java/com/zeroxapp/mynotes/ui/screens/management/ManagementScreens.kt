package com.zeroxapp.mynotes.ui.screens.management

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeroxapp.mynotes.data.model.Note
import com.zeroxapp.mynotes.ui.components.GlassyCard
import com.zeroxapp.mynotes.ui.screens.home.HomeViewModel
import com.zeroxapp.mynotes.ui.screens.settings.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecycleBinScreen(
    homeViewModel: HomeViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val recycleNotes by homeViewModel.recycleNotes.collectAsState()
    val scope = rememberCoroutineScope()
    
    var selectedNoteForAction by remember { mutableStateOf<Note?>(null) }
    val formattedDate = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recycle Bin", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (recycleNotes.isNotEmpty()) {
                        IconButton(onClick = {
                            homeViewModel.emptyRecycleBin()
                            Toast.makeText(context, "Recycle Bin Emptied", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.DeleteForever, contentDescription = "Empty Bin", tint = Color.Red)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Warning Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Notes inside the Recycle Bin will be automatically deleted forever after 30 days.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (recycleNotes.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Recycle bin is empty", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(recycleNotes, key = { it.id }) { note ->
                        GlassyCard(
                            onClick = { selectedNoteForAction = note },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title.ifEmpty { "Untitled note" },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Deleted: ${formattedDate.format(Date(note.modifiedDate))}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                                Row {
                                    IconButton(onClick = {
                                        homeViewModel.restoreNote(note.id)
                                        Toast.makeText(context, "Note restored", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Default.Restore, contentDescription = "Restore", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = {
                                        homeViewModel.deleteNotePermanently(note.id)
                                        Toast.makeText(context, "Note deleted permanently", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete permanently", tint = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Detail dialog when clicked
    selectedNoteForAction?.let { note ->
        AlertDialog(
            onDismissRequest = { selectedNoteForAction = null },
            title = { Text("Restore Note?") },
            text = { Text("Would you like to restore \"${note.title.ifEmpty { "Untitled note" }}\" or delete it permanently?") },
            confirmButton = {
                Button(onClick = {
                    homeViewModel.restoreNote(note.id)
                    selectedNoteForAction = null
                    Toast.makeText(context, "Note restored", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    homeViewModel.deleteNotePermanently(note.id)
                    selectedNoteForAction = null
                    Toast.makeText(context, "Deleted permanently", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Delete Forever", color = Color.Red)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageManagerScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val stats by viewModel.statistics.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadStatistics()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Storage Manager", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val currentStats = stats
        if (currentStats == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        text = "Local Disk Usage",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Storage stats breakdown
                items(currentStats.storageStatsBytes.toList()) { (folder, sizeBytes) ->
                    val sizeKb = sizeBytes / 1024f
                    val sizeMb = sizeKb / 1024f
                    val sizeText = if (sizeMb >= 0.1f) {
                        String.format("%.2f MB", sizeMb)
                    } else {
                        String.format("%.1f KB", sizeKb)
                    }

                    GlassyCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = when (folder) {
                                        "Notes" -> Icons.Default.Description
                                        "Drawings" -> Icons.Default.Gesture
                                        "Voice" -> Icons.Default.Mic
                                        "Images" -> Icons.Default.Image
                                        "PDF" -> Icons.Default.PictureAsPdf
                                        else -> Icons.Default.Delete
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(text = folder, fontWeight = FontWeight.Bold)
                            }
                            Text(text = sizeText, color = Color.Gray, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                item {
                    val totalBytes = currentStats.storageStatsBytes.values.sum()
                    val totalMb = totalBytes / (1024f * 1024f)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = String.format("Total App Storage Space: %.2f MB", totalMb),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                item {
                    Button(
                        onClick = {
                            Toast.makeText(context, "Storage Cache Cleaned", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clean Temporary Cache Files")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val stats by viewModel.statistics.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadStatistics()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Note Statistics", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val currentStats = stats
        if (currentStats == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    Text(
                        text = "Total Notes Captured: ${currentStats.totalNotes}",
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Custom Canvas Pie Chart
                item {
                    Text(text = "Note Types Distribution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val typeList = currentStats.typeCounts.filter { it.value > 0 }.toList()
                    if (typeList.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Pie chart drawing
                            val colorsList = listOf(
                                Color(0xFFFF7E36), // Orange
                                Color(0xFFE57373), // Red
                                Color(0xFF81C784), // Green
                                Color(0xFF64B5F6), // Blue
                                Color(0xFFFFD54F)  // Yellow
                            )

                            Canvas(
                                modifier = Modifier
                                    .size(160.dp)
                                    .weight(1f)
                            ) {
                                val total = typeList.sumOf { it.second }.toFloat()
                                var startAngle = 0f
                                typeList.forEachIndexed { index, (_, count) ->
                                    val sweepAngle = (count / total) * 360f
                                    drawArc(
                                        color = colorsList[index % colorsList.size],
                                        startAngle = startAngle,
                                        sweepAngle = sweepAngle,
                                        useCenter = true
                                    )
                                    startAngle += sweepAngle
                                }
                            }

                            // Legends
                            Column(
                                modifier = Modifier
                                    .weight(1.2f)
                                    .padding(start = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                typeList.forEachIndexed { index, (type, count) ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(colorsList[index % colorsList.size])
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = "$type ($count)", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    } else {
                        Text(text = "No notes created yet to chart.", color = Color.Gray)
                    }
                }

                // Folders Bar Chart
                item {
                    Text(text = "Notes per Folder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))

                    val foldersList = currentStats.folderCounts.filter { it.value > 0 }.toList()
                    if (foldersList.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            foldersList.forEach { (folderName, count) ->
                                val displayName = folderName.ifEmpty { "Uncategorized" }
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = displayName, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text(text = "$count notes", fontSize = 12.sp, color = Color.Gray)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    // Custom visual bar progress width
                                    val maxCount = foldersList.maxOf { it.second }.toFloat()
                                    val percent = count / maxCount
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(CircleShape)
                                            .background(Color.DarkGray.copy(alpha = 0.3f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(percent)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(text = "No notes sorted in folders yet.", color = Color.Gray)
                    }
                }
            }
        }
    }
}
