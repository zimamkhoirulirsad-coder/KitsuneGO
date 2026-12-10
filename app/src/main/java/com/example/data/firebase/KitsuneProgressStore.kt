package com.example.data.firebase

import kotlinx.coroutines.flow.Flow

/**
 * Shared contract for learner progress storage.
 * - Authenticated Google users use [KitsuneRepository] (Cloud Firestore).
 * - Guest users use [com.example.data.local.GuestLocalRepository] (device-local storage only).
 */
interface KitsuneProgressStore {
    suspend fun ensureUserProfileInitialized(): Result<UserProfile>
    fun observeUserProfile(): Flow<UserProfile?>
    fun observeUnitProgress(): Flow<List<UnitProgress>>
    fun observeCardMastery(): Flow<List<CardMastery>>
    fun observeKaiwaLogs(): Flow<List<KaiwaLog>>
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
        dailyGoalXp: Int
    ): Result<Unit>
    suspend fun refillHeartsWithGems(
        currentProfile: UserProfile,
        cost: Int = 20
    ): Result<Unit>
}
