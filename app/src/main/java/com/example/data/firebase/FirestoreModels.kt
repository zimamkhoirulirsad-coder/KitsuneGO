package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Pelajar Kitsune",
    val xp: Int = 0,
    val gems: Int = 50,
    val hearts: Int = 5,
    val streakCount: Int = 1,
    val todayXp: Int = 0,
    val dailyGoalXp: Int = 50,
    val lastStudyDate: String = "",
    val showFurigana: Boolean = true,
    val showRomaji: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UnitProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val unitId: String = "",
    val lessonId: String = "L00",
    val completed: Boolean = false,
    val bestScore: Int = 0,
    val stars: Int = 0,
    val attempts: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CardMastery(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val cardType: String = "kotoba",
    val masteryLevel: Int = 0,
    val reviewCount: Int = 0,
    val correctCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KaiwaLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val scenarioId: String = "",
    val mode: String = "pronunciation",
    val score: Int = 0,
    val xpEarned: Int = 0,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
