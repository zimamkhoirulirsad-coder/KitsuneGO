package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.data.anki.DeckCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val ASSIST_PREFS = "kitsunego_assist_prefs"
private const val KEY_REMINDER_ENABLED = "streak_reminder_enabled"
private const val KEY_REMINDER_HOUR = "streak_reminder_hour"
private const val KEY_REMINDER_MINUTE = "streak_reminder_minute"
private const val KEY_THEME_MODE = "app_theme_mode"
private const val KEY_SOUND_EFFECTS_ENABLED = "sound_effects_enabled"
private const val KEY_GUEST_MODE_ENABLED = "guest_mode_enabled"

private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
private const val KEY_ONBOARDING_NICKNAME = "onboarding_nickname"
private const val KEY_ONBOARDING_GOAL = "onboarding_goal"
private const val KEY_ONBOARDING_LEVEL = "onboarding_level"
private const val KEY_ONBOARDING_FOCUS = "onboarding_focus_categories"
private const val KEY_ONBOARDING_DAILY_GOAL = "onboarding_daily_goal"
private const val KEY_ONBOARDING_FURIGANA = "onboarding_prefer_furigana"
private const val KEY_ONBOARDING_ROMAJI = "onboarding_prefer_romaji"
private const val KEY_ONBOARDING_WANTS_REMINDER = "onboarding_wants_reminder"
private const val KEY_ONBOARDING_REMINDER_HOUR = "onboarding_reminder_hour"
private const val KEY_ONBOARDING_REMINDER_MINUTE = "onboarding_reminder_minute"

private const val KEY_GEMINI_LIVE_API_KEY = "gemini_live_api_key"
private const val KEY_GEMINI_LIVE_MODEL = "gemini_live_model"
private const val KEY_GEMINI_LIVE_VOICE = "gemini_live_voice"

val GEMINI_LIVE_VOICES: List<String> = listOf("Gacrux")

const val DEFAULT_GEMINI_LIVE_MODEL = "gemini-4-live"
const val DEFAULT_GEMINI_LIVE_VOICE = "Gacrux"

private val LEGACY_GEMINI_LIVE_MODELS: Set<String> = setOf(
    "gemini-live-2.5-flash-preview",
    "gemini-live-2.5-flash",
    "gemini-2.0-flash-live-001",
    "gemini-2.5-flash-preview-native-audio-dialog",
    "gemini-2.5-flash-native-audio-preview-09-2025",
    "gemini-2.5-flash-native-audio-latest"
)

fun normalizeGeminiLiveModel(raw: String?): String {
    val clean = raw.orEmpty().trim().removePrefix("models/")
    return if (clean.isBlank() || clean in LEGACY_GEMINI_LIVE_MODELS || clean != DEFAULT_GEMINI_LIVE_MODEL) {
        DEFAULT_GEMINI_LIVE_MODEL
    } else {
        clean
    }
}

fun normalizeGeminiLiveVoice(raw: String?): String {
    return DEFAULT_GEMINI_LIVE_VOICE
}

@Immutable
data class LiveKaiwaSettings(
    val apiKey: String = "",
    val model: String = DEFAULT_GEMINI_LIVE_MODEL,
    val voice: String = DEFAULT_GEMINI_LIVE_VOICE
) {
    val hasApiKey: Boolean get() = apiKey.isNotBlank()
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Immutable
data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 19,
    val minute: Int = 0
)

enum class LearningGoal(
    val title: String,
    val subtitle: String,
    val badge: String
) {
    WORK_IRODORI(
        title = "Kerja & Hidup di Jepang",
        subtitle = "Fokus kosakata Irodori 入門, percakapan kerja & aktivitas harian",
        badge = "Irodori / SSW"
    ),
    JLPT_PREP(
        title = "Persiapan Ujian JLPT N5–N4",
        subtitle = "Kuasai Kanji, Kotoba, dan pola Bunpou inti secara terstruktur",
        badge = "JLPT N5–N4"
    ),
    FROM_ZERO(
        title = "Pemula Total dari Nol",
        subtitle = "Mulai bertahap dari Hiragana, Katakana, dan ungkapan dasar",
        badge = "Mulai dari 0"
    ),
    HOBBY_TRAVEL(
        title = "Hobi, Anime & Traveling",
        subtitle = "Hafal kotoba populer, makanan, transportasi, dan belanja",
        badge = "Hobi & Wisata"
    )
}

