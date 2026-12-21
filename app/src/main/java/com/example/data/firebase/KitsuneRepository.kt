package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.anki.CardSrsProgress
import com.example.data.anki.CardSrsState
import com.example.data.anki.FlashcardDeck
import com.example.data.anki.FlashcardItem
import com.example.data.local.JapaneseLevel
import com.example.data.local.LearningGoal
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class KitsuneRepository(private val db: FirebaseFirestore) : KitsuneProgressStore {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google sebelum mengakses Firestore.")
    }

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "item_0" }

    private fun todayDateString(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }

    private fun yesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(cal.time)
    }

    override suspend fun ensureUserProfileInitialized(): Result<UserProfile> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snapshot = try {
                docRef.get().await()
            } catch (networkErr: Exception) {
                if (networkErr is CancellationException) throw networkErr
                runCatching { docRef.get(Source.CACHE).await() }.getOrElse { throw networkErr }
            }
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    // Backfill email on older profiles so admin database always has it
                    val authEmail = auth.currentUser?.email?.trim().orEmpty().take(128)
                    if (existing.email.isBlank() && authEmail.isNotBlank()) {
                        runCatching {
                            docRef.update(
                                mapOf(
                                    "email" to authEmail,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                    return Result.success(existing)
                }
            }

            val rawName = auth.currentUser?.displayName?.trim().orEmpty()
            val safeName = (if (rawName.isBlank()) "Pelajar Kitsune" else rawName).take(80)
            val safeEmail = auth.currentUser?.email?.trim().orEmpty().take(128)
            val today = todayDateString()
            val defaultFocus = listOf("IRODORI", "KOTOBA")
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "email" to safeEmail,
                "xp" to 0,
                "gems" to 50,
                "hearts" to 5,
                "streakCount" to 1,
                "todayXp" to 0,
                "dailyGoalXp" to 100,
                "lastStudyDate" to today,
                "showFurigana" to true,
                "showRomaji" to true,
                "onboardingCompleted" to false,
                "learningGoal" to LearningGoal.WORK_IRODORI.name,
                "japaneseLevel" to JapaneseLevel.BASIC_KANA.name,
                "focusCategories" to defaultFocus,
                "dailyCardGoal" to 20,
                "recommendedDeckId" to "deck_irodori_01",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = safeName,
                    email = safeEmail,
                    xp = 0,
                    gems = 50,
                    hearts = 5,
                    streakCount = 1,
                    todayXp = 0,
                    dailyGoalXp = 100,
                    lastStudyDate = today,
                    showFurigana = true,
                    showRomaji = true,
                    onboardingCompleted = false,
                    learningGoal = LearningGoal.WORK_IRODORI.name,
                    japaneseLevel = JapaneseLevel.BASIC_KANA.name,
                    focusCategories = defaultFocus,
                    dailyCardGoal = 20,
                    recommendedDeckId = "deck_irodori_01"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeUnitProgress(): Flow<List<UnitProgress>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/unitProgress"
        emitAll(
            db.collection("users").document(uid).collection("unitProgress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UnitProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeCardMastery(): Flow<List<CardMastery>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/cardMastery"
        emitAll(
            db.collection("users").document(uid).collection("cardMastery")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CardMastery::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeCustomDecks(): Flow<List<CloudCustomDeck>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/customDecks"
        emitAll(
            db.collection("users").document(uid).collection("customDecks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudCustomDeck::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeCustomCards(): Flow<List<CloudCustomCard>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/customCards"
        emitAll(
            db.collection("users").document(uid).collection("customCards")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudCustomCard::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeDailyActivity(): Flow<List<CloudDailyActivity>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/dailyActivity"
        emitAll(
            db.collection("users").document(uid).collection("dailyActivity")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudDailyActivity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeKaiwaLogs(): Flow<List<KaiwaLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/kaiwaLogs"
        emitAll(
            db.collection("users").document(uid).collection("kaiwaLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        KaiwaLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeSenseiMemory(): Flow<SenseiMemoryProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/senseiMemory/profile"
        emitAll(
            db.collection("users").document(uid).collection("senseiMemory").document("profile")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        SenseiMemoryProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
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
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val safeName = displayName.trim().ifBlank {
                auth.currentUser?.displayName?.trim().orEmpty().ifBlank { "Pelajar Kitsune" }
            }.take(80)
            val safeGoal = if (LearningGoal.entries.any { it.name == learningGoal }) {
                learningGoal
            } else {
                LearningGoal.WORK_IRODORI.name
            }
            val safeLevel = if (JapaneseLevel.entries.any { it.name == japaneseLevel }) {
                japaneseLevel
            } else {
                JapaneseLevel.BASIC_KANA.name
            }
            val safeFocus = focusCategories.take(10).ifEmpty { listOf("IRODORI") }
            val safeCardGoal = dailyCardGoal.coerceIn(5, 200)
            val safeGoalXp = (safeCardGoal * 5).coerceIn(10, 500)
            val safeEmail = auth.currentUser?.email?.trim().orEmpty().take(128)

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "onboardingCompleted" to true,
                    "learningGoal" to safeGoal,
                    "japaneseLevel" to safeLevel,
                    "focusCategories" to safeFocus,
                    "dailyCardGoal" to safeCardGoal,
                    "dailyGoalXp" to safeGoalXp,
                    "recommendedDeckId" to recommendedDeckId.take(64),
                    "showFurigana" to showFurigana,
                    "showRomaji" to showRomaji,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun awardXpAndGems(
        currentProfile: UserProfile,
        xpDelta: Int,
        gemsDelta: Int,
        heartsRemaining: Int?
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val today = todayDateString()
            val yesterday = yesterdayDateString()

            val newStreak = when (currentProfile.lastStudyDate) {
                today -> currentProfile.streakCount.coerceAtLeast(1)
                yesterday -> (currentProfile.streakCount + 1).coerceAtMost(10000)
                else -> 1
            }
            val newTodayXp = if (currentProfile.lastStudyDate == today) {
                (currentProfile.todayXp + xpDelta).coerceIn(0, 100000)
            } else {
                xpDelta.coerceIn(0, 100000)
            }
            val newTotalXp = (currentProfile.xp + xpDelta).coerceIn(0, 10000000)
            val newGems = (currentProfile.gems + gemsDelta).coerceIn(0, 1000000)
            val newHearts = (heartsRemaining ?: currentProfile.hearts).coerceIn(0, 5)

            db.collection("users").document(uid).update(
                mapOf(
                    "xp" to newTotalXp,
                    "gems" to newGems,
                    "hearts" to newHearts,
                    "streakCount" to newStreak,
                    "todayXp" to newTodayXp,
                    "lastStudyDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun recordUnitCompletion(
        unitId: String,
        lessonId: String,
        scorePercent: Int,
        existing: UnitProgress?
    ): Result<Unit> {
        var path = "users/unauthenticated/unitProgress/$unitId"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeDocId(unitId)
            val docRef = db.collection("users").document(uid).collection("unitProgress").document(cleanId)
            path = docRef.path

            val safeScore = scorePercent.coerceIn(0, 100)
            val earnedStars = when {
                safeScore >= 90 -> 3
                safeScore >= 70 -> 2
                else -> 1
            }

            if (existing == null) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "unitId" to cleanId,
                        "lessonId" to lessonId.take(64),
                        "completed" to true,
                        "bestScore" to safeScore,
                        "stars" to earnedStars,
                        "attempts" to 1,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "completed" to true,
                        "bestScore" to maxOf(existing.bestScore, safeScore).coerceIn(0, 100),
                        "stars" to maxOf(existing.stars, earnedStars).coerceIn(0, 3),
                        "attempts" to (existing.attempts + 1).coerceAtMost(10000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun recordCardReview(
        cardId: String,
        cardType: String,
        remembered: Boolean,
        confidenceStep: Int,
        existing: CardMastery?
    ): Result<Unit> {
        var path = "users/unauthenticated/cardMastery/$cardId"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeDocId(cardId)
            val safeType = if (cardType in setOf("kotoba", "kanji", "kana", "bunpou", "irodori", "custom")) {
                cardType
            } else "kotoba"
            val docRef = db.collection("users").document(uid).collection("cardMastery").document(cleanId)
            path = docRef.path

            val prevLevel = existing?.masteryLevel ?: 0
            val nextLevel = (prevLevel + confidenceStep).coerceIn(0, 4)
            val nextReviewCount = ((existing?.reviewCount ?: 0) + 1).coerceAtMost(10000)
            val nextCorrectCount = ((existing?.correctCount ?: 0) + if (remembered) 1 else 0)
                .coerceAtMost(nextReviewCount)

            if (existing == null) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "cardId" to cleanId,
                        "cardType" to safeType,
                        "masteryLevel" to nextLevel,
                        "reviewCount" to nextReviewCount,
                        "correctCount" to nextCorrectCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "masteryLevel" to nextLevel,
                        "reviewCount" to nextReviewCount,
                        "correctCount" to nextCorrectCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun syncCardSrsProgress(
        cardId: String,
        cardType: String,
        progress: CardSrsProgress,
        existing: CardMastery?
    ): Result<Unit> {
        var path = "users/unauthenticated/cardMastery/$cardId"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeDocId(cardId)
            val safeType = if (cardType in setOf("kotoba", "kanji", "kana", "bunpou", "irodori", "custom")) {
                cardType
            } else "kotoba"
            val docRef = db.collection("users").document(uid).collection("cardMastery").document(cleanId)
            path = docRef.path

            val masteryLevel = when (progress.state) {
                CardSrsState.NEW -> 0
                CardSrsState.LEARNING -> 1
                CardSrsState.REVIEW -> if (progress.repetitions >= 3) 3 else 2
                CardSrsState.MASTERED -> 4
            }
            val safeReviews = progress.totalReviews.coerceIn(0, 10000)
            val safeCorrect = progress.correctReviews.coerceIn(0, safeReviews)
            val safeEase = progress.easeFactor.toDouble().coerceIn(1.3, 5.0)
            val safeInterval = progress.intervalMinutes.coerceIn(0L, 5256000L)
            val safeReps = progress.repetitions.coerceIn(0, 10000)
            val safeLapses = progress.lapses.coerceIn(0, 10000)
            val safeNextReview = progress.nextReviewAtMillis.coerceAtLeast(0L)
            val safeLastReview = progress.lastReviewedAtMillis.coerceAtLeast(0L)

            if (existing == null) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "cardId" to cleanId,
                        "cardType" to safeType,
                        "masteryLevel" to masteryLevel,
                        "reviewCount" to safeReviews,
                        "correctCount" to safeCorrect,
                        "srsState" to progress.state.name,
                        "easeFactor" to safeEase,
                        "intervalMinutes" to safeInterval,
                        "repetitions" to safeReps,
                        "lapses" to safeLapses,
                        "nextReviewAtMillis" to safeNextReview,
                        "lastReviewedAtMillis" to safeLastReview,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "masteryLevel" to masteryLevel,
                        "reviewCount" to safeReviews,
                        "correctCount" to safeCorrect,
                        "srsState" to progress.state.name,
                        "easeFactor" to safeEase,
                        "intervalMinutes" to safeInterval,
                        "repetitions" to safeReps,
                        "lapses" to safeLapses,
                        "nextReviewAtMillis" to safeNextReview,
                        "lastReviewedAtMillis" to safeLastReview,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteCardSrsProgress(cardId: String): Result<Unit> {
        var path = "users/unauthenticated/cardMastery/$cardId"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeDocId(cardId)
            val docRef = db.collection("users").document(uid).collection("cardMastery").document(cleanId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveCustomDeck(deck: FlashcardDeck, isExisting: Boolean): Result<Unit> {
        var path = "users/unauthenticated/customDecks/${deck.id}"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeDocId(deck.id)
            val docRef = db.collection("users").document(uid).collection("customDecks").document(cleanId)
            path = docRef.path

            val title = deck.title.trim().ifBlank { "Deck Custom" }.take(80)
            val subtitle = deck.subtitle.trim().take(160)
            val levelBadge = deck.levelBadge.trim().ifBlank { "Custom" }.take(32)

            if (!isExisting) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "deckId" to cleanId,
                        "title" to title,
                        "subtitle" to subtitle,
                        "category" to deck.category.name,
                        "levelBadge" to levelBadge,
                        "accent" to deck.accent.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to title,
                        "subtitle" to subtitle,
                        "category" to deck.category.name,
                        "levelBadge" to levelBadge,
                        "accent" to deck.accent.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteCustomDeck(deckId: String): Result<Unit> {
        var path = "users/unauthenticated/customDecks/$deckId"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeDocId(deckId)
            val docRef = db.collection("users").document(uid).collection("customDecks").document(cleanId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveCustomCard(card: FlashcardItem, isExisting: Boolean): Result<Unit> {
        var path = "users/unauthenticated/customCards/${card.id}"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeDocId(card.id)
            val docRef = db.collection("users").document(uid).collection("customCards").document(cleanId)
            path = docRef.path

            val front = card.front.trim().ifBlank { "-" }.take(160)
            val meaning = card.meaningId.trim().ifBlank { "-" }.take(240)
            val deckId = sanitizeDocId(card.deckId)

            if (!isExisting) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "cardId" to cleanId,
                        "deckId" to deckId,
                        "category" to card.category.name,
                        "front" to front,
                        "reading" to card.reading.trim().take(160),
                        "romaji" to card.romaji.trim().take(160),
                        "meaningId" to meaning,
                        "onyomi" to card.onyomi.trim().take(120),
                        "kunyomi" to card.kunyomi.trim().take(120),
                        "exampleJp" to card.exampleJp.trim().take(300),
                        "exampleId" to card.exampleId.trim().take(300),
                        "noteId" to card.noteId.trim().take(400),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "deckId" to deckId,
                        "category" to card.category.name,
                        "front" to front,
                        "reading" to card.reading.trim().take(160),
                        "romaji" to card.romaji.trim().take(160),
                        "meaningId" to meaning,
                        "onyomi" to card.onyomi.trim().take(120),
                        "kunyomi" to card.kunyomi.trim().take(120),
                        "exampleJp" to card.exampleJp.trim().take(300),
                        "exampleId" to card.exampleId.trim().take(300),
                        "noteId" to card.noteId.trim().take(400),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteCustomCard(cardId: String): Result<Unit> {
        var path = "users/unauthenticated/customCards/$cardId"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeDocId(cardId)
            val docRef = db.collection("users").document(uid).collection("customCards").document(cleanId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun syncDailyActivity(
        dateKey: String,
        reviewCount: Int,
        existsInCloud: Boolean
    ): Result<Unit> {
        var path = "users/unauthenticated/dailyActivity/$dateKey"
        return try {
            val uid = requireUserId()
            val cleanKey = sanitizeDocId(dateKey).take(10)
            if (cleanKey.length != 10) return Result.failure(IllegalArgumentException("Invalid dateKey"))
            val docRef = db.collection("users").document(uid).collection("dailyActivity").document(cleanKey)
            path = docRef.path
            val safeCount = reviewCount.coerceIn(0, 10000)

            if (!existsInCloud) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to cleanKey,
                        "reviewCount" to safeCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "reviewCount" to safeCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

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
        var path = "users/unauthenticated/kaiwaLogs"
        return try {
            val uid = requireUserId()
            val safeMode = if (mode in setOf("pronunciation", "roleplay", "voice_tektok")) {
                mode
            } else {
                "voice_tektok"
            }
            val docRef = db.collection("users").document(uid).collection("kaiwaLogs").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "scenarioId" to scenarioId.ifBlank { "voice_free" }.take(64),
                "mode" to safeMode,
                "score" to score.coerceIn(0, 100),
                "xpEarned" to xpEarned.coerceIn(0, 500),
                "summary" to summary.take(400),
                "scenarioTitle" to scenarioTitle.take(120),
                "transcriptJson" to transcriptJson.take(40000),
                "senseiTakeaway" to senseiTakeaway.take(800),
                "focusTopics" to focusTopics.map { it.trim().take(80) }.filter { it.isNotBlank() }.distinct().take(12),
                "weakPoints" to weakPoints.map { it.trim().take(80) }.filter { it.isNotBlank() }.distinct().take(12),
                "turnsCount" to turnsCount.coerceIn(0, 200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveSenseiMemory(
        memory: SenseiMemoryProfile,
        existsInCloud: Boolean
    ): Result<Unit> {
        var path = "users/unauthenticated/senseiMemory/profile"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("senseiMemory").document("profile")
            path = docRef.path

            val safeSummary = memory.coachSummary.trim().take(1000)
            val safeStrengths = memory.strengths.map { it.trim().take(80) }.filter { it.isNotBlank() }.distinct().take(12)
            val safeWeakAreas = memory.weakAreas.map { it.trim().take(80) }.filter { it.isNotBlank() }.distinct().take(12)
            val safeNextTopic = memory.recommendedNextTopic.trim().take(240)
            val safeScenarioId = memory.recommendedScenarioId.trim().take(64)
            val safePracticed = memory.practicedTopics.map { it.trim().take(80) }.filter { it.isNotBlank() }.distinct().take(20)
            val safeSessions = memory.totalVoiceSessions.coerceIn(0, 100000)
            val safeTurns = memory.totalVoiceTurns.coerceIn(0, 1000000)

            val docExists = runCatching { docRef.get().await().exists() }.getOrDefault(existsInCloud)
            if (!docExists) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "coachSummary" to safeSummary,
                        "strengths" to safeStrengths,
                        "weakAreas" to safeWeakAreas,
                        "recommendedNextTopic" to safeNextTopic,
                        "recommendedScenarioId" to safeScenarioId,
                        "practicedTopics" to safePracticed,
                        "totalVoiceSessions" to safeSessions,
                        "totalVoiceTurns" to safeTurns,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "coachSummary" to safeSummary,
                        "strengths" to safeStrengths,
                        "weakAreas" to safeWeakAreas,
                        "recommendedNextTopic" to safeNextTopic,
                        "recommendedScenarioId" to safeScenarioId,
                        "practicedTopics" to safePracticed,
                        "totalVoiceSessions" to safeSessions,
                        "totalVoiceTurns" to safeTurns,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updatePreferences(
        showFurigana: Boolean,
        showRomaji: Boolean,
        dailyGoalXp: Int,
        dailyCardGoal: Int?
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "showFurigana" to showFurigana,
                "showRomaji" to showRomaji,
                "dailyGoalXp" to dailyGoalXp.coerceIn(10, 500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (dailyCardGoal != null) {
                updates["dailyCardGoal"] = dailyCardGoal.coerceIn(5, 200)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun refillHeartsWithGems(currentProfile: UserProfile, cost: Int): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            if (currentProfile.gems < cost) {
                return Result.failure(IllegalStateException("Koban tidak mencukupi (butuh $cost Koban)."))
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "gems" to (currentProfile.gems - cost).coerceAtLeast(0),
                    "hearts" to 5,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Tryout Logs, Weekly Quests, Leaderboard & Global Content ---

    override fun observeTryoutLogs(): Flow<List<TryoutLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/tryoutLogs"
        emitAll(
            db.collection("users").document(uid).collection("tryoutLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TryoutLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeWeeklyQuestClaims(): Flow<List<WeeklyQuestClaim>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/weeklyQuestClaims"
        emitAll(
            db.collection("users").document(uid).collection("weeklyQuestClaims")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WeeklyQuestClaim::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeActiveAnnouncements(): Flow<List<CloudAnnouncement>> = flow {
        requireUserId()
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudAnnouncement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filter { it.active }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeGlobalDecks(): Flow<List<CloudGlobalDeck>> = flow {
        requireUserId()
        val path = "globalDecks"
        emitAll(
            db.collection("globalDecks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudGlobalDeck::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeGlobalCards(): Flow<List<CloudGlobalCard>> = flow {
        requireUserId()
        val path = "globalCards"
        emitAll(
            db.collection("globalCards")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudGlobalCard::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.xp }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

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
        var path = "users/unauthenticated/tryoutLogs"
        return try {
            val uid = requireUserId()
            val safeExamType = when (examType) {
                "JLPT_N5", "JLPT_N4", "JLPT_N3", "JFT_BASIC" -> examType
                else -> "JLPT_N5"
            }
            val cleanLogId = sanitizeDocId("tryout_${System.currentTimeMillis()}")
            val docRef = db.collection("users").document(uid).collection("tryoutLogs").document(cleanLogId)
            path = docRef.path
            val safeTotal = totalQuestions.coerceIn(1, 100)
            val safeCorrect = correctCount.coerceIn(0, safeTotal)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "logId" to cleanLogId,
                    "examType" to safeExamType,
                    "scorePercent" to scorePercent.coerceIn(0, 100),
                    "correctCount" to safeCorrect,
                    "totalQuestions" to safeTotal,
                    "passed" to passed,
                    "durationSeconds" to durationSeconds.coerceIn(0, 7200),
                    "xpEarned" to xpEarned.coerceIn(0, 1000),
                    "vocabPercent" to vocabPercent.coerceIn(0, 100),
                    "grammarPercent" to grammarPercent.coerceIn(0, 100),
                    "listeningPercent" to listeningPercent.coerceIn(0, 100),
                    "weakestSection" to weakestSection.trim().take(64),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun claimWeeklyQuest(
        weekKey: String,
        questId: String,
        rewardXp: Int,
        rewardGems: Int
    ): Result<Unit> {
        var path = "users/unauthenticated/weeklyQuestClaims"
        return try {
            val uid = requireUserId()
            val safeWeek = weekKey.trim().take(16).ifBlank { "2026-W01" }
            val safeQuest = sanitizeDocId(questId).take(48)
            val claimId = sanitizeDocId("${safeWeek}_$safeQuest").take(80)
            val docRef = db.collection("users").document(uid)
                .collection("weeklyQuestClaims").document(claimId)
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "claimId" to claimId,
                    "weekKey" to safeWeek,
                    "questId" to safeQuest,
                    "rewardXp" to rewardXp.coerceIn(0, 1000),
                    "rewardGems" to rewardGems.coerceIn(0, 500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun upsertLeaderboardEntry(
        profile: UserProfile,
        masteredCount: Int,
        weeklyXpDelta: Int,
        weekKey: String,
        existingEntry: LeaderboardEntry?
    ): Result<Unit> {
        var path = "leaderboard/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "leaderboard/$uid"
            val docRef = db.collection("leaderboard").document(uid)

            val safeName = profile.displayName.trim().ifBlank { "Pelajar Kitsune" }.take(80)
            val safeLevel = if (JapaneseLevel.entries.any { it.name == profile.japaneseLevel }) {
                profile.japaneseLevel
            } else {
                JapaneseLevel.BASIC_KANA.name
            }
            val safeWeek = weekKey.trim().take(16).ifBlank { "2026-W01" }
            val currentWeeklyBase = if (existingEntry != null && existingEntry.weekKey == safeWeek) {
                existingEntry.weeklyXp
            } else {
                0
            }
            val nextWeeklyXp = maxOf(
                currentWeeklyBase + weeklyXpDelta.coerceAtLeast(0),
                profile.todayXp
            ).coerceIn(0, 1000000)

            val snap = existingEntry ?: runCatching {
                val s = docRef.get().await()
                if (s.exists()) s.toObject(LeaderboardEntry::class.java) else null
            }.getOrNull()

            if (snap == null) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "xp" to profile.xp.coerceIn(0, 10000000),
                        "weeklyXp" to nextWeeklyXp,
                        "weekKey" to safeWeek,
                        "streakCount" to profile.streakCount.coerceIn(0, 10000),
                        "japaneseLevel" to safeLevel,
                        "masteredCount" to masteredCount.coerceIn(0, 100000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "xp" to profile.xp.coerceIn(0, 10000000),
                        "weeklyXp" to nextWeeklyXp,
                        "weekKey" to safeWeek,
                        "streakCount" to profile.streakCount.coerceIn(0, 10000),
                        "japaneseLevel" to safeLevel,
                        "masteredCount" to masteredCount.coerceIn(0, 100000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Verified Admin Database Monitoring & Global Content Management ---

    override fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified &&
            user.email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true
    }

    override fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.xp }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeAllAnnouncementsForAdmin(): Flow<List<CloudAnnouncement>> = flow {
        requireUserId()
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudAnnouncement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun fetchAdminUserDetail(targetUserId: String): Result<AdminUserDetail> {
        val cleanUid = targetUserId.trim()
        val basePath = "users/$cleanUid"
        return try {
            requireUserId()
            val userDoc = db.collection("users").document(cleanUid)
            val profileSnap = userDoc.get().await()
            val profile = profileSnap.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(id = cleanUid, userId = cleanUid)

            val mastery = userDoc.collection("cardMastery").get().await()
                .toObjects(CardMastery::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.lastReviewedAtMillis }

            val customDecks = userDoc.collection("customDecks").get().await()
                .toObjects(CloudCustomDeck::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val customCards = userDoc.collection("customCards").get().await()
                .toObjects(CloudCustomCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val dailyActivity = userDoc.collection("dailyActivity").get().await()
                .toObjects(CloudDailyActivity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.dateKey }

            val kaiwaLogs = userDoc.collection("kaiwaLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .await()
                .toObjects(KaiwaLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val tryoutLogs = runCatching {
                userDoc.collection("tryoutLogs")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(20)
                    .get()
                    .await()
                    .toObjects(TryoutLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrDefault(emptyList())

            Result.success(
                AdminUserDetail(
                    profile = profile,
                    cardMastery = mastery,
                    customDecks = customDecks,
                    customCards = customCards,
                    dailyActivity = dailyActivity,
                    kaiwaLogs = kaiwaLogs,
                    tryoutLogs = tryoutLogs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, basePath)
            Result.failure(e)
        }
    }

    override suspend fun createAnnouncement(
        title: String,
        message: String,
        accent: String
    ): Result<Unit> {
        var path = "announcements"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeDocId("ann_${System.currentTimeMillis()}")
            val docRef = db.collection("announcements").document(cleanId)
            path = docRef.path
            val safeAccent = if (accent in setOf("TORII", "MATCHA", "SORA", "FUJI", "KOBAN", "SAKURA")) {
                accent
            } else "TORII"
            docRef.set(
                mapOf(
                    "announcementId" to cleanId,
                    "title" to title.trim().ifBlank { "Pengumuman" }.take(100),
                    "message" to message.trim().ifBlank { "-" }.take(500),
                    "accent" to safeAccent,
                    "active" to true,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setAnnouncementActive(
        announcementId: String,
        active: Boolean
    ): Result<Unit> {
        var path = "announcements/$announcementId"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeDocId(announcementId)
            val docRef = db.collection("announcements").document(cleanId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
                    "createdBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteAnnouncement(announcementId: String): Result<Unit> {
        var path = "announcements/$announcementId"
        return try {
            requireUserId()
            val cleanId = sanitizeDocId(announcementId)
            val docRef = db.collection("announcements").document(cleanId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveGlobalDeck(
        deckId: String?,
        title: String,
        subtitle: String,
        category: String,
        levelBadge: String,
        accent: String
    ): Result<String> {
        var path = "globalDecks"
        return try {
            val uid = requireUserId()
            val isNew = deckId.isNullOrBlank()
            val cleanId = sanitizeDocId(deckId ?: "global_deck_${System.currentTimeMillis()}")
            val docRef = db.collection("globalDecks").document(cleanId)
            path = docRef.path
            val safeCategory = if (category in setOf("IRODORI", "KANA", "KOTOBA", "KANJI", "BUNPOU", "CUSTOM")) {
                category
            } else "IRODORI"
            val safeAccent = if (accent in setOf("TORII", "MATCHA", "SORA", "FUJI", "KOBAN", "SAKURA")) {
                accent
            } else "MATCHA"
            val safeTitle = title.trim().ifBlank { "Deck Resmi" }.take(80)
            val safeSubtitle = subtitle.trim().take(160)
            val safeBadge = levelBadge.trim().ifBlank { "Resmi" }.take(32)

            if (isNew) {
                docRef.set(
                    mapOf(
                        "deckId" to cleanId,
                        "title" to safeTitle,
                        "subtitle" to safeSubtitle,
                        "category" to safeCategory,
                        "levelBadge" to safeBadge,
                        "accent" to safeAccent,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "subtitle" to safeSubtitle,
                        "category" to safeCategory,
                        "levelBadge" to safeBadge,
                        "accent" to safeAccent,
                        "createdBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteGlobalDeck(deckId: String): Result<Unit> {
        var path = "globalDecks/$deckId"
        return try {
            requireUserId()
            val cleanId = sanitizeDocId(deckId)
            val docRef = db.collection("globalDecks").document(cleanId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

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
    ): Result<Unit> {
        var path = "globalCards"
        return try {
            val uid = requireUserId()
            val isNew = cardId.isNullOrBlank()
            val cleanId = sanitizeDocId(cardId ?: "global_card_${System.currentTimeMillis()}")
            val cleanDeckId = sanitizeDocId(deckId)
            val docRef = db.collection("globalCards").document(cleanId)
            path = docRef.path
            val safeCategory = if (category in setOf("IRODORI", "KANA", "KOTOBA", "KANJI", "BUNPOU", "CUSTOM")) {
                category
            } else "KOTOBA"
            val safeFront = front.trim().ifBlank { "-" }.take(160)
            val safeMeaning = meaningId.trim().ifBlank { "-" }.take(240)

            if (isNew) {
                docRef.set(
                    mapOf(
                        "cardId" to cleanId,
                        "deckId" to cleanDeckId,
                        "category" to safeCategory,
                        "front" to safeFront,
                        "reading" to reading.trim().take(160),
                        "romaji" to romaji.trim().take(160),
                        "meaningId" to safeMeaning,
                        "onyomi" to onyomi.trim().take(120),
                        "kunyomi" to kunyomi.trim().take(120),
                        "exampleJp" to exampleJp.trim().take(300),
                        "exampleId" to exampleId.trim().take(300),
                        "noteId" to noteId.trim().take(400),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "deckId" to cleanDeckId,
                        "category" to safeCategory,
                        "front" to safeFront,
                        "reading" to reading.trim().take(160),
                        "romaji" to romaji.trim().take(160),
                        "meaningId" to safeMeaning,
                        "onyomi" to onyomi.trim().take(120),
                        "kunyomi" to kunyomi.trim().take(120),
                        "exampleJp" to exampleJp.trim().take(300),
                        "exampleId" to exampleId.trim().take(300),
                        "noteId" to noteId.trim().take(400),
                        "createdBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteGlobalCard(cardId: String): Result<Unit> {
        var path = "globalCards/$cardId"
        return try {
            requireUserId()
            val cleanId = sanitizeDocId(cardId)
            val docRef = db.collection("globalCards").document(cleanId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val ADMIN_EMAIL = "rajeswandi22@gmail.com"
    }
}

