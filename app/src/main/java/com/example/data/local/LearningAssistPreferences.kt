package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ASSIST_PREFS = "kitsunego_assist_prefs"
private const val KEY_MISSED_EXERCISES = "missed_exercise_ids"
private const val KEY_KOTOBA_CLAIMED_DATE = "kotoba_daily_claimed_date"
private const val KEY_REMINDER_ENABLED = "streak_reminder_enabled"
private const val KEY_REMINDER_HOUR = "streak_reminder_hour"
private const val KEY_REMINDER_MINUTE = "streak_reminder_minute"
private const val KEY_NATIVE_AUDIO_BASE_URL = "native_audio_base_url"
private const val KEY_THEME_MODE = "app_theme_mode"

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 19,
    val minute: Int = 0
)

/**
 * Local preferences store for Smart Review weaknesses, Kotoba of the Day claim state,
 * daily streak reminder configuration, and optional native Irodori audio CDN base URL.
 */
class LearningAssistPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(ASSIST_PREFS, Context.MODE_PRIVATE)

    private val _missedExerciseIds = MutableStateFlow(loadMissedIds())
    val missedExerciseIds: StateFlow<Set<String>> = _missedExerciseIds.asStateFlow()

    private val _kotobaClaimedToday = MutableStateFlow(isKotobaClaimedToday())
    val kotobaClaimedToday: StateFlow<Boolean> = _kotobaClaimedToday.asStateFlow()

    private val _reminderSettings = MutableStateFlow(loadReminderSettings())
    val reminderSettings: StateFlow<ReminderSettings> = _reminderSettings.asStateFlow()

    private val _nativeAudioBaseUrl = MutableStateFlow(loadNativeAudioBaseUrl())
    val nativeAudioBaseUrl: StateFlow<String> = _nativeAudioBaseUrl.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private fun todayDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun loadMissedIds(): Set<String> =
        prefs.getStringSet(KEY_MISSED_EXERCISES, emptySet())?.toSet() ?: emptySet()

    fun recordMissedExercise(exerciseId: String) {
        if (exerciseId.isBlank()) return
        val next = _missedExerciseIds.value + exerciseId
        _missedExerciseIds.value = next
        prefs.edit().putStringSet(KEY_MISSED_EXERCISES, next).apply()
    }

    fun markExercisesMastered(exerciseIds: Collection<String>) {
        if (exerciseIds.isEmpty()) return
        val next = _missedExerciseIds.value - exerciseIds.toSet()
        _missedExerciseIds.value = next
        prefs.edit().putStringSet(KEY_MISSED_EXERCISES, next).apply()
    }

    private fun isKotobaClaimedToday(): Boolean =
        prefs.getString(KEY_KOTOBA_CLAIMED_DATE, "") == todayDate()

    fun markKotobaClaimedToday(): Boolean {
        if (isKotobaClaimedToday()) return false
        prefs.edit().putString(KEY_KOTOBA_CLAIMED_DATE, todayDate()).apply()
        _kotobaClaimedToday.value = true
        return true
    }

    private fun loadReminderSettings(): ReminderSettings = ReminderSettings(
        enabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false),
        hour = prefs.getInt(KEY_REMINDER_HOUR, 19).coerceIn(0, 23),
        minute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59)
    )

    fun saveReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        val clean = ReminderSettings(
            enabled = enabled,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59)
        )
        prefs.edit()
            .putBoolean(KEY_REMINDER_ENABLED, clean.enabled)
            .putInt(KEY_REMINDER_HOUR, clean.hour)
            .putInt(KEY_REMINDER_MINUTE, clean.minute)
            .apply()
        _reminderSettings.value = clean
    }

    private fun loadNativeAudioBaseUrl(): String =
        prefs.getString(KEY_NATIVE_AUDIO_BASE_URL, DEFAULT_NATIVE_AUDIO_BASE_URL)
            ?.trim()
            ?.ifBlank { DEFAULT_NATIVE_AUDIO_BASE_URL }
            ?: DEFAULT_NATIVE_AUDIO_BASE_URL

    companion object {
        private const val DEFAULT_NATIVE_AUDIO_BASE_URL =
            "https://github.com/zimamkhoirulirsad-coder/KitsuneGO/releases/download/irodori-audio-v1"
    }

    fun saveNativeAudioBaseUrl(url: String) {
        val cleaned = url.trim().trimEnd('/')
        prefs.edit().putString(KEY_NATIVE_AUDIO_BASE_URL, cleaned).apply()
        _nativeAudioBaseUrl.value = cleaned
    }

    private fun loadThemeMode(): AppThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        return AppThemeMode.entries.firstOrNull { it.name == saved } ?: AppThemeMode.SYSTEM
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }
}
