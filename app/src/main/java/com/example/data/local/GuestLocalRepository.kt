package com.example.data.local

import android.content.Context
import com.example.data.firebase.CardMastery
import com.example.data.firebase.KaiwaLog
import com.example.data.firebase.KitsuneProgressStore
import com.example.data.firebase.UnitProgress
import com.example.data.firebase.UserProfile
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val PREFS_NAME = "kitsunego_guest_store"
private const val KEY_PROFILE = "guest_profile"
private const val KEY_UNITS = "guest_units"
private const val KEY_CARDS = "guest_cards"
private const val KEY_KAIWA_LOGS = "guest_kaiwa_logs"
private const val GUEST_UID = "guest_local"

/**
 * Device-local progress store for Guest mode.
 * Stores progress in SharedPreferences so guests can immediately explore KitsuneGo
 * without touching Firebase Firestore or anonymous authentication.
 */
class GuestLocalRepository(context: Context) : KitsuneProgressStore {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    private val _units = MutableStateFlow(loadUnits())
    private val _cards = MutableStateFlow(loadCards())
    private val _kaiwaLogs = MutableStateFlow(loadKaiwaLogs())

    private fun todayDateString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    override suspend fun ensureUserProfileInitialized(): Result<UserProfile> {
        val current = _profile.value
        saveProfile(current)
        return Result.success(current)
    }

    override fun observeUserProfile(): Flow<UserProfile?> = _profile.asStateFlow()

    override fun observeUnitProgress(): Flow<List<UnitProgress>> = _units.asStateFlow()

    override fun observeCardMastery(): Flow<List<CardMastery>> = _cards.asStateFlow()

    override fun observeKaiwaLogs(): Flow<List<KaiwaLog>> = _kaiwaLogs.asStateFlow()

    override suspend fun awardXpAndGems(
        currentProfile: UserProfile,
        xpDelta: Int,
        gemsDelta: Int,
        heartsRemaining: Int?
    ): Result<Unit> {
        val today = todayDateString()
        val yesterday = yesterdayDateString()
        val base = _profile.value

        val newStreak = when (base.lastStudyDate) {
            today -> base.streakCount.coerceAtLeast(1)
            yesterday -> (base.streakCount + 1).coerceAtMost(10000)
            else -> 1
        }
        val newTodayXp = if (base.lastStudyDate == today) {
            (base.todayXp + xpDelta).coerceIn(0, 100000)
        } else {
            xpDelta.coerceIn(0, 100000)
        }
        val updated = base.copy(
            xp = (base.xp + xpDelta).coerceIn(0, 10000000),
            gems = (base.gems + gemsDelta).coerceIn(0, 1000000),
            hearts = (heartsRemaining ?: base.hearts).coerceIn(0, 5),
            streakCount = newStreak,
            todayXp = newTodayXp,
            lastStudyDate = today,
            updatedAt = Timestamp.now()
        )
        _profile.value = updated
        saveProfile(updated)
        return Result.success(Unit)
    }

