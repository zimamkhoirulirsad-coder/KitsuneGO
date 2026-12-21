package com.example.data.firebase

import com.example.data.anki.CardSrsProgress
import com.example.data.anki.FlashcardDeck
import com.example.data.anki.FlashcardItem
import kotlinx.coroutines.flow.Flow

/**
 * Contract for authenticated cloud learner progress storage in Firestore.
 * Every user signs in with Google so 100% of progress lives in the cloud database.
 */
interface KitsuneProgressStore {
    suspend fun ensureUserProfileInitialized(): Result<UserProfile>
    fun observeUserProfile(): Flow<UserProfile?>
    fun observeUnitProgress(): Flow<List<UnitProgress>>
    fun observeCardMastery(): Flow<List<CardMastery>>
    fun observeCustomDecks(): Flow<List<CloudCustomDeck>>
    fun observeCustomCards(): Flow<List<CloudCustomCard>>
    fun observeDailyActivity(): Flow<List<CloudDailyActivity>>
    fun observeKaiwaLogs(): Flow<List<KaiwaLog>>
    fun observeSenseiMemory(): Flow<SenseiMemoryProfile?>

    suspend fun saveOnboardingProfile(
        displayName: String,
        learningGoal: String,
        japaneseLevel: String,
        focusCategories: List<String>,
        dailyCardGoal: Int,
        recommendedDeckId: String,
        showFurigana: Boolean,
        showRomaji: Boolean
    ): Result<Unit>

    suspend fun awardXpAndGems(
        currentProfile: UserProfile,
        xpDelta: Int,
        gemsDelta: Int,
        heartsRemaining: Int? = null
    ): Result<Unit>

    suspend fun recordUnitCompletion(
        unitId: String,
        lessonId: String,
        scorePercent: Int,
        existing: UnitProgress?
    ): Result<Unit>

    suspend fun recordCardReview(
        cardId: String,
        cardType: String,
        remembered: Boolean,
        confidenceStep: Int,
        existing: CardMastery?
    ): Result<Unit>

    suspend fun syncCardSrsProgress(
        cardId: String,
        cardType: String,
        progress: CardSrsProgress,
        existing: CardMastery?
    ): Result<Unit>

    suspend fun deleteCardSrsProgress(cardId: String): Result<Unit>

    suspend fun saveCustomDeck(deck: FlashcardDeck, isExisting: Boolean): Result<Unit>
    suspend fun deleteCustomDeck(deckId: String): Result<Unit>

    suspend fun saveCustomCard(card: FlashcardItem, isExisting: Boolean): Result<Unit>
    suspend fun deleteCustomCard(cardId: String): Result<Unit>

    suspend fun syncDailyActivity(dateKey: String, reviewCount: Int, existsInCloud: Boolean): Result<Unit>

    suspend fun saveKaiwaLog(
        scenarioId: String,
        mode: String,
        score: Int,
        xpEarned: Int,
        summary: String,
        scenarioTitle: String = "",
        transcriptJson: String = "",
        senseiTakeaway: String = "",
        focusTopics: List<String> = emptyList(),
        weakPoints: List<String> = emptyList(),
        turnsCount: Int = 0
    ): Result<Unit>

    suspend fun saveSenseiMemory(
        memory: SenseiMemoryProfile,
        existsInCloud: Boolean
    ): Result<Unit>

    suspend fun updatePreferences(
        showFurigana: Boolean,
        showRomaji: Boolean,
        dailyGoalXp: Int,
        dailyCardGoal: Int? = null
    ): Result<Unit>

    suspend fun refillHeartsWithGems(
        currentProfile: UserProfile,
        cost: Int = 20
    ): Result<Unit>

    // --- Tryout Logs, Weekly Quests, Leaderboard & Global Content ---
    fun observeTryoutLogs(): Flow<List<TryoutLog>>
    fun observeWeeklyQuestClaims(): Flow<List<WeeklyQuestClaim>>
    fun observeActiveAnnouncements(): Flow<List<CloudAnnouncement>>
    fun observeGlobalDecks(): Flow<List<CloudGlobalDeck>>
    fun observeGlobalCards(): Flow<List<CloudGlobalCard>>
    fun observeLeaderboard(): Flow<List<LeaderboardEntry>>

    suspend fun saveTryoutLog(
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
    ): Result<Unit>

    suspend fun claimWeeklyQuest(
        weekKey: String,
        questId: String,
        rewardXp: Int,
        rewardGems: Int
    ): Result<Unit>

    suspend fun upsertLeaderboardEntry(
        profile: UserProfile,
        masteredCount: Int,
        weeklyXpDelta: Int,
        weekKey: String,
        existingEntry: LeaderboardEntry?
    ): Result<Unit>

    // --- Verified Admin Database Monitoring & Global Content Management ---
    fun isCurrentUserAdmin(): Boolean
    fun observeAllUsersForAdmin(): Flow<List<UserProfile>>
    fun observeAllAnnouncementsForAdmin(): Flow<List<CloudAnnouncement>>
    suspend fun fetchAdminUserDetail(targetUserId: String): Result<AdminUserDetail>

    suspend fun createAnnouncement(
        title: String,
        message: String,
        accent: String
    ): Result<Unit>

    suspend fun setAnnouncementActive(
        announcementId: String,
        active: Boolean
    ): Result<Unit>

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit>

    suspend fun saveGlobalDeck(
        deckId: String?,
        title: String,
        subtitle: String,
        category: String,
        levelBadge: String,
        accent: String
    ): Result<String>

    suspend fun deleteGlobalDeck(deckId: String): Result<Unit>

    suspend fun saveGlobalCard(
        cardId: String?,
        deckId: String,
        category: String,
        front: String,
        reading: String,
        romaji: String,
        meaningId: String,
        onyomi: String = "",
        kunyomi: String = "",
        exampleJp: String = "",
        exampleId: String = "",
        noteId: String = ""
    ): Result<Unit>

    suspend fun deleteGlobalCard(cardId: String): Result<Unit>
}

data class AdminUserDetail(
    val profile: UserProfile,
    val cardMastery: List<CardMastery>,
    val customDecks: List<CloudCustomDeck>,
    val customCards: List<CloudCustomCard>,
    val dailyActivity: List<CloudDailyActivity>,
    val kaiwaLogs: List<KaiwaLog>,
    val tryoutLogs: List<TryoutLog> = emptyList()
)

