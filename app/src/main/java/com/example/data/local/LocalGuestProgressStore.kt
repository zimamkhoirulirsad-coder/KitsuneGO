package com.example.data.local

import android.content.Context
import com.example.data.anki.CardSrsProgress
import com.example.data.anki.FlashcardDeck
import com.example.data.anki.FlashcardItem
import com.example.data.firebase.AdminUserDetail
import com.example.data.firebase.CardMastery
import com.example.data.firebase.CloudAnnouncement
import com.example.data.firebase.CloudCustomCard
import com.example.data.firebase.CloudCustomDeck
import com.example.data.firebase.CloudDailyActivity
import com.example.data.firebase.CloudGlobalCard
import com.example.data.firebase.CloudGlobalDeck
import com.example.data.firebase.KaiwaLog
import com.example.data.firebase.KitsuneProgressStore
import com.example.data.firebase.LeaderboardEntry
import com.example.data.firebase.SenseiMemoryProfile
import com.example.data.firebase.TryoutLog
import com.example.data.firebase.UnitProgress
import com.example.data.firebase.UserProfile
import com.example.data.firebase.WeeklyQuestClaim
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val GUEST_PREFS = "kitsunego_guest_profile_store"
private const val GUEST_UID = "guest_local"

/**
 * Purely device-local implementation of [KitsuneProgressStore] for Guest Mode.
 * Never performs any Firestore or Firebase Auth operations; all guest progress
 * (profile, XP, streak, quests, tryout history) stays strictly on-device while
 * flashcard decks, cards, and SRS states are stored in AnkiStorage(userId = "guest_local").
 */
class LocalGuestProgressStore(context: Context) : KitsuneProgressStore {

