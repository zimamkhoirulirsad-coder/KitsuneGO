package com.example.data.firebase

import androidx.annotation.Keep
import com.example.data.anki.CardSrsProgress
import com.example.data.anki.CardSrsState
import com.example.data.anki.DeckAccent
import com.example.data.anki.DeckCategory
import com.example.data.anki.FlashcardDeck
import com.example.data.anki.FlashcardItem
import com.example.data.local.JapaneseLevel
import com.example.data.local.LearningGoal
import com.example.data.local.UserOnboardingProfile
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
    val email: String = "",
    val xp: Int = 0,
    val gems: Int = 50,
    val hearts: Int = 5,
    val streakCount: Int = 1,
    val todayXp: Int = 0,
    val dailyGoalXp: Int = 100,
    val lastStudyDate: String = "",
    val showFurigana: Boolean = true,
    val showRomaji: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val learningGoal: String = LearningGoal.WORK_IRODORI.name,
    val japaneseLevel: String = JapaneseLevel.BASIC_KANA.name,
    val focusCategories: List<String> = listOf(DeckCategory.IRODORI.name, DeckCategory.KOTOBA.name),
    val dailyCardGoal: Int = 20,
    val recommendedDeckId: String = "deck_irodori_01",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toOnboardingProfile(
        wantsReminder: Boolean = false,
        reminderHour: Int = 20,
        reminderMinute: Int = 0
    ): UserOnboardingProfile {
        val parsedGoal = LearningGoal.entries.firstOrNull { it.name == learningGoal }
            ?: LearningGoal.WORK_IRODORI
        val parsedLevel = JapaneseLevel.entries.firstOrNull { it.name == japaneseLevel }
            ?: JapaneseLevel.BASIC_KANA
        val parsedFocus = focusCategories
            .mapNotNull { raw -> DeckCategory.entries.firstOrNull { it.name == raw } }
            .filter { it != DeckCategory.CUSTOM }
            .toSet()
            .ifEmpty { setOf(DeckCategory.IRODORI, DeckCategory.KOTOBA) }

        return UserOnboardingProfile(
            completed = onboardingCompleted,
            nickname = displayName,
            goal = parsedGoal,
            level = parsedLevel,
            focusCategories = parsedFocus,
            dailyCardGoal = dailyCardGoal.coerceIn(5, 200),
            preferFurigana = showFurigana,
            preferRomaji = showRomaji,
            wantsReminder = wantsReminder,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute
        )
    }
}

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
    val srsState: String = "NEW",
    val easeFactor: Double = 2.5,
    val intervalMinutes: Long = 0L,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    val nextReviewAtMillis: Long = 0L,
    val lastReviewedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCardSrsProgress(): CardSrsProgress {
        val parsedState = CardSrsState.entries.firstOrNull { it.name == srsState } ?: when {
            masteryLevel >= 4 -> CardSrsState.MASTERED
            masteryLevel >= 2 -> CardSrsState.REVIEW
            reviewCount > 0 -> CardSrsState.LEARNING
            else -> CardSrsState.NEW
        }
        return CardSrsProgress(
            cardId = cardId.ifBlank { id },
            state = parsedState,
            easeFactor = easeFactor.toFloat().coerceIn(1.3f, 5.0f),
            intervalMinutes = intervalMinutes.coerceAtLeast(0L),
            repetitions = repetitions.coerceAtLeast(0),
            lapses = lapses.coerceAtLeast(0),
            totalReviews = reviewCount.coerceAtLeast(0),
            correctReviews = correctCount.coerceIn(0, reviewCount.coerceAtLeast(0)),
            nextReviewAtMillis = nextReviewAtMillis.coerceAtLeast(0L),
            lastReviewedAtMillis = lastReviewedAtMillis.coerceAtLeast(0L)
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CloudCustomDeck(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deckId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = DeckCategory.CUSTOM.name,
    val levelBadge: String = "Custom",
    val accent: String = DeckAccent.TORII.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFlashcardDeck(): FlashcardDeck = FlashcardDeck(
        id = deckId.ifBlank { id },
        title = title.ifBlank { "Deck Custom" },
        subtitle = subtitle,
        category = DeckCategory.entries.firstOrNull { it.name == category } ?: DeckCategory.CUSTOM,
        levelBadge = levelBadge.ifBlank { "Custom" },
        accent = DeckAccent.entries.firstOrNull { it.name == accent } ?: DeckAccent.TORII,
        isCustom = true
    )
}

@Keep
@IgnoreExtraProperties
data class CloudCustomCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val deckId: String = "",
    val category: String = DeckCategory.KOTOBA.name,
    val front: String = "",
    val reading: String = "",
    val romaji: String = "",
    val meaningId: String = "",
    val onyomi: String = "",
    val kunyomi: String = "",
    val exampleJp: String = "",
    val exampleId: String = "",
    val noteId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFlashcardItem(): FlashcardItem = FlashcardItem(
        id = cardId.ifBlank { id },
        deckId = deckId,
        category = DeckCategory.entries.firstOrNull { it.name == category } ?: DeckCategory.KOTOBA,
        front = front,
        reading = reading,
        romaji = romaji,
        meaningId = meaningId,
        onyomi = onyomi,
        kunyomi = kunyomi,
        exampleJp = exampleJp,
        exampleId = exampleId,
        noteId = noteId,
        tag = "Custom",
        isCustom = true
    )
}

@Keep
@IgnoreExtraProperties
data class CloudDailyActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val reviewCount: Int = 0,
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
