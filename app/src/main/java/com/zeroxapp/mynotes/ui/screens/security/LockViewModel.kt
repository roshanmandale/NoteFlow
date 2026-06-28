package com.zeroxapp.mynotes.ui.screens.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeroxapp.mynotes.data.storage.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LockViewModel @Inject constructor(
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _isAuthenticated = MutableStateFlow(false)
    val isAuthenticated = _isAuthenticated.asStateFlow()

    val pinHash = preferencesManager.pinHashFlow.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val biometricsEnabled = preferencesManager.biometricsEnabledFlow.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val autoLockTime = preferencesManager.autoLockTimeFlow.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val onboardingCompleted = preferencesManager.onboardingCompletedFlow.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized = _isInitialized.asStateFlow()

    private var backgroundTimestamp = 0L

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch {
            preferencesManager.setOnboardingCompleted(completed)
        }
    }

    init {
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                preferencesManager.onboardingCompletedFlow,
                preferencesManager.pinHashFlow
            ) { _, _ ->
                _isInitialized.value = true
            }.collect()
        }

        // If no PIN is configured, the user is authenticated by default
        viewModelScope.launch {
            preferencesManager.pinHashFlow.collect { hash ->
                if (hash == null) {
                    _isAuthenticated.value = true
                }
            }
        }
    }

    fun setAuthenticated(auth: Boolean) {
        _isAuthenticated.value = auth
    }

    fun verifyPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = preferencesManager.verifyPin(pin)
            if (success) {
                _isAuthenticated.value = true
            }
            onResult(success)
        }
    }

    fun onAppBackgrounded() {
        backgroundTimestamp = System.currentTimeMillis()
    }

    fun onAppForegrounded() {
        val pin = pinHash.value ?: return // No lock if PIN is not set
        
        val durationSec = autoLockTime.value
        if (durationSec == -1) return // Auto lock disabled

        val elapsed = (System.currentTimeMillis() - backgroundTimestamp) / 1000
        if (elapsed >= durationSec) {
            _isAuthenticated.value = false
        }
    }
}
