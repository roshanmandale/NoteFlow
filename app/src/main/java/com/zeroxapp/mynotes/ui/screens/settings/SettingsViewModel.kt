package com.zeroxapp.mynotes.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeroxapp.mynotes.data.storage.PreferencesManager
import com.zeroxapp.mynotes.domain.usecase.NoteStatistics
import com.zeroxapp.mynotes.domain.usecase.NoteUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: PreferencesManager,
    private val noteUseCases: NoteUseCases
) : ViewModel() {

    // Preferences states
    val theme = preferencesManager.themeFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "AMOLED")
    val accentColor = preferencesManager.accentColorFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "#FF7E36")
    val fontSize = preferencesManager.fontSizeFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f)
    val biometricsEnabled = preferencesManager.biometricsEnabledFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val autoLockTime = preferencesManager.autoLockTimeFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val pinHash = preferencesManager.pinHashFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Storage and stats states
    private val _statistics = MutableStateFlow<NoteStatistics?>(null)
    val statistics = _statistics.asStateFlow()

    private val _backupStatus = MutableStateFlow<BackupStatus>(BackupStatus.IDLE)
    val backupStatus = _backupStatus.asStateFlow()

    sealed interface BackupStatus {
        object IDLE : BackupStatus
        object LOADING : BackupStatus
        class SUCCESS(val message: String) : BackupStatus
        class ERROR(val message: String) : BackupStatus
    }

    fun loadStatistics() {
        viewModelScope.launch {
            try {
                _statistics.value = noteUseCases.getStatisticsUseCase()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setTheme(themeSelection: String) {
        viewModelScope.launch {
            preferencesManager.setTheme(themeSelection)
        }
    }

    fun setAccentColor(colorHex: String) {
        viewModelScope.launch {
            preferencesManager.setAccentColor(colorHex)
        }
    }

    fun setFontSize(scale: Float) {
        viewModelScope.launch {
            preferencesManager.setFontSize(scale)
        }
    }

    fun setBiometrics(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setBiometricsEnabled(enabled)
        }
    }

    fun setAutoLockDuration(seconds: Int) {
        viewModelScope.launch {
            preferencesManager.setAutoLockTime(seconds)
        }
    }

    fun setPin(pin: String?) {
        viewModelScope.launch {
            preferencesManager.setPin(pin)
        }
    }

    // --- Backup & Restore ZIP logic ---

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _backupStatus.value = BackupStatus.LOADING
            try {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    val success = noteUseCases.backupRestoreUseCase.exportBackup(outputStream)
                    if (success) {
                        _backupStatus.value = BackupStatus.SUCCESS("Backup exported successfully!")
                    } else {
                        _backupStatus.value = BackupStatus.ERROR("Failed to write backup package.")
                    }
                } ?: run {
                    _backupStatus.value = BackupStatus.ERROR("Cannot open output stream.")
                }
            } catch (e: Exception) {
                _backupStatus.value = BackupStatus.ERROR(e.localizedMessage ?: "Unknown error occurred.")
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            _backupStatus.value = BackupStatus.LOADING
            try {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val success = noteUseCases.backupRestoreUseCase.restoreBackup(inputStream)
                    if (success) {
                        loadStatistics() // refresh stats
                        _backupStatus.value = BackupStatus.SUCCESS("Backup restored successfully! All notes refreshed.")
                    } else {
                        _backupStatus.value = BackupStatus.ERROR("Failed to restore backup. Check file format.")
                    }
                } ?: run {
                    _backupStatus.value = BackupStatus.ERROR("Cannot open input stream.")
                }
            } catch (e: Exception) {
                _backupStatus.value = BackupStatus.ERROR(e.localizedMessage ?: "Unknown error occurred.")
            }
        }
    }

    fun clearBackupStatus() {
        _backupStatus.value = BackupStatus.IDLE
    }
}
