package com.zeroxapp.mynotes.ai.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AIKeyManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val PREFS_FILE = "ai_secure_prefs"
        private const val KEY_API_KEY = "nvidia_nim_api_key"
        private const val KEY_MODEL = "ai_model"
        private const val KEY_TEMPERATURE = "ai_temperature"
        private const val KEY_MAX_TOKENS = "ai_max_tokens"
        private const val KEY_STREAMING_ENABLED = "ai_streaming_enabled"
        private const val KEY_AUTO_TITLE = "ai_auto_title"
        private const val KEY_AUTO_TAGS = "ai_auto_tags"

        const val DEFAULT_MODEL = "meta/llama-3.1-8b-instruct"
        const val DEFAULT_TEMPERATURE = 0.7f
        const val DEFAULT_MAX_TOKENS = 2048

        // Built-in API key — works for all users out of the box.
        // Users can override this with their own key in AI Settings.
        private const val BUILT_IN_API_KEY = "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"
    }

    private val prefs: SharedPreferences by lazy {
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            // Fallback to regular prefs if encryption fails (first run issues)
            context.getSharedPreferences(PREFS_FILE + "_fallback", Context.MODE_PRIVATE)
        }
    }

    // Returns user's custom key if set, otherwise falls back to built-in key.
    // This means AI works for ALL users without any setup.
    fun getApiKey(): String = prefs.getString(KEY_API_KEY, null)
        ?.takeIf { it.isNotBlank() }
        ?: BUILT_IN_API_KEY

    // Always true because we have a built-in key
    fun hasApiKey(): Boolean = true

    fun setApiKey(key: String) {
        prefs.edit().putString(KEY_API_KEY, key.trim()).apply()
    }

    fun getModel(): String = prefs.getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL

    fun setModel(model: String) {
        prefs.edit().putString(KEY_MODEL, model).apply()
    }

    fun getTemperature(): Float = prefs.getFloat(KEY_TEMPERATURE, DEFAULT_TEMPERATURE)

    fun setTemperature(temp: Float) {
        prefs.edit().putFloat(KEY_TEMPERATURE, temp).apply()
    }

    fun getMaxTokens(): Int = prefs.getInt(KEY_MAX_TOKENS, DEFAULT_MAX_TOKENS)

    fun setMaxTokens(tokens: Int) {
        prefs.edit().putInt(KEY_MAX_TOKENS, tokens).apply()
    }

    fun isStreamingEnabled(): Boolean = prefs.getBoolean(KEY_STREAMING_ENABLED, true)

    fun setStreamingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STREAMING_ENABLED, enabled).apply()
    }

    fun isAutoTitleEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_TITLE, true)

    fun setAutoTitleEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_TITLE, enabled).apply()
    }

    fun isAutoTagsEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_TAGS, true)

    fun setAutoTagsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_TAGS, enabled).apply()
    }
}