    private val prefs = context.applicationContext.getSharedPreferences(GUEST_PREFS, Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    private val _tryoutLogs = MutableStateFlow<List<TryoutLog>>(emptyList())
    private val _weeklyClaims = MutableStateFlow(loadWeeklyClaims())
    private val _kaiwaLogs = MutableStateFlow(loadKaiwaLogs())
    private val _senseiMemory = MutableStateFlow(loadSenseiMemory())

    private fun todayDateString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun loadProfile(): UserProfile {
        val focusRaw = prefs.getString("focusCategories", "IRODORI,KOTOBA").orEmpty()
        val focusList = focusRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return UserProfile(
            id = GUEST_UID,
            userId = GUEST_UID,
            displayName = prefs.getString("displayName", "Tamu Kitsune").orEmpty().ifBlank { "Tamu Kitsune" },
            email = "",
            xp = prefs.getInt("xp", 0),
            gems = prefs.getInt("gems", 50),
            hearts = prefs.getInt("hearts", 5),
            streakCount = prefs.getInt("streakCount", 1),
            todayXp = prefs.getInt("todayXp", 0),
            dailyGoalXp = prefs.getInt("dailyGoalXp", 100),
            lastStudyDate = prefs.getString("lastStudyDate", todayDateString()).orEmpty(),
            showFurigana = prefs.getBoolean("showFurigana", true),
            showRomaji = prefs.getBoolean("showRomaji", true),
            onboardingCompleted = prefs.getBoolean("onboardingCompleted", false),
            learningGoal = prefs.getString("learningGoal", "WORK_IRODORI").orEmpty(),
            japaneseLevel = prefs.getString("japaneseLevel", "BASIC_KANA").orEmpty(),
            focusCategories = focusList,
            dailyCardGoal = prefs.getInt("dailyCardGoal", 20),
            recommendedDeckId = prefs.getString("recommendedDeckId", "").orEmpty()
        )
    }

    private fun persistProfile(p: UserProfile) {
        prefs.edit()
            .putString("displayName", p.displayName)
            .putInt("xp", p.xp)
            .putInt("gems", p.gems)
            .putInt("hearts", p.hearts)
            .putInt("streakCount", p.streakCount)
            .putInt("todayXp", p.todayXp)
            .putInt("dailyGoalXp", p.dailyGoalXp)
            .putString("lastStudyDate", p.lastStudyDate)
            .putBoolean("showFurigana", p.showFurigana)
            .putBoolean("showRomaji", p.showRomaji)
            .putBoolean("onboardingCompleted", p.onboardingCompleted)
            .putString("learningGoal", p.learningGoal)
            .putString("japaneseLevel", p.japaneseLevel)
            .putString("focusCategories", p.focusCategories.joinToString(","))
            .putInt("dailyCardGoal", p.dailyCardGoal)
            .putString("recommendedDeckId", p.recommendedDeckId)
            .apply()
        _profile.value = p
    }

    private fun loadWeeklyClaims(): List<WeeklyQuestClaim> {
        val raw = prefs.getStringSet("weeklyClaims", emptySet()).orEmpty()
        return raw.mapNotNull { token ->
            val parts = token.split("|")
            if (parts.size >= 4) {
                WeeklyQuestClaim(
                    id = "${parts[0]}_${parts[1]}",
                    userId = GUEST_UID,
                    weekKey = parts[0],
                    questId = parts[1],
                    rewardXp = parts[2].toIntOrNull() ?: 0,
                    rewardGems = parts[3].toIntOrNull() ?: 0
                )
            } else null
        }
    }

    override suspend fun ensureUserProfileInitialized(): Result<UserProfile> {
        val p = _profile.value
        persistProfile(p)
        return Result.success(p)
    }

    override fun observeUserProfile(): Flow<UserProfile?> = _profile.asStateFlow()
    override fun observeUnitProgress(): Flow<List<UnitProgress>> = flowOf(emptyList())
    override fun observeCardMastery(): Flow<List<CardMastery>> = flowOf(emptyList())
    override fun observeCustomDecks(): Flow<List<CloudCustomDeck>> = flowOf(emptyList())
    override fun observeCustomCards(): Flow<List<CloudCustomCard>> = flowOf(emptyList())
    override fun observeDailyActivity(): Flow<List<CloudDailyActivity>> = flowOf(emptyList())
    override fun observeKaiwaLogs(): Flow<List<KaiwaLog>> = _kaiwaLogs.asStateFlow()
    override fun observeSenseiMemory(): Flow<SenseiMemoryProfile?> = _senseiMemory.asStateFlow()

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotBlank()) add(s)
            }
        }
    }

    private fun loadKaiwaLogs(): List<KaiwaLog> {
        val raw = prefs.getString("guest_kaiwa_logs_v2", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        KaiwaLog(
                            id = o.optString("id"),
                            userId = GUEST_UID,
                            scenarioId = o.optString("scenarioId"),
                            scenarioTitle = o.optString("scenarioTitle"),
                            mode = o.optString("mode", "voice_tektok"),
                            score = o.optInt("score", 0),
                            xpEarned = o.optInt("xpEarned", 0),
                            summary = o.optString("summary"),
                            transcriptJson = o.optString("transcriptJson"),
                            senseiTakeaway = o.optString("senseiTakeaway"),
                            focusTopics = jsonArrayToList(o.optJSONArray("focusTopics")),
                            weakPoints = jsonArrayToList(o.optJSONArray("weakPoints")),
                            turnsCount = o.optInt("turnsCount", 0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistKaiwaLogs(logs: List<KaiwaLog>) {
        val arr = JSONArray()
        logs.take(25).forEach { log ->
            arr.put(
                JSONObject().apply {
                    put("id", log.id)
                    put("scenarioId", log.scenarioId)
                    put("scenarioTitle", log.scenarioTitle)
                    put("mode", log.mode)
                    put("score", log.score)
                    put("xpEarned", log.xpEarned)
                    put("summary", log.summary)
                    put("transcriptJson", log.transcriptJson)
                    put("senseiTakeaway", log.senseiTakeaway)
                    put("focusTopics", JSONArray(log.focusTopics))
                    put("weakPoints", JSONArray(log.weakPoints))
                    put("turnsCount", log.turnsCount)
                }
            )
        }
        prefs.edit().putString("guest_kaiwa_logs_v2", arr.toString()).apply()
    }

    private fun loadSenseiMemory(): SenseiMemoryProfile? {
        val raw = prefs.getString("guest_sensei_memory_v1", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            SenseiMemoryProfile(
                id = "profile",
                userId = GUEST_UID,
                coachSummary = o.optString("coachSummary"),
                strengths = jsonArrayToList(o.optJSONArray("strengths")),
                weakAreas = jsonArrayToList(o.optJSONArray("weakAreas")),
                recommendedNextTopic = o.optString("recommendedNextTopic"),
                recommendedScenarioId = o.optString("recommendedScenarioId"),
                practicedTopics = jsonArrayToList(o.optJSONArray("practicedTopics")),
                totalVoiceSessions = o.optInt("totalVoiceSessions", 0),
                totalVoiceTurns = o.optInt("totalVoiceTurns", 0)
            )
        }.getOrNull()
    }

    private fun persistSenseiMemory(memory: SenseiMemoryProfile) {
        val o = JSONObject().apply {
            put("coachSummary", memory.coachSummary)
            put("strengths", JSONArray(memory.strengths))
            put("weakAreas", JSONArray(memory.weakAreas))
            put("recommendedNextTopic", memory.recommendedNextTopic)
            put("recommendedScenarioId", memory.recommendedScenarioId)
            put("practicedTopics", JSONArray(memory.practicedTopics))
            put("totalVoiceSessions", memory.totalVoiceSessions)
            put("totalVoiceTurns", memory.totalVoiceTurns)
        }
        prefs.edit().putString("guest_sensei_memory_v1", o.toString()).apply()
    }

    override suspend fun saveOnboardingProfile(
        displayName: String,
        learningGoal: String,
        japaneseLevel: String,
        focusCategories: List<String>,
        dailyCardGoal: Int,
        recommendedDeckId: String,
        showFurigana: Boolean,
        showRomaji: Boolean
    ): Result<Unit> {
        val safeName = displayName.trim().take(80).ifBlank { "Tamu Kitsune" }
        val safeCardGoal = dailyCardGoal.coerceIn(5, 200)
        val updated = _profile.value.copy(
            displayName = safeName,
            learningGoal = learningGoal,
            japaneseLevel = japaneseLevel,
            focusCategories = focusCategories,
            dailyCardGoal = safeCardGoal,
            dailyGoalXp = (safeCardGoal * 5).coerceIn(10, 500),
            recommendedDeckId = recommendedDeckId.take(64),
            showFurigana = showFurigana,
            showRomaji = showRomaji,
            onboardingCompleted = true
        )
        persistProfile(updated)
        return Result.success(Unit)
    }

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
            xp = (base.xp + xpDelta).coerceAtLeast(0),
            gems = (base.gems + gemsDelta).coerceAtLeast(0),
            hearts = (heartsRemaining ?: base.hearts).coerceIn(0, 5),
            streakCount = newStreak,
            todayXp = newTodayXp,
            lastStudyDate = today
        )
        persistProfile(updated)
        return Result.success(Unit)
    }

    override suspend fun recordUnitCompletion(
        unitId: String,
        lessonId: String,
        scorePercent: Int,
        existing: UnitProgress?
    ): Result<Unit> = Result.success(Unit)

    override suspend fun recordCardReview(
        cardId: String,
        cardType: String,
        remembered: Boolean,
        confidenceStep: Int,
        existing: CardMastery?
    ): Result<Unit> = Result.success(Unit)

    override suspend fun syncCardSrsProgress(
        cardId: String,
        cardType: String,
        progress: CardSrsProgress,
        existing: CardMastery?
    ): Result<Unit> = Result.success(Unit)

    override suspend fun deleteCardSrsProgress(cardId: String): Result<Unit> = Result.success(Unit)
    override suspend fun saveCustomDeck(deck: FlashcardDeck, isExisting: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun deleteCustomDeck(deckId: String): Result<Unit> = Result.success(Unit)
    override suspend fun saveCustomCard(card: FlashcardItem, isExisting: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun deleteCustomCard(cardId: String): Result<Unit> = Result.success(Unit)
    override suspend fun syncDailyActivity(dateKey: String, reviewCount: Int, existsInCloud: Boolean): Result<Unit> = Result.success(Unit)

    override suspend fun saveKaiwaLog(
        scenarioId: String,
        mode: String,
        score: Int,
        xpEarned: Int,
        summary: String,
        scenarioTitle: String,
        transcriptJson: String,
        senseiTakeaway: String,
        focusTopics: List<String>,
        weakPoints: List<String>,
        turnsCount: Int
    ): Result<Unit> {
        val log = KaiwaLog(
            id = "guest_kaiwa_${System.currentTimeMillis()}",
            userId = GUEST_UID,
            scenarioId = scenarioId,
            scenarioTitle = scenarioTitle,
            mode = mode,
            score = score,
            xpEarned = xpEarned,
            summary = summary,
            transcriptJson = transcriptJson,
            senseiTakeaway = senseiTakeaway,
            focusTopics = focusTopics,
            weakPoints = weakPoints,
            turnsCount = turnsCount
        )
        val updated = (listOf(log) + _kaiwaLogs.value).take(25)
        _kaiwaLogs.value = updated
        persistKaiwaLogs(updated)
        return Result.success(Unit)
    }

    override suspend fun saveSenseiMemory(
        memory: SenseiMemoryProfile,
        existsInCloud: Boolean
    ): Result<Unit> {
        val normalized = memory.copy(id = "profile", userId = GUEST_UID)
        _senseiMemory.value = normalized
        persistSenseiMemory(normalized)
        return Result.success(Unit)
    }

    override suspend fun updatePreferences(
        showFurigana: Boolean,
        showRomaji: Boolean,
        dailyGoalXp: Int,
        dailyCardGoal: Int?
    ): Result<Unit> {
        val base = _profile.value
        persistProfile(
            base.copy(
                showFurigana = showFurigana,
                showRomaji = showRomaji,
                dailyGoalXp = dailyGoalXp.coerceIn(10, 500),
                dailyCardGoal = (dailyCardGoal ?: base.dailyCardGoal).coerceIn(5, 200)
            )
        )
        return Result.success(Unit)
    }

    override suspend fun refillHeartsWithGems(currentProfile: UserProfile, cost: Int): Result<Unit> {
        val base = _profile.value
        if (base.gems < cost) return Result.failure(IllegalStateException("Koban tidak cukup"))
        persistProfile(base.copy(gems = base.gems - cost, hearts = 5))
        return Result.success(Unit)
    }

    override fun observeTryoutLogs(): Flow<List<TryoutLog>> = _tryoutLogs.asStateFlow()
    override fun observeWeeklyQuestClaims(): Flow<List<WeeklyQuestClaim>> = _weeklyClaims.asStateFlow()
    override fun observeActiveAnnouncements(): Flow<List<CloudAnnouncement>> = flowOf(emptyList())
    override fun observeGlobalDecks(): Flow<List<CloudGlobalDeck>> = flowOf(emptyList())
    override fun observeGlobalCards(): Flow<List<CloudGlobalCard>> = flowOf(emptyList())
    override fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flowOf(emptyList())

    override suspend fun saveTryoutLog(
        examType: String,
        scorePercent: Int,
        correctCount: Int,
        totalQuestions: Int,
        passed: Boolean,
        durationSeconds: Int,
        xpEarned: Int,
        vocabPercent: Int,
        grammarPercent: Int,
        listeningPercent: Int,
        weakestSection: String
    ): Result<Unit> {
        val log = TryoutLog(
            id = "guest_tryout_${System.currentTimeMillis()}",
            userId = GUEST_UID,
            examType = examType,
            scorePercent = scorePercent,
            correctCount = correctCount,
            totalQuestions = totalQuestions,
            passed = passed,
            durationSeconds = durationSeconds,
            xpEarned = xpEarned,
            vocabPercent = vocabPercent,
            grammarPercent = grammarPercent,
            listeningPercent = listeningPercent,
            weakestSection = weakestSection
        )
        _tryoutLogs.value = (listOf(log) + _tryoutLogs.value).take(20)
        return Result.success(Unit)
    }

    override suspend fun claimWeeklyQuest(
        weekKey: String,
        questId: String,
        rewardXp: Int,
        rewardGems: Int
    ): Result<Unit> {
        val token = "$weekKey|$questId|$rewardXp|$rewardGems"
        val currentSet = prefs.getStringSet("weeklyClaims", emptySet()).orEmpty().toMutableSet()
        currentSet.add(token)
        prefs.edit().putStringSet("weeklyClaims", currentSet).apply()
        _weeklyClaims.value = loadWeeklyClaims()
        return Result.success(Unit)
    }

    override suspend fun upsertLeaderboardEntry(
        profile: UserProfile,
        masteredCount: Int,
        weeklyXpDelta: Int,
        weekKey: String,
        existingEntry: LeaderboardEntry?
    ): Result<Unit> = Result.success(Unit)

    override fun isCurrentUserAdmin(): Boolean = false
    override fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flowOf(emptyList())
    override fun observeAllAnnouncementsForAdmin(): Flow<List<CloudAnnouncement>> = flowOf(emptyList())
    override suspend fun fetchAdminUserDetail(targetUserId: String): Result<AdminUserDetail> =
        Result.failure(IllegalStateException("Mode Tamu tidak memiliki akses admin"))

    override suspend fun createAnnouncement(title: String, message: String, accent: String): Result<Unit> =
        Result.failure(IllegalStateException("Mode Tamu tidak memiliki akses admin"))
    override suspend fun setAnnouncementActive(announcementId: String, active: Boolean): Result<Unit> =
        Result.failure(IllegalStateException("Mode Tamu tidak memiliki akses admin"))
    override suspend fun deleteAnnouncement(announcementId: String): Result<Unit> =
        Result.failure(IllegalStateException("Mode Tamu tidak memiliki akses admin"))
    override suspend fun saveGlobalDeck(
        deckId: String?,
        title: String,
        subtitle: String,
        category: String,
        levelBadge: String,
        accent: String
    ): Result<String> = Result.failure(IllegalStateException("Mode Tamu tidak memiliki akses admin"))
    override suspend fun deleteGlobalDeck(deckId: String): Result<Unit> =
        Result.failure(IllegalStateException("Mode Tamu tidak memiliki akses admin"))
    override suspend fun saveGlobalCard(
        cardId: String?,
        deckId: String,
        category: String,
        front: String,
        reading: String,
        romaji: String,
        meaningId: String,
        onyomi: String,
        kunyomi: String,
        exampleJp: String,
        exampleId: String,
        noteId: String
    ): Result<Unit> = Result.failure(IllegalStateException("Mode Tamu tidak memiliki akses admin"))
    override suspend fun deleteGlobalCard(cardId: String): Result<Unit> =
        Result.failure(IllegalStateException("Mode Tamu tidak memiliki akses admin"))
}