enum class JapaneseLevel(
    val title: String,
    val subtitle: String,
    val shortLabel: String,
    val defaultFurigana: Boolean,
    val defaultRomaji: Boolean
) {
    ABSOLUTE_BEGINNER(
        title = "Baru Mulai (Belum hafal Kana)",
        subtitle = "Tampilkan Furigana & Romaji agar mudah membaca setiap kartu",
        shortLabel = "Pemula 0",
        defaultFurigana = true,
        defaultRomaji = true
    ),
    BASIC_KANA(
        title = "Bisa Baca Hiragana / Katakana",
        subtitle = "Tampilkan Furigana tanpa Romaji supaya mata makin terbiasa",
        shortLabel = "Dasar Kana",
        defaultFurigana = true,
        defaultRomaji = false
    ),
    JLPT_N5(
        title = "Level Dasar (JLPT N5 / Irodori)",
        subtitle = "Fokus memperkaya Kanji, Kotoba harian, dan pola kalimat",
        shortLabel = "JLPT N5",
        defaultFurigana = true,
        defaultRomaji = false
    ),
    INTERMEDIATE_N4(
        title = "Menengah (N4 / Mode Tantangan)",
        subtitle = "Sembunyikan Furigana & Romaji di depan kartu untuk uji ingatan murni",
        shortLabel = "Menengah N4",
        defaultFurigana = false,
        defaultRomaji = false
    )
}

@Immutable
data class UserOnboardingProfile(
    val completed: Boolean = false,
    val nickname: String = "",
    val goal: LearningGoal = LearningGoal.WORK_IRODORI,
    val level: JapaneseLevel = JapaneseLevel.BASIC_KANA,
    val focusCategories: Set<DeckCategory> = setOf(DeckCategory.IRODORI, DeckCategory.KOTOBA),
    val dailyCardGoal: Int = 20,
    val preferFurigana: Boolean = true,
    val preferRomaji: Boolean = false,
    val wantsReminder: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0
) {
    val recommendedDeckId: String
        get() = when {
            level == JapaneseLevel.ABSOLUTE_BEGINNER ||
                (DeckCategory.KANA in focusCategories && goal == LearningGoal.FROM_ZERO) ->
                "deck_hiragana"
            goal == LearningGoal.WORK_IRODORI && DeckCategory.IRODORI in focusCategories ->
                "deck_irodori_01"
            level == JapaneseLevel.INTERMEDIATE_N4 && DeckCategory.KANJI in focusCategories ->
                "deck_kanji_n4"
            level == JapaneseLevel.INTERMEDIATE_N4 ->
                "deck_kotoba_n4"
            goal == LearningGoal.JLPT_PREP && DeckCategory.KANJI in focusCategories ->
                "deck_kanji_n5"
            goal == LearningGoal.JLPT_PREP && DeckCategory.BUNPOU in focusCategories ->
                "deck_bunpou"
            DeckCategory.IRODORI in focusCategories ->
                "deck_irodori_01"
            DeckCategory.KANJI in focusCategories ->
                "deck_kanji_n5"
            DeckCategory.BUNPOU in focusCategories ->
                "deck_bunpou"
            DeckCategory.KANA in focusCategories ->
                "deck_hiragana"
            else ->
                "deck_kotoba_n5"
        }

    val recommendedDeckLabel: String
        get() = when (recommendedDeckId) {
            "deck_hiragana" -> "Hiragana Lengkap (あ–ん)"
            "deck_irodori_01" -> "Irodori 入門 • Bab 1"
            "deck_kanji_n4" -> "Kanji JLPT N4 Menengah"
            "deck_kotoba_n4" -> "Kotoba N4 Kehidupan & Kerja"
            "deck_kanji_n5" -> "Kanji JLPT N5 Dasar"
            "deck_bunpou" -> "Bunpou & Pola Kalimat N5–N4"
            else -> "Kotoba N5 Esensial"
        }

    val estimatedMinutesLabel: String
        get() = when {
            dailyCardGoal <= 10 -> "~3 menit / hari"
            dailyCardGoal <= 20 -> "~7 menit / hari"
            dailyCardGoal <= 35 -> "~12 menit / hari"
            else -> "~18 menit / hari"
        }
}

