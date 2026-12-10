package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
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
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google sebelum mengakses Firestore.")
    }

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
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    return Result.success(existing)
                }
            }

            val rawName = auth.currentUser?.displayName?.trim().orEmpty()
            val safeName = (if (rawName.isBlank()) "Pelajar Kitsune" else rawName).take(80)
            val today = todayDateString()
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "xp" to 0,
                "gems" to 50,
                "hearts" to 5,
                "streakCount" to 1,
                "todayXp" to 0,
                "dailyGoalXp" to 50,
                "lastStudyDate" to today,
                "showFurigana" to true,
                "showRomaji" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = safeName,
                    xp = 0,
                    gems = 50,
                    hearts = 5,
                    streakCount = 1,
                    todayXp = 0,
                    dailyGoalXp = 50,
                    lastStudyDate = today,
                    showFurigana = true,
                    showRomaji = true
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
            require(unitId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid unitId" }
            val docRef = db.collection("users").document(uid).collection("unitProgress").document(unitId)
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
                        "unitId" to unitId,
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
            require(cardType == "kotoba" || cardType == "kanji") { "Invalid cardType" }
            val docRef = db.collection("users").document(uid).collection("cardMastery").document(cardId)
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
                        "cardId" to cardId.take(64),
                        "cardType" to cardType,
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
        dailyGoalXp: Int
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "showFurigana" to showFurigana,
                    "showRomaji" to showRomaji,
                    "dailyGoalXp" to dailyGoalXp.coerceIn(10, 500),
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
