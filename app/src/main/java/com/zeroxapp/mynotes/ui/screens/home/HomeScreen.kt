package com.zeroxapp.mynotes.ui.screens.home

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.draw.scale
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import com.zeroxapp.mynotes.ai.ui.home.AIHomeCard
import com.zeroxapp.mynotes.data.model.Note
import com.zeroxapp.mynotes.ui.components.ExpandableFAB
import com.zeroxapp.mynotes.ui.components.GlassyCard
import com.zeroxapp.mynotes.ui.components.GlassyDialog
import com.zeroxapp.mynotes.ui.components.MiniFabItem
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToCreateNote: (String?, String?) -> Unit, // noteId, folder
    onNavigateToDrawing: (String?, String?) -> Unit, // noteId, drawingPath
    onNavigateToSettings: () -> Unit,
    onNavigateToRecycleBin: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    onNavigateToStorageManager: () -> Unit,
    onNavigateToAIChat: (String?) -> Unit = {},
    onNavigateToAISettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val notes by viewModel.notes.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val tags by viewModel.tags.collectAsState()
    
    val selectedFolder by viewModel.selectedFolder.collectAsState()
    val selectedTag by viewModel.selectedTag.collectAsState()
    val isFavouriteOnly by viewModel.isFavouriteOnly.collectAsState()
    val isLockedOnly by viewModel.isLockedOnly.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    val sortType by viewModel.sortType.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val pinnedFirst by viewModel.pinnedFirst.collectAsState()
    val gridColumns by viewModel.gridColumns.collectAsState()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var showSortMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var longClickedNote by remember { mutableStateOf<Note?>(null) }
    
    val listState = rememberLazyStaggeredGridState()
    
    val maxHeaderHeight = 270.dp
    val minHeaderHeight = 100.dp
    val scrollRangePx = with(LocalDensity.current) { (maxHeaderHeight - minHeaderHeight).toPx() }
    
    val scrollOffset = remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                -scrollRangePx
            } else {
                -listState.firstVisibleItemScrollOffset.toFloat().coerceIn(0f, scrollRangePx)
            }
        }
    }
    
    val fraction = remember {
        derivedStateOf {
            val raw = -scrollOffset.value / scrollRangePx
            // Cubic Easing for organic motion speed matching Samsung Notes
            if (raw < 0.5f) {
                4f * raw * raw * raw
            } else {
                val p = -2f * raw + 2f
                1f - (p * p * p) / 2f
            }
        }
    }

    var isFabVisible by remember { mutableStateOf(true) }
    var previousIndex by remember { mutableStateOf(0) }
    var previousScrollOffset by remember { mutableStateOf(0) }
    
    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        val currentIndex = listState.firstVisibleItemIndex
        val currentScrollOffset = listState.firstVisibleItemScrollOffset
        
        if (currentIndex > previousIndex) {
            isFabVisible = false // scrolling down
        } else if (currentIndex < previousIndex) {
            isFabVisible = true // scrolling up
        } else {
            val delta = currentScrollOffset - previousScrollOffset
            if (delta > 10) {
                isFabVisible = false // scrolling down
            } else if (delta < -10) {
                isFabVisible = true // scrolling up
            }
        }
        
        previousIndex = currentIndex
        previousScrollOffset = currentScrollOffset
    }

    val formattedDate = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF161616),
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header settings cog
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToSettings()
                        }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.LightGray)
                        }
                    }

                    // Main sections
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Notes, contentDescription = null) },
                        label = { Text("All notes", style = MaterialTheme.typography.bodyLarge) },
                        selected = selectedFolder == null && selectedTag == null && !isFavouriteOnly && !isLockedOnly,
                        onClick = {
                            viewModel.selectFolder(null)
                            scope.launch { drawerState.close() }
                        },
                        badge = { Text(notes.size.toString()) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            selectedIconColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Star, contentDescription = null) },
                        label = { Text("Favourites", style = MaterialTheme.typography.bodyLarge) },
                        selected = isFavouriteOnly,
                        onClick = {
                            viewModel.setFavouriteOnly(true)
                            scope.launch { drawerState.close() }
                        },
                        colors = NavigationDrawerItemDefaults.colors(selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        label = { Text("Locked notes", style = MaterialTheme.typography.bodyLarge) },
                        selected = isLockedOnly,
                        onClick = {
                            viewModel.setLockedOnly(true)
                            scope.launch { drawerState.close() }
                        },
                        colors = NavigationDrawerItemDefaults.colors(selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Share, contentDescription = null) },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Shared notes", style = MaterialTheme.typography.bodyLarge)
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .background(Color.Gray, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("BETA", fontSize = 8.sp, color = Color.White)
                                }
                            }
                        },
                        selected = false,
                        onClick = {
                            Toast.makeText(context, "Shared notes beta is locally sandboxed.", Toast.LENGTH_SHORT).show()
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        label = { Text("Recycle bin", style = MaterialTheme.typography.bodyLarge) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToRecycleBin()
                        },
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFFF7E36)) },
                        label = { Text("NoteFlow AI", style = MaterialTheme.typography.bodyLarge) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToAIChat(null)
                        },
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    Divider(color = Color.DarkGray, modifier = Modifier.padding(vertical = 12.dp))

                    // Folders Header
                    Text(
                        text = "Folders",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )

                    // Folders lists
                    folders.forEach { folder ->
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            label = { Text(folder.name, style = MaterialTheme.typography.bodyLarge) },
                            selected = selectedFolder == folder.name,
                            onClick = {
                                viewModel.selectFolder(folder.name)
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Drawer footer actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        TextButton(onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToStatistics()
                        }) {
                            Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stats", fontSize = 12.sp)
                        }

                        TextButton(onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToStorageManager()
                        }) {
                            Icon(Icons.Default.PieChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Storage", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            floatingActionButton = {
                val fabScale by animateFloatAsState(
                    targetValue = if (isFabVisible) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "fab_scale"
                )
                
                val fabItems = listOf(
                    MiniFabItem(Icons.Default.TextFields, "Text Note") { onNavigateToCreateNote(null, selectedFolder) },
                    MiniFabItem(Icons.Default.Checklist, "Checklist") { onNavigateToCreateNote(null, selectedFolder) },
                    MiniFabItem(Icons.Default.Gesture, "Drawing") { onNavigateToDrawing(null, null) },
                    MiniFabItem(Icons.Default.Mic, "Voice Note") { onNavigateToCreateNote(null, selectedFolder) },
                    MiniFabItem(Icons.Default.Image, "Image Note") { onNavigateToCreateNote(null, selectedFolder) },
                    MiniFabItem(Icons.Default.DocumentScanner, "Scan Doc") { onNavigateToCreateNote(null, selectedFolder) },
                    MiniFabItem(Icons.Default.PictureAsPdf, "Import PDF") { onNavigateToCreateNote(null, selectedFolder) }
                )
                
                Box(
                    modifier = Modifier
                        .scale(fabScale)
                        .graphicsLayer { alpha = fabScale }
                ) {
                    ExpandableFAB(items = fabItems)
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                // 1. Staggered Note Grid / Empty Notes list (Z-index: Bottom)
                if (notes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = maxHeaderHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No notes found",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Gray
                        )
                    }
                } else {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(gridColumns),
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(
                            top = maxHeaderHeight + 12.dp,
                            bottom = 80.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalItemSpacing = 10.dp
                    ) {
                        // AI Home Card — spans full width as first item
                        item(span = StaggeredGridItemSpan.FullLine) {
                            AIHomeCard(
                                modifier = Modifier.padding(bottom = 4.dp),
                                onOpenChat = { prompt -> onNavigateToAIChat(prompt) }
                            )
                        }
                        items(notes, key = { it.id }) { note ->
                            NoteCard(
                                note = note,
                                onClick = {
                                    if (note.drawingPath != null && note.title.contains("Handwritten")) {
                                        onNavigateToDrawing(note.id, note.drawingPath)
                                    } else {
                                        onNavigateToCreateNote(note.id, null)
                                    }
                                },
                                onLongClick = {
                                    longClickedNote = note
                                },
                                formattedDate = formattedDate.format(Date(note.modifiedDate))
                            )
                        }
                    }
                }

                // 2. Collapsing Top Header Area (Z-index: Top)
                val headerOffset = with(LocalDensity.current) { scrollOffset.value.toDp() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxHeaderHeight)
                        .offset(y = headerOffset)
                        .background(Color.Black) // AMOLED Black
                ) {
                    // Pinned Top Toolbar Row (cancels collapse offset to stay pinned at y=0)
                    val topBarOffset = with(LocalDensity.current) { -scrollOffset.value.toDp() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(minHeaderHeight)
                            .offset(y = topBarOffset)
                            .padding(top = 36.dp)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu drawer", tint = Color.White)
                        }
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                Toast.makeText(context, "Select PDF to import or export notes", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF Actions", tint = Color.White)
                            }

                            // Dynamic Search Field
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.search(it) },
                                placeholder = { Text("Search...", fontSize = 14.sp) },
                                modifier = Modifier
                                    .width(160.dp)
                                    .padding(horizontal = 4.dp),
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = Color.DarkGray
                                ),
                                singleLine = true
                            )

                            Box {
                                IconButton(onClick = { showMoreMenu = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = Color.White)
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Edit Grid columns") },
                                        onClick = {
                                            showMoreMenu = false
                                            viewModel.setGridColumnsCount(if (gridColumns == 2) 1 else 2)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Pin favourites to top") },
                                        onClick = {
                                            showMoreMenu = false
                                            viewModel.togglePinnedFirst()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Centered Animating Title
                    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
                    val titleText = when {
                        selectedFolder != null -> selectedFolder!!
                        selectedTag != null -> "#${selectedTag!!}"
                        isFavouriteOnly -> "Favourites"
                        isLockedOnly -> "Locked notes"
                        else -> "All notes"
                    }
                    
                    val titleScale = lerp(1f, 0.45f, fraction.value)
                    
                    // X-Offset: Expanded centered vs collapsed left-aligned
                    val titleWidthEstimate = 180.dp
                    val titleXExpanded = (screenWidth - titleWidthEstimate) / 2
                    val titleXCollapsed = 56.dp
                    val titleX = lerp(titleXExpanded, titleXCollapsed, fraction.value)
                    
                    // Y-Offset: Expanded below toolbar vs collapsed centered in TopAppBar
                    val titleYInsideContainer = lerp(120.dp, 52.dp - with(LocalDensity.current) { scrollOffset.value.toDp() }, fraction.value)

                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 42.sp
                        ),
                        color = Color.White,
                        modifier = Modifier
                            .offset(x = titleX, y = titleYInsideContainer)
                            .graphicsLayer {
                                scaleX = titleScale
                                scaleY = titleScale
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                    )

                    // Notes Count (Fades out and slides up)
                    val notesCountAlpha = (1f - fraction.value * 2f).coerceIn(0f, 1f)
                    val notesCountY = lerp(175.dp, 130.dp, fraction.value)
                    if (notesCountAlpha > 0f) {
                        Text(
                            text = "${notes.size} Notes",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 18.sp
                            ),
                            color = Color.Gray,
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = notesCountY)
                                .graphicsLayer { alpha = notesCountAlpha },
                            textAlign = TextAlign.Center
                        )
                    }

                    // Sorting & Layout Bar (Fades out and slides up)
                    val sortRowAlpha = (1f - fraction.value * 3f).coerceIn(0f, 1f)
                    val sortRowY = lerp(225.dp, 180.dp, fraction.value)
                    if (sortRowAlpha > 0f) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = sortRowY)
                                .padding(horizontal = 16.dp)
                                .graphicsLayer { alpha = sortRowAlpha },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Clickable sort indicator
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { showSortMenu = true }
                            ) {
                                Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.LightGray)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when (sortType) {
                                        "MODIFIED" -> "Date modified"
                                        "TITLE" -> "Title"
                                        "SIZE" -> "Size"
                                        else -> "Date modified"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.LightGray
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (sortOrder == "DESC") Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = Color.LightGray
                                )
                            }

                            // Grid / List toggler
                            IconButton(onClick = {
                                viewModel.setGridColumnsCount(if (gridColumns == 2) 1 else 2)
                            }) {
                                Icon(
                                    imageVector = if (gridColumns == 2) Icons.Default.ViewList else Icons.Default.GridView,
                                    contentDescription = "Layout toggle",
                                    modifier = Modifier.size(20.dp),
                                    tint = Color.LightGray
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick Actions Dialog
    val activeNoteForDialog = longClickedNote
    if (activeNoteForDialog != null) {
        GlassyDialog(
            onDismissRequest = { longClickedNote = null },
            title = "Quick Actions"
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            viewModel.togglePin(activeNoteForDialog)
                            longClickedNote = null
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PushPin, contentDescription = null, tint = if (activeNoteForDialog.isPinned) MaterialTheme.colorScheme.primary else Color.Gray)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = if (activeNoteForDialog.isPinned) "Unpin Note" else "Pin Note")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            viewModel.toggleFavourite(activeNoteForDialog)
                            longClickedNote = null
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = if (activeNoteForDialog.isFavourite) MaterialTheme.colorScheme.primary else Color.Gray)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = if (activeNoteForDialog.isFavourite) "Remove Favourite" else "Add Favourite")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            viewModel.moveToRecycleBin(activeNoteForDialog.id)
                            longClickedNote = null
                            Toast.makeText(context, "Moved to Recycle Bin", Toast.LENGTH_SHORT).show()
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Gray)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = "Move to Recycle Bin")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: Note,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    formattedDate: String
) {
    val cardColor = remember(note.backgroundColor) {
        try {
            Color(android.graphics.Color.parseColor(note.backgroundColor))
        } catch (e: Exception) {
            Color(0xFF1B1B1B)
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "scale"
    )

    val shape = RoundedCornerShape(24.dp)
    val borderModifier = if (note.isPinned) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f), shape)
    } else {
        Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), shape)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .then(borderModifier)
            .clip(shape)
            .background(cardColor.copy(alpha = 0.85f))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                interactionSource = interactionSource,
                indication = LocalIndication.current
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Folder Tag
                if (note.folder.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = note.folder,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                // Pin / Lock Indicators
                Row {
                    if (note.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(14.dp)
                                .padding(end = 4.dp)
                        )
                    }
                    if (note.isLocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Note Title
            Text(
                text = note.title.ifEmpty { "Untitled note" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Note Content Preview (Hidden if note is locked)
            if (note.isLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "Locked content preview hidden",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                    )
                }
            } else {
                // If drawings attachment is present, we could show drawing placeholder or load preview.
                // If checklist items present, show snippet of checklist progress
                if (note.checklist.isNotEmpty()) {
                    val completed = note.checklist.count { it.isChecked }
                    val total = note.checklist.size
                    Column {
                        note.checklist.take(3).forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 1.dp)
                            ) {
                                Icon(
                                    imageVector = if (item.isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = if (item.isChecked) MaterialTheme.colorScheme.primary else Color.Gray
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (item.isChecked) Color.Gray else Color.Unspecified
                                )
                            }
                        }
                        if (total > 3) {
                            Text(
                                text = "+${total - 3} more items",
                                fontSize = 10.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                } else {
                    // Regular text content snippet
                    if (note.content.isNotEmpty()) {
                        Text(
                            text = note.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer modified date
            Text(
                text = formattedDate,
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
    }
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction
}

private fun lerp(start: androidx.compose.ui.unit.Dp, stop: androidx.compose.ui.unit.Dp, fraction: Float): androidx.compose.ui.unit.Dp {
    return start + (stop - start) * fraction
}