/**
 * Local preferences store for app theme mode, daily SRS review reminders,
 * and interactive onboarding personalization profile.
 */
class LearningAssistPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(ASSIST_PREFS, Context.MODE_PRIVATE)

    private val _reminderSettings = MutableStateFlow(loadReminderSettings())
    val reminderSettings: StateFlow<ReminderSettings> = _reminderSettings.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _soundEffectsEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND_EFFECTS_ENABLED, true))
    val soundEffectsEnabled: StateFlow<Boolean> = _soundEffectsEnabled.asStateFlow()

    private val _isGuestMode = MutableStateFlow(prefs.getBoolean(KEY_GUEST_MODE_ENABLED, false))
    val isGuestMode: StateFlow<Boolean> = _isGuestMode.asStateFlow()

    private val _onboardingProfile = MutableStateFlow(loadOnboardingProfile())
    val onboardingProfile: StateFlow<UserOnboardingProfile> = _onboardingProfile.asStateFlow()

    private val _liveKaiwaSettings = MutableStateFlow(loadLiveKaiwaSettings())
    val liveKaiwaSettings: StateFlow<LiveKaiwaSettings> = _liveKaiwaSettings.asStateFlow()

    private fun loadLiveKaiwaSettings(): LiveKaiwaSettings {
        val rawKey = prefs.getString(KEY_GEMINI_LIVE_API_KEY, "").orEmpty().trim()
        val rawModel = prefs.getString(KEY_GEMINI_LIVE_MODEL, null)
        val rawVoice = prefs.getString(KEY_GEMINI_LIVE_VOICE, null)
        val migratedModel = normalizeGeminiLiveModel(rawModel)
        val migratedVoice = normalizeGeminiLiveVoice(rawVoice)
        if (rawModel != migratedModel || rawVoice != migratedVoice) {
            prefs.edit()
                .putString(KEY_GEMINI_LIVE_MODEL, migratedModel)
                .putString(KEY_GEMINI_LIVE_VOICE, migratedVoice)
                .apply()
        }
        return LiveKaiwaSettings(
            apiKey = rawKey,
            model = migratedModel,
            voice = migratedVoice
        )
    }

    fun saveLiveKaiwaSettings(
        apiKey: String,
        model: String = DEFAULT_GEMINI_LIVE_MODEL,
        voice: String = DEFAULT_GEMINI_LIVE_VOICE
    ) {
        val clean = LiveKaiwaSettings(
            apiKey = apiKey.trim(),
            model = normalizeGeminiLiveModel(model),
            voice = normalizeGeminiLiveVoice(voice)
        )
        prefs.edit()
            .putString(KEY_GEMINI_LIVE_API_KEY, clean.apiKey)
            .putString(KEY_GEMINI_LIVE_MODEL, clean.model)
            .putString(KEY_GEMINI_LIVE_VOICE, clean.voice)
            .apply()
        _liveKaiwaSettings.value = clean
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

    private fun loadThemeMode(): AppThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        return AppThemeMode.entries.firstOrNull { it.name == saved } ?: AppThemeMode.SYSTEM
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun saveSoundEffectsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_EFFECTS_ENABLED, enabled).apply()
        _soundEffectsEnabled.value = enabled
    }

    fun setGuestMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GUEST_MODE_ENABLED, enabled).apply()
        _isGuestMode.value = enabled
    }

    private fun loadOnboardingProfile(): UserOnboardingProfile {
        val completed = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        val nickname = prefs.getString(KEY_ONBOARDING_NICKNAME, "").orEmpty()
        val goalName = prefs.getString(KEY_ONBOARDING_GOAL, LearningGoal.WORK_IRODORI.name)
        val levelName = prefs.getString(KEY_ONBOARDING_LEVEL, JapaneseLevel.BASIC_KANA.name)
        val focusRaw = prefs.getString(KEY_ONBOARDING_FOCUS, "IRODORI,KOTOBA").orEmpty()
        val parsedFocus = focusRaw
            .split(",")
            .mapNotNull { token -> DeckCategory.entries.firstOrNull { it.name == token.trim() } }
            .filter { it != DeckCategory.CUSTOM }
            .toSet()
            .ifEmpty { setOf(DeckCategory.IRODORI, DeckCategory.KOTOBA) }

        return UserOnboardingProfile(
            completed = completed,
            nickname = nickname,
            goal = LearningGoal.entries.firstOrNull { it.name == goalName } ?: LearningGoal.WORK_IRODORI,
            level = JapaneseLevel.entries.firstOrNull { it.name == levelName } ?: JapaneseLevel.BASIC_KANA,
            focusCategories = parsedFocus,
            dailyCardGoal = prefs.getInt(KEY_ONBOARDING_DAILY_GOAL, 20).coerceIn(10, 100),
            preferFurigana = prefs.getBoolean(KEY_ONBOARDING_FURIGANA, true),
            preferRomaji = prefs.getBoolean(KEY_ONBOARDING_ROMAJI, false),
            wantsReminder = prefs.getBoolean(KEY_ONBOARDING_WANTS_REMINDER, false),
            reminderHour = prefs.getInt(KEY_ONBOARDING_REMINDER_HOUR, 20).coerceIn(0, 23),
            reminderMinute = prefs.getInt(KEY_ONBOARDING_REMINDER_MINUTE, 0).coerceIn(0, 59)
        )
    }

    fun saveOnboardingProfile(profile: UserOnboardingProfile) {
        val clean = profile.copy(
            completed = true,
            nickname = profile.nickname.trim().take(40),
            focusCategories = profile.focusCategories
                .filter { it != DeckCategory.CUSTOM }
                .toSet()
                .ifEmpty { setOf(DeckCategory.IRODORI) },
            dailyCardGoal = profile.dailyCardGoal.coerceIn(10, 100),
            reminderHour = profile.reminderHour.coerceIn(0, 23),
            reminderMinute = profile.reminderMinute.coerceIn(0, 59)
        )
        prefs.edit()
            .putBoolean(KEY_ONBOARDING_COMPLETED, true)
            .putString(KEY_ONBOARDING_NICKNAME, clean.nickname)
            .putString(KEY_ONBOARDING_GOAL, clean.goal.name)
            .putString(KEY_ONBOARDING_LEVEL, clean.level.name)
            .putString(KEY_ONBOARDING_FOCUS, clean.focusCategories.joinToString(",") { it.name })
            .putInt(KEY_ONBOARDING_DAILY_GOAL, clean.dailyCardGoal)
            .putBoolean(KEY_ONBOARDING_FURIGANA, clean.preferFurigana)
            .putBoolean(KEY_ONBOARDING_ROMAJI, clean.preferRomaji)
            .putBoolean(KEY_ONBOARDING_WANTS_REMINDER, clean.wantsReminder)
            .putInt(KEY_ONBOARDING_REMINDER_HOUR, clean.reminderHour)
            .putInt(KEY_ONBOARDING_REMINDER_MINUTE, clean.reminderMinute)
            .apply()
        _onboardingProfile.value = clean
    }
}
