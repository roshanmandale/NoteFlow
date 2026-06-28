package com.zeroxapp.mynotes

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.zeroxapp.mynotes.data.storage.FileStorageManager
import com.zeroxapp.mynotes.ui.navigation.NoteNavigation
import com.zeroxapp.mynotes.ui.screens.security.LockViewModel
import com.zeroxapp.mynotes.ui.theme.MyNotesTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var fileStorageManager: FileStorageManager

    private val lockViewModel: LockViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Hide app previews in Recents / Disable screenshots when locked
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                lockViewModel.isAuthenticated.collect { authenticated ->
                    if (authenticated) {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }
        }

        setContent {
            val themeSelectionState = remember { mutableStateOf("AMOLED") }
            
            MyNotesTheme(themeSelection = themeSelectionState.value) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Navigation Host
                    NoteNavigation(
                        fileStorageManager = fileStorageManager,
                        lockViewModel = lockViewModel,
                        themeSelectionState = themeSelectionState
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lockViewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        lockViewModel.onAppBackgrounded()
    }
}