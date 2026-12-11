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
        summary: String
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
}
