package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.ConfirmationLevel
import com.example.core.PilotConfig
import com.example.core.PilotPreferences
import com.example.core.ThemeMode
import com.example.core.WorkMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pilotDataStore by preferencesDataStore(name = "pilot_preferences")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val WORK_MODE = stringPreferencesKey("work_mode")
        val WAKE_WORD = stringPreferencesKey("wake_word")
        val CONFIRMATION_LEVEL = stringPreferencesKey("confirmation_level")
        val LANGUAGE = stringPreferencesKey("language")
        val VOICE_OUTPUT = booleanPreferencesKey("voice_output")
        val WAKE_LISTENING = booleanPreferencesKey("wake_listening")
        val VISUAL_FEEDBACK = booleanPreferencesKey("visual_feedback")
        val CURSOR_COLOR = longPreferencesKey("cursor_color")
        val CURSOR_SIZE = floatPreferencesKey("cursor_size")
        val ANIM_SPEED = intPreferencesKey("anim_speed")
        val LOGGING_ENABLED = booleanPreferencesKey("logging_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val SCREEN_READER_MODE = booleanPreferencesKey("screen_reader_mode")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val CAR_VOICE_ONLY = booleanPreferencesKey("car_voice_only")
        val TRUSTED_APPS = stringSetPreferencesKey("trusted_apps")
    }

    val preferencesFlow: Flow<PilotPreferences> = context.pilotDataStore.data.map { prefs ->
        PilotPreferences(
            workMode = runCatching {
                WorkMode.valueOf(prefs[Keys.WORK_MODE] ?: WorkMode.ON_SCREEN.name)
            }.getOrDefault(WorkMode.ON_SCREEN),
            wakeWord = prefs[Keys.WAKE_WORD]?.takeIf { it.isNotBlank() }
                ?: PilotConfig.DEFAULT_WAKE_WORD,
            confirmationLevel = runCatching {
                ConfirmationLevel.valueOf(
                    prefs[Keys.CONFIRMATION_LEVEL] ?: ConfirmationLevel.CRITICAL_ONLY.name
                )
            }.getOrDefault(ConfirmationLevel.CRITICAL_ONLY),
            language = prefs[Keys.LANGUAGE] ?: "tr",
            voiceOutputEnabled = prefs[Keys.VOICE_OUTPUT] ?: true,
            wakeWordListeningEnabled = prefs[Keys.WAKE_LISTENING] ?: false,
            visualFeedbackEnabled = prefs[Keys.VISUAL_FEEDBACK] ?: true,
            cursorColorArgb = prefs[Keys.CURSOR_COLOR] ?: 0xFF22D3EEL,
            cursorSizeDp = prefs[Keys.CURSOR_SIZE] ?: 26f,
            animationSpeedMs = prefs[Keys.ANIM_SPEED] ?: 320,
            loggingEnabled = prefs[Keys.LOGGING_ENABLED] ?: true,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            onboardingComplete = prefs[Keys.ONBOARDING_COMPLETE] ?: false,
            screenReaderMode = prefs[Keys.SCREEN_READER_MODE] ?: false,
            batterySaverEnabled = prefs[Keys.BATTERY_SAVER] ?: true,
            carVoiceOnlyMode = prefs[Keys.CAR_VOICE_ONLY] ?: false,
            trustedApps = prefs[Keys.TRUSTED_APPS]
                ?: setOf("com.google.android.keep", "com.spotify.music")
        )
    }

    suspend fun setWorkMode(mode: WorkMode) {
        context.pilotDataStore.edit { it[Keys.WORK_MODE] = mode.name }
    }

    suspend fun setWakeWord(wakeWord: String) {
        val cleaned = wakeWord.trim().ifEmpty { PilotConfig.DEFAULT_WAKE_WORD }
        context.pilotDataStore.edit { it[Keys.WAKE_WORD] = cleaned }
    }

    suspend fun setConfirmationLevel(level: ConfirmationLevel) {
        context.pilotDataStore.edit { it[Keys.CONFIRMATION_LEVEL] = level.name }
    }

    suspend fun setLanguage(lang: String) {
        context.pilotDataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun setVoiceOutputEnabled(enabled: Boolean) {
        context.pilotDataStore.edit { it[Keys.VOICE_OUTPUT] = enabled }
    }

    suspend fun setWakeWordListeningEnabled(enabled: Boolean) {
        context.pilotDataStore.edit { it[Keys.WAKE_LISTENING] = enabled }
    }

    suspend fun setVisualFeedbackEnabled(enabled: Boolean) {
        context.pilotDataStore.edit { it[Keys.VISUAL_FEEDBACK] = enabled }
    }

    suspend fun setCursorColor(argb: Long) {
        context.pilotDataStore.edit { it[Keys.CURSOR_COLOR] = argb }
    }

    suspend fun setCursorSize(dp: Float) {
        context.pilotDataStore.edit { it[Keys.CURSOR_SIZE] = dp }
    }

    suspend fun setAnimationSpeed(ms: Int) {
        context.pilotDataStore.edit { it[Keys.ANIM_SPEED] = ms }
    }

    suspend fun setLoggingEnabled(enabled: Boolean) {
        context.pilotDataStore.edit { it[Keys.LOGGING_ENABLED] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.pilotDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOnboardingComplete(done: Boolean) {
        context.pilotDataStore.edit { it[Keys.ONBOARDING_COMPLETE] = done }
    }

    suspend fun setScreenReaderMode(enabled: Boolean) {
        context.pilotDataStore.edit { it[Keys.SCREEN_READER_MODE] = enabled }
    }

    suspend fun setBatterySaverEnabled(enabled: Boolean) {
        context.pilotDataStore.edit { it[Keys.BATTERY_SAVER] = enabled }
    }

    suspend fun setCarVoiceOnlyMode(enabled: Boolean) {
        context.pilotDataStore.edit { it[Keys.CAR_VOICE_ONLY] = enabled }
    }

    suspend fun toggleTrustedApp(packageName: String) {
        context.pilotDataStore.edit { prefs ->
            val current = prefs[Keys.TRUSTED_APPS]?.toMutableSet()
                ?: mutableSetOf("com.google.android.keep", "com.spotify.music")
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.TRUSTED_APPS] = current
        }
    }
}
