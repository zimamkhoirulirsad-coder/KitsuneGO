package com.example.data.anki

import kotlin.math.roundToLong

/**
 * Pure Anki-style SM-2 Spaced Repetition scheduler.
 * Supports 4 recall grades (AGAIN / HARD / GOOD / EASY), exact minute/day intervals,
 * live button interval previews, and due-queue prioritization.
 */
object AnkiSrsEngine {

    private const val ONE_MINUTE_MS = 60_000L
    private const val ONE_DAY_MIN = 24L * 60L

    fun scheduleNext(
        current: CardSrsProgress?,
        cardId: String,
        grade: AnkiGrade,
        nowMillis: Long = System.currentTimeMillis()
    ): CardSrsProgress {
        val base = current ?: CardSrsProgress(cardId = cardId)
        val prevEase = base.easeFactor.coerceIn(1.3f, 3.0f)
        val prevInterval = base.intervalMinutes.coerceAtLeast(0L)

        var newEase = prevEase
        var newIntervalMin: Long
        var newReps = base.repetitions
        var newLapses = base.lapses
        var newState: CardSrsState

        when (grade) {
            AnkiGrade.AGAIN -> {
                newEase = (prevEase - 0.20f).coerceAtLeast(1.3f)
                newIntervalMin = 1L
                newReps = 0
                if (base.state != CardSrsState.NEW) {
                    newLapses += 1
                }
                newState = CardSrsState.LEARNING
            }

            AnkiGrade.HARD -> {
                newEase = (prevEase - 0.15f).coerceAtLeast(1.3f)
                newIntervalMin = when {
                    base.state == CardSrsState.NEW || base.repetitions == 0 -> 10L
                    prevInterval < ONE_DAY_MIN -> (ONE_DAY_MIN / 2L) // 12 jam
                    else -> (prevInterval * 1.2f).roundToLong().coerceAtLeast(ONE_DAY_MIN)
                }
                newReps = (base.repetitions + 1).coerceAtLeast(1)
                newState = if (newIntervalMin >= ONE_DAY_MIN) CardSrsState.REVIEW else CardSrsState.LEARNING
            }

            AnkiGrade.GOOD -> {
                newIntervalMin = when {
                    base.state == CardSrsState.NEW || base.repetitions == 0 -> ONE_DAY_MIN // 1 hari
                    base.repetitions == 1 -> 3L * ONE_DAY_MIN // 3 hari
                    else -> (prevInterval.coerceAtLeast(ONE_DAY_MIN) * prevEase).roundToLong()
                }
                newReps = base.repetitions + 1
                newState = if (newIntervalMin >= 21L * ONE_DAY_MIN) {
                    CardSrsState.MASTERED
                } else {
                    CardSrsState.REVIEW
                }
            }

            AnkiGrade.EASY -> {
                newEase = (prevEase + 0.15f).coerceAtMost(3.0f)
                newIntervalMin = when {
                    base.state == CardSrsState.NEW || base.repetitions == 0 -> 4L * ONE_DAY_MIN // 4 hari
                    base.repetitions == 1 -> 7L * ONE_DAY_MIN // 7 hari
                    else -> (prevInterval.coerceAtLeast(ONE_DAY_MIN) * newEase * 1.3f).roundToLong()
                }
                newReps = base.repetitions + 1
                newState = if (newIntervalMin >= 14L * ONE_DAY_MIN) {
                    CardSrsState.MASTERED
                } else {
                    CardSrsState.REVIEW
                }
            }
        }

        // Cap maximum interval at 365 days
        newIntervalMin = newIntervalMin.coerceAtMost(365L * ONE_DAY_MIN)

        return base.copy(
            state = newState,
            easeFactor = newEase,
            intervalMinutes = newIntervalMin,
            repetitions = newReps,
            lapses = newLapses,
            totalReviews = base.totalReviews + 1,
            correctReviews = base.correctReviews + if (grade.remembered) 1 else 0,
            nextReviewAtMillis = nowMillis + (newIntervalMin * ONE_MINUTE_MS),
            lastReviewedAtMillis = nowMillis
        )
    }

    fun previewIntervalLabel(current: CardSrsProgress?, cardId: String, grade: AnkiGrade): String {
        val simulated = scheduleNext(current, cardId, grade, nowMillis = 0L)
        return formatInterval(simulated.intervalMinutes)
    }

    fun formatInterval(intervalMinutes: Long): String {
        if (intervalMinutes <= 0L) return "Baru"
        if (intervalMinutes < 60L) return "${intervalMinutes} mnt"
        val hours = intervalMinutes / 60L
        if (hours < 24L) return "${hours} jam"
        val days = (intervalMinutes.toFloat() / ONE_DAY_MIN.toFloat()).roundToLong().coerceAtLeast(1L)
        return when {
            days < 30L -> "$days hari"
            days < 365L -> {
                val months = (days / 30.0).let { if (it < 1.5) "1" else String.format("%.1f", it).removeSuffix(".0") }
                "$months bln"
            }
            else -> "1 thn"
        }
    }

    fun computeDeckCounts(
        cards: List<FlashcardItem>,
        progressMap: Map<String, CardSrsProgress>,
        nowMillis: Long = System.currentTimeMillis()
    ): DeckDueCounts {
        var newCount = 0
        var learningCount = 0
        var reviewCount = 0
        var masteredCount = 0

        for (card in cards) {
            val p = progressMap[card.id]
            when {
                p == null || p.state == CardSrsState.NEW -> newCount++
                p.state == CardSrsState.LEARNING -> learningCount++
                p.state == CardSrsState.MASTERED -> {
                    masteredCount++
                    if (p.nextReviewAtMillis <= nowMillis) reviewCount++
                }
                else -> {
                    if (p.nextReviewAtMillis <= nowMillis) reviewCount++
                }
            }
        }
        return DeckDueCounts(
            totalCards = cards.size,
            newCount = newCount,
            learningCount = learningCount,
            reviewCount = reviewCount,
            masteredCount = masteredCount
        )
    }

    /**
     * Builds an Anki study queue prioritized as:
     * 1. Overdue LEARNING cards first
     * 2. Overdue REVIEW/MASTERED cards next
     * 3. NEW cards (up to [maxNewPerSession])
     * If [cramMode] is true (or nothing is due), includes cards from the deck for free practice.
     */
    fun buildStudyQueue(
        cards: List<FlashcardItem>,
        progressMap: Map<String, CardSrsProgress>,
        nowMillis: Long = System.currentTimeMillis(),
        maxNewPerSession: Int = 20,
        cramMode: Boolean = false
    ): List<FlashcardItem> {
        if (cards.isEmpty()) return emptyList()
        if (cramMode) return cards.shuffled().take(30)

        val learning = mutableListOf<FlashcardItem>()
        val dueReviews = mutableListOf<FlashcardItem>()
        val freshNew = mutableListOf<FlashcardItem>()

        for (card in cards) {
            val p = progressMap[card.id]
            when {
                p == null || p.state == CardSrsState.NEW -> freshNew.add(card)
                p.state == CardSrsState.LEARNING -> learning.add(card)
                p.nextReviewAtMillis <= nowMillis -> dueReviews.add(card)
            }
        }

        val ordered = learning.sortedBy { progressMap[it.id]?.nextReviewAtMillis ?: 0L } +
            dueReviews.sortedBy { progressMap[it.id]?.nextReviewAtMillis ?: 0L } +
            freshNew.take(maxNewPerSession)

        return ordered
    }
}
