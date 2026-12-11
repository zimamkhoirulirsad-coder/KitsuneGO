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
        summary: String
    ): Result<Unit> {
        var path = "users/unauthenticated/kaiwaLogs"
        return try {
            val uid = requireUserId()
            require(mode == "pronunciation" || mode == "roleplay") { "Invalid mode" }
            val docRef = db.collection("users").document(uid).collection("kaiwaLogs").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "scenarioId" to scenarioId.take(64),
                    "mode" to mode,
                    "score" to score.coerceIn(0, 100),
                    "xpEarned" to xpEarned.coerceIn(0, 500),
                    "summary" to summary.take(400),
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
}