    override suspend fun recordUnitCompletion(
        unitId: String,
        lessonId: String,
        scorePercent: Int,
        existing: UnitProgress?
    ): Result<Unit> {
        val safeScore = scorePercent.coerceIn(0, 100)
        val earnedStars = when {
            safeScore >= 90 -> 3
            safeScore >= 70 -> 2
            else -> 1
        }
        val currentList = _units.value
        val prev = existing ?: currentList.firstOrNull { it.unitId == unitId }
        val updatedEntry = if (prev == null) {
            UnitProgress(
                id = unitId,
                userId = GUEST_UID,
                unitId = unitId,
                lessonId = lessonId.take(64),
                completed = true,
                bestScore = safeScore,
                stars = earnedStars,
                attempts = 1,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        } else {
            prev.copy(
                completed = true,
                bestScore = maxOf(prev.bestScore, safeScore).coerceIn(0, 100),
                stars = maxOf(prev.stars, earnedStars).coerceIn(0, 3),
                attempts = (prev.attempts + 1).coerceAtMost(10000),
                updatedAt = Timestamp.now()
            )
        }
        val nextList = currentList.filterNot { it.unitId == unitId } + updatedEntry
        _units.value = nextList
        saveUnits(nextList)
        return Result.success(Unit)
    }

    override suspend fun recordCardReview(
        cardId: String,
        cardType: String,
        remembered: Boolean,
        confidenceStep: Int,
        existing: CardMastery?
    ): Result<Unit> {
        val currentList = _cards.value
        val prev = existing ?: currentList.firstOrNull { it.cardId == cardId }
        val prevLevel = prev?.masteryLevel ?: 0
        val nextLevel = (prevLevel + confidenceStep).coerceIn(0, 4)
        val nextReviewCount = ((prev?.reviewCount ?: 0) + 1).coerceAtMost(10000)
        val nextCorrectCount = ((prev?.correctCount ?: 0) + if (remembered) 1 else 0)
            .coerceAtMost(nextReviewCount)

        val updatedEntry = CardMastery(
            id = cardId,
            userId = GUEST_UID,
            cardId = cardId.take(64),
            cardType = cardType,
            masteryLevel = nextLevel,
            reviewCount = nextReviewCount,
            correctCount = nextCorrectCount,
            createdAt = prev?.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val nextList = currentList.filterNot { it.cardId == cardId } + updatedEntry
        _cards.value = nextList
        saveCards(nextList)
        return Result.success(Unit)
    }

    override suspend fun saveKaiwaLog(
        scenarioId: String,
        mode: String,
        score: Int,
        xpEarned: Int,
        summary: String
    ): Result<Unit> {
        val entry = KaiwaLog(
            id = UUID.randomUUID().toString(),
            userId = GUEST_UID,
            scenarioId = scenarioId.take(64),
            mode = mode,
            score = score.coerceIn(0, 100),
            xpEarned = xpEarned.coerceIn(0, 500),
            summary = summary.take(400),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val nextList = (listOf(entry) + _kaiwaLogs.value).take(30)
        _kaiwaLogs.value = nextList
        saveKaiwaLogs(nextList)
        return Result.success(Unit)
    }

    override suspend fun updatePreferences(
        showFurigana: Boolean,
        showRomaji: Boolean,
        dailyGoalXp: Int
    ): Result<Unit> {
        val updated = _profile.value.copy(
            showFurigana = showFurigana,
            showRomaji = showRomaji,
            dailyGoalXp = dailyGoalXp.coerceIn(10, 500),
            updatedAt = Timestamp.now()
        )
        _profile.value = updated
        saveProfile(updated)
        return Result.success(Unit)
    }

    override suspend fun refillHeartsWithGems(
        currentProfile: UserProfile,
        cost: Int
    ): Result<Unit> {
        val base = _profile.value
        if (base.gems < cost) {
            return Result.failure(IllegalStateException("Koban tidak mencukupi (butuh $cost Koban)."))
        }
        val updated = base.copy(
            gems = (base.gems - cost).coerceAtLeast(0),
            hearts = 5,
            updatedAt = Timestamp.now()
        )
        _profile.value = updated
        saveProfile(updated)
        return Result.success(Unit)
    }

    // --- Local Serialization Helpers ---

    private fun defaultGuestProfile(): UserProfile = UserProfile(
        id = GUEST_UID,
        userId = GUEST_UID,
        displayName = "Tamu Kitsune",
        xp = 0,
        gems = 50,
        hearts = 5,
        streakCount = 1,
        todayXp = 0,
        dailyGoalXp = 50,
        lastStudyDate = todayDateString(),
        showFurigana = true,
        showRomaji = true
    )

    private fun loadProfile(): UserProfile {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return defaultGuestProfile()
        return try {
            val obj = JSONObject(raw)
            UserProfile(
                id = GUEST_UID,
                userId = GUEST_UID,
                displayName = obj.optString("displayName", "Tamu Kitsune"),
                xp = obj.optInt("xp", 0),
                gems = obj.optInt("gems", 50),
                hearts = obj.optInt("hearts", 5),
                streakCount = obj.optInt("streakCount", 1),
                todayXp = obj.optInt("todayXp", 0),
                dailyGoalXp = obj.optInt("dailyGoalXp", 50),
                lastStudyDate = obj.optString("lastStudyDate", todayDateString()),
                showFurigana = obj.optBoolean("showFurigana", true),
                showRomaji = obj.optBoolean("showRomaji", true)
            )
        } catch (_: Exception) {
            defaultGuestProfile()
        }
    }

    private fun saveProfile(profile: UserProfile) {
        val obj = JSONObject().apply {
            put("displayName", profile.displayName)
            put("xp", profile.xp)
            put("gems", profile.gems)
            put("hearts", profile.hearts)
            put("streakCount", profile.streakCount)
            put("todayXp", profile.todayXp)
            put("dailyGoalXp", profile.dailyGoalXp)
            put("lastStudyDate", profile.lastStudyDate)
            put("showFurigana", profile.showFurigana)
            put("showRomaji", profile.showRomaji)
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
    }

    private fun loadUnits(): List<UnitProgress> {
        val raw = prefs.getString(KEY_UNITS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val unitId = obj.optString("unitId")
                    if (unitId.isNotBlank()) {
                        add(
                            UnitProgress(
                                id = unitId,
                                userId = GUEST_UID,
                                unitId = unitId,
                                lessonId = obj.optString("lessonId"),
                                completed = obj.optBoolean("completed", false),
                                bestScore = obj.optInt("bestScore", 0),
                                stars = obj.optInt("stars", 0),
                                attempts = obj.optInt("attempts", 0)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveUnits(list: List<UnitProgress>) {
        val arr = JSONArray()
        list.forEach { u ->
            arr.put(
                JSONObject().apply {
                    put("unitId", u.unitId)
                    put("lessonId", u.lessonId)
                    put("completed", u.completed)
                    put("bestScore", u.bestScore)
                    put("stars", u.stars)
                    put("attempts", u.attempts)
                }
            )
        }
        prefs.edit().putString(KEY_UNITS, arr.toString()).apply()
    }

    private fun loadCards(): List<CardMastery> {
        val raw = prefs.getString(KEY_CARDS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val cardId = obj.optString("cardId")
                    if (cardId.isNotBlank()) {
                        add(
                            CardMastery(
                                id = cardId,
                                userId = GUEST_UID,
                                cardId = cardId,
                                cardType = obj.optString("cardType", "kotoba"),
                                masteryLevel = obj.optInt("masteryLevel", 0),
                                reviewCount = obj.optInt("reviewCount", 0),
                                correctCount = obj.optInt("correctCount", 0)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCards(list: List<CardMastery>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("cardId", c.cardId)
                    put("cardType", c.cardType)
                    put("masteryLevel", c.masteryLevel)
                    put("reviewCount", c.reviewCount)
                    put("correctCount", c.correctCount)
                }
            )
        }
        prefs.edit().putString(KEY_CARDS, arr.toString()).apply()
    }

    private fun loadKaiwaLogs(): List<KaiwaLog> {
        val raw = prefs.getString(KEY_KAIWA_LOGS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        KaiwaLog(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            userId = GUEST_UID,
                            scenarioId = obj.optString("scenarioId"),
                            mode = obj.optString("mode", "pronunciation"),
                            score = obj.optInt("score", 0),
                            xpEarned = obj.optInt("xpEarned", 0),
                            summary = obj.optString("summary")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveKaiwaLogs(list: List<KaiwaLog>) {
        val arr = JSONArray()
        list.forEach { l ->
            arr.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("scenarioId", l.scenarioId)
                    put("mode", l.mode)
                    put("score", l.score)
                    put("xpEarned", l.xpEarned)
                    put("summary", l.summary)
                }
            )
        }
        prefs.edit().putString(KEY_KAIWA_LOGS, arr.toString()).apply()
    }
}
