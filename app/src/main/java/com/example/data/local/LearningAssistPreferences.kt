package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val ASSIST_PREFS = "kitsunego_assist_prefs"
private const val KEY_REMINDER_ENABLED = "streak_reminder_enabled"
private const val KEY_REMINDER_HOUR = "streak_reminder_hour"
private const val KEY_REMINDER_MINUTE = "streak_reminder_minute"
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
 * Local preferences store for app theme mode and daily SRS review reminder configuration.
 */
class LearningAssistPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(ASSIST_PREFS, Context.MODE_PRIVATE)

    private val _reminderSettings = MutableStateFlow(loadReminderSettings())
    val reminderSettings: StateFlow<ReminderSettings> = _reminderSettings.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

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

    private fun loadThemeMode(): AppThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        return AppThemeMode.entries.firstOrNull { it.name == saved } ?: AppThemeMode.SYSTEM
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }
}
