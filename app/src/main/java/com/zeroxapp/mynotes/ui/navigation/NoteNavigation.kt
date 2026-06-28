package com.zeroxapp.mynotes.ui.navigation

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.zeroxapp.mynotes.ai.ui.chat.AIChatScreen
import com.zeroxapp.mynotes.ai.ui.settings.AISettingsScreen
import com.zeroxapp.mynotes.data.storage.FileStorageManager
import com.zeroxapp.mynotes.ui.screens.drawing.DrawingScreen
import com.zeroxapp.mynotes.ui.screens.drawing.DrawingViewModel
import com.zeroxapp.mynotes.ui.screens.editor.NoteEditorScreen
import com.zeroxapp.mynotes.ui.screens.editor.NoteEditorViewModel
import com.zeroxapp.mynotes.ui.screens.home.HomeScreen
import com.zeroxapp.mynotes.ui.screens.home.HomeViewModel
import com.zeroxapp.mynotes.ui.screens.management.RecycleBinScreen
import com.zeroxapp.mynotes.ui.screens.management.StorageManagerScreen
import com.zeroxapp.mynotes.ui.screens.management.StatisticsScreen
import com.zeroxapp.mynotes.ui.screens.onboarding.OnboardingScreen
import com.zeroxapp.mynotes.ui.screens.onboarding.SplashScreen
import com.zeroxapp.mynotes.ui.screens.security.LockScreen
import com.zeroxapp.mynotes.ui.screens.security.LockViewModel
import com.zeroxapp.mynotes.ui.screens.settings.SettingsScreen
import com.zeroxapp.mynotes.ui.screens.settings.SettingsViewModel
import com.zeroxapp.mynotes.ui.screens.viewer.ImageViewerScreen
import com.zeroxapp.mynotes.ui.screens.viewer.PdfViewerScreen
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Composable
fun NoteNavigation(
    fileStorageManager: FileStorageManager,
    lockViewModel: LockViewModel,
    themeSelectionState: MutableState<String>
) {
    val navController = rememberNavController()
    
    // Sync active UI theme dynamically with settings Datastore value
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val activeTheme by settingsViewModel.theme.collectAsState()
    
    val onboardingCompleted by lockViewModel.onboardingCompleted.collectAsState()
    val pinHash by lockViewModel.pinHash.collectAsState()
    val isInitialized by lockViewModel.isInitialized.collectAsState()
    
    LaunchedEffect(activeTheme) {
        themeSelectionState.value = activeTheme
    }

    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {
        // 1. Functional Instant SplashScreen (AMOLED Black box while initializing, routes in milliseconds)
        composable("splash") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
            
            LaunchedEffect(isInitialized) {
                if (isInitialized) {
                    if (!onboardingCompleted) {
                        navController.navigate("onboarding") {
                            popUpTo("splash") { inclusive = true }
                        }
                    } else if (pinHash != null) {
                        navController.navigate("lock") {
                            popUpTo("splash") { inclusive = true }
                        }
                    } else {
                        navController.navigate("home") {
                            popUpTo("splash") { inclusive = true }
                        }
                    }
                }
            }
        }

        // 2. Onboarding Screen
        composable("onboarding") {
            OnboardingScreen(
                onOnboardingComplete = {
                    lockViewModel.setOnboardingCompleted(true)
                    navController.navigate("home") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }

        // 3. Lock Keypad Screen
        composable("lock") {
            LockScreen(
                viewModel = lockViewModel,
                onUnlockSuccess = {
                    navController.navigate("home") {
                        popUpTo("lock") { inclusive = true }
                    }
                }
            )
        }

        // 4. Home Screen
        composable("home") {
            val homeViewModel: HomeViewModel = hiltViewModel()
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToCreateNote = { noteId, folder ->
                    val path = if (noteId != null) "editor/$noteId" else "editor/new?folder=${folder ?: ""}"
                    navController.navigate(path)
                },
                onNavigateToDrawing = { noteId, path ->
                    val encPath = path?.let { URLEncoder.encode(it, StandardCharsets.UTF_8.toString()) } ?: "new"
                    val targetPath = "drawing?noteId=${noteId ?: ""}&drawingPath=$encPath"
                    navController.navigate(targetPath)
                },
                onNavigateToSettings = { navController.navigate("settings") },
                onNavigateToRecycleBin = { navController.navigate("recycle_bin") },
                onNavigateToStatistics = { navController.navigate("statistics") },
                onNavigateToStorageManager = { navController.navigate("storage_manager") },
                onNavigateToAIChat = { prompt ->
                    val encPrompt = prompt?.let { URLEncoder.encode(it, StandardCharsets.UTF_8.toString()) } ?: ""
                    navController.navigate("ai_chat?prompt=$encPrompt")
                },
                onNavigateToAISettings = { navController.navigate("ai_settings") }
            )
        }

        // 5. Note Editor Screen
        composable(
            route = "editor/{noteId}?folder={folder}",
            arguments = listOf(
                navArgument("noteId") { type = NavType.StringType },
                navArgument("folder") { type = NavType.StringType; nullable = true; defaultValue = "" }
            )
        ) { backStackEntry ->
            val noteIdArg = backStackEntry.arguments?.getString("noteId")
            val folderArg = backStackEntry.arguments?.getString("folder")
            val noteId = if (noteIdArg == "new") null else noteIdArg
            
            val editorViewModel: NoteEditorViewModel = hiltViewModel()
            NoteEditorScreen(
                noteId = noteId,
                defaultFolder = folderArg,
                viewModel = editorViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToDrawing = { nId, drawPath ->
                    val encPath = drawPath?.let { URLEncoder.encode(it, StandardCharsets.UTF_8.toString()) } ?: "new"
                    val targetPath = "drawing?noteId=${nId ?: ""}&drawingPath=$encPath"
                    navController.navigate(targetPath)
                },
                onNavigateToImageViewer = { path, ocr ->
                    val encPath = URLEncoder.encode(path, StandardCharsets.UTF_8.toString())
                    val encOcr = ocr?.let { URLEncoder.encode(it, StandardCharsets.UTF_8.toString()) } ?: ""
                    navController.navigate("image_viewer/$encPath?ocr=$encOcr")
                },
                onNavigateToPdfViewer = { fileName ->
                    navController.navigate("pdf_viewer/$fileName")
                }
            )
        }

        // 6. Drawing Sketch Screen
        composable(
            route = "drawing?noteId={noteId}&drawingPath={drawingPath}",
            arguments = listOf(
                navArgument("noteId") { type = NavType.StringType; defaultValue = "" },
                navArgument("drawingPath") { type = NavType.StringType; defaultValue = "new" }
            )
        ) { backStackEntry ->
            val noteIdArg = backStackEntry.arguments?.getString("noteId")?.takeIf { it.isNotEmpty() }
            val drawingPathArg = backStackEntry.arguments?.getString("drawingPath")
            val drawingPath = if (drawingPathArg == "new") null else URLDecoder.decode(drawingPathArg, StandardCharsets.UTF_8.toString())
            
            val drawingViewModel: DrawingViewModel = hiltViewModel()
            val editorViewModel: NoteEditorViewModel = hiltViewModel() // shared updates

            DrawingScreen(
                noteId = noteIdArg,
                drawingPath = drawingPath,
                viewModel = drawingViewModel,
                onNavigateBack = { navController.popBackStack() },
                onSaveSuccess = { savedFileName ->
                    if (noteIdArg != null) {
                        // Update existing note with drawing reference
                        editorViewModel.loadNote(noteIdArg, null)
                        editorViewModel.addDrawingAttachment(savedFileName)
                        editorViewModel.updateTitle("Handwritten note")
                        editorViewModel.saveNote()
                    } else {
                        // Create a brand new note for this drawing
                        editorViewModel.loadNote(null, null)
                        editorViewModel.addDrawingAttachment(savedFileName)
                        editorViewModel.updateTitle("Handwritten note")
                        editorViewModel.saveNote()
                    }
                    navController.popBackStack()
                }
            )
        }

        // 7. Image Viewer Screen
        composable(
            route = "image_viewer/{filePath}?ocr={ocr}",
            arguments = listOf(
                navArgument("filePath") { type = NavType.StringType },
                navArgument("ocr") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val filePath = URLDecoder.decode(backStackEntry.arguments?.getString("filePath") ?: "", StandardCharsets.UTF_8.toString())
            val ocrText = backStackEntry.arguments?.getString("ocr")?.takeIf { it.isNotEmpty() }?.let {
                URLDecoder.decode(it, StandardCharsets.UTF_8.toString())
            }
            
            ImageViewerScreen(
                filePath = filePath,
                ocrText = ocrText,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 8. PDF Viewer Screen
        composable(
            route = "pdf_viewer/{fileName}",
            arguments = listOf(navArgument("fileName") { type = NavType.StringType })
        ) { backStackEntry ->
            val fileName = backStackEntry.arguments?.getString("fileName") ?: ""
            PdfViewerScreen(
                fileName = fileName,
                fileStorageManager = fileStorageManager,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 9. Settings Screen
        composable("settings") {
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 10. Recycle Bin Screen
        composable("recycle_bin") {
            val homeViewModel: HomeViewModel = hiltViewModel()
            RecycleBinScreen(
                homeViewModel = homeViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 11. Storage Manager Screen
        composable("storage_manager") {
            StorageManagerScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 12. Note Statistics Screen
        composable("statistics") {
            StatisticsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 13. AI Chat Screen
        composable(
            route = "ai_chat?prompt={prompt}",
            arguments = listOf(
                navArgument("prompt") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val encodedPrompt = backStackEntry.arguments?.getString("prompt") ?: ""
            val initialPrompt = encodedPrompt.takeIf { it.isNotEmpty() }?.let {
                URLDecoder.decode(it, StandardCharsets.UTF_8.toString())
            }
            AIChatScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSettings = { navController.navigate("ai_settings") },
                initialPrompt = initialPrompt
            )
        }

        // 14. AI Settings Screen
        composable("ai_settings") {
            AISettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
