package com.zeroxapp.mynotes.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "noteflow_preferences")

class PreferencesManager(private val context: Context) {

    companion object {
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
        val KEY_FONT_SIZE = floatPreferencesKey("font_size")
        val KEY_GRID_COLUMNS = intPreferencesKey("grid_columns")
        
        val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
        val KEY_BIOMETRICS_ENABLED = booleanPreferencesKey("biometrics_enabled")
        val KEY_AUTO_LOCK_TIME = intPreferencesKey("auto_lock_time") // in seconds, -1 to disable
        
        val KEY_SORT_TYPE = stringPreferencesKey("sort_type")
        val KEY_SORT_ORDER = stringPreferencesKey("sort_order")
        val KEY_PINNED_FIRST = booleanPreferencesKey("pinned_first")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    // --- Onboarding flag ---

    val onboardingCompletedFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    // --- Theme & Appearance ---

    val themeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_THEME] ?: "AMOLED" // Default to AMOLED Black
    }

    suspend fun setTheme(theme: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_THEME] = theme
        }
    }

    val accentColorFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_ACCENT_COLOR] ?: "#FF7E36" // Default Orange
    }

    suspend fun setAccentColor(colorHex: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ACCENT_COLOR] = colorHex
        }
    }

    val fontSizeFlow: Flow<Float> = context.dataStore.data.map { preferences ->
        preferences[KEY_FONT_SIZE] ?: 1.0f // 1.0f is default
    }

    suspend fun setFontSize(scale: Float) {
        context.dataStore.edit { preferences ->
            preferences[KEY_FONT_SIZE] = scale
        }
    }

    val gridColumnsFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_GRID_COLUMNS] ?: 2 // Default to 2 columns (Pinterest grid)
    }

    suspend fun setGridColumns(columns: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_GRID_COLUMNS] = columns
        }
    }

    // --- Security Preferences ---

    val pinHashFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_PIN_HASH]
    }

    suspend fun setPin(pin: String?) {
        context.dataStore.edit { preferences ->
            if (pin == null) {
                preferences.remove(KEY_PIN_HASH)
            } else {
                preferences[KEY_PIN_HASH] = hashString(pin)
            }
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val hash = hashString(pin)
        var storedHash: String? = null
        context.dataStore.data.map { preferences ->
            preferences[KEY_PIN_HASH]
        }.collect {
            storedHash = it
        }
        return storedHash == hash
    }

    val biometricsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_BIOMETRICS_ENABLED] ?: false
    }

    suspend fun setBiometricsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_BIOMETRICS_ENABLED] = enabled
        }
    }

    val autoLockTimeFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_AUTO_LOCK_TIME] ?: 0 // Default: 0 means lock immediately on backgrounding
    }

    suspend fun setAutoLockTime(seconds: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_AUTO_LOCK_TIME] = seconds
        }
    }

    // --- Sorting Preferences ---

    val sortTypeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_SORT_TYPE] ?: "MODIFIED" // MODIFIED, CREATED, TITLE, SIZE
    }

    suspend fun setSortType(type: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SORT_TYPE] = type
        }
    }

    val sortOrderFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_SORT_ORDER] ?: "DESC" // ASC, DESC
    }

    suspend fun setSortOrder(order: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SORT_ORDER] = order
        }
    }

    val pinnedFirstFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_PINNED_FIRST] ?: true
    }

    suspend fun setPinnedFirst(pinnedFirst: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_PINNED_FIRST] = pinnedFirst
        }
    }

    // SHA-256 Hashing helper
    private fun hashString(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
