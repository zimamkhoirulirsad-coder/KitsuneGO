package com.example.data.anki

import java.security.SecureRandom
import kotlin.math.ceil
import kotlin.math.roundToLong

/**
 * Authentic Anki-style SM-2 Spaced Repetition scheduler.
 * Implements real Anki default learning steps (1m -> 10m -> 1d graduation),
 * relearning steps on lapses, 4 recall grades (AGAIN / HARD / GOOD / EASY),
 * live interval previews, and due-queue prioritization.
 */
object AnkiSrsEngine {

    private const val ONE_MINUTE_MS = 60_000L
    private const val ONE_DAY_MIN = 24L * 60L

    // Real Anki default learning steps: 1 min -> 10 min -> graduate to 1 day
    private const val STEP_AGAIN_MIN = 1L
    private const val STEP_HARD_NEW_MIN = 6L
    private const val STEP_GOOD_LEARN_MIN = 10L
    private const val GRADUATING_INTERVAL_MIN = ONE_DAY_MIN // 1 day
    private const val EASY_NEW_INTERVAL_MIN = 4L * ONE_DAY_MIN // 4 days

    fun scheduleNext(
        current: CardSrsProgress?,
        cardId: String,
        grade: AnkiGrade,
        nowMillis: Long = System.currentTimeMillis()
    ): CardSrsProgress {
        val base = current ?: CardSrsProgress(cardId = cardId)
        val prevEase = base.easeFactor.coerceIn(1.3f, 3.0f)
        val prevInterval = base.intervalMinutes.coerceAtLeast(0L)
        val isNew = current == null || base.state == CardSrsState.NEW
        val isLearning = base.state == CardSrsState.LEARNING

        var newEase = prevEase
        var newIntervalMin: Long
        var newReps = base.repetitions
        var newLapses = base.lapses
        var newState: CardSrsState

        when {
            // 1. NEW card — enters real Anki learning steps (1m / 6m / 10m / 4d)
            isNew -> when (grade) {
                AnkiGrade.AGAIN -> {
                    newIntervalMin = STEP_AGAIN_MIN
                    newReps = 0
                    newState = CardSrsState.LEARNING
                }
                AnkiGrade.HARD -> {
                    newIntervalMin = STEP_HARD_NEW_MIN
                    newReps = 0
                    newState = CardSrsState.LEARNING
                }
                AnkiGrade.GOOD -> {
                    newIntervalMin = STEP_GOOD_LEARN_MIN
                    newReps = 1
                    newState = CardSrsState.LEARNING
                }
                AnkiGrade.EASY -> {
                    newEase = (prevEase + 0.15f).coerceAtMost(3.0f)
                    newIntervalMin = EASY_NEW_INTERVAL_MIN
                    newReps = 2
                    newState = CardSrsState.REVIEW
                }
            }

            // 2. LEARNING / RELEARNING card — stays in session until graduated
            isLearning -> when (grade) {
                AnkiGrade.AGAIN -> {
                    newIntervalMin = STEP_AGAIN_MIN
                    newReps = 0
                    newState = CardSrsState.LEARNING
                }
                AnkiGrade.HARD -> {
                    newIntervalMin = if (base.repetitions == 0) STEP_HARD_NEW_MIN else STEP_GOOD_LEARN_MIN
                    newState = CardSrsState.LEARNING
                }
                AnkiGrade.GOOD -> {
                    if (base.repetitions == 0) {
                        // Advance from step 0 (1m/6m) to step 1 (10m)
                        newIntervalMin = STEP_GOOD_LEARN_MIN
                        newReps = 1
                        newState = CardSrsState.LEARNING
                    } else {
                        // Graduate from learning to REVIEW (1 day)
                        newIntervalMin = GRADUATING_INTERVAL_MIN
                        newReps = 2
                        newState = CardSrsState.REVIEW
                    }
                }
                AnkiGrade.EASY -> {
                    newEase = (prevEase + 0.15f).coerceAtMost(3.0f)
                    newIntervalMin = EASY_NEW_INTERVAL_MIN
                    newReps = 2
                    newState = CardSrsState.REVIEW
                }
            }

            // 3. REVIEW / MASTERED card — classic SM-2 ease scaling
            else -> when (grade) {
                AnkiGrade.AGAIN -> {
                    newEase = (prevEase - 0.20f).coerceAtLeast(1.3f)
                    newIntervalMin = STEP_AGAIN_MIN
                    newReps = 0
                    newLapses += 1
                    newState = CardSrsState.LEARNING
                }
                AnkiGrade.HARD -> {
                    newEase = (prevEase - 0.15f).coerceAtLeast(1.3f)
                    newIntervalMin = (prevInterval.coerceAtLeast(ONE_DAY_MIN) * 1.2f)
                        .roundToLong()
                        .coerceAtLeast(ONE_DAY_MIN)
                    newReps = base.repetitions + 1
                    newState = if (newIntervalMin >= 21L * ONE_DAY_MIN) {
                        CardSrsState.MASTERED
                    } else {
                        CardSrsState.REVIEW
                    }
                }
                AnkiGrade.GOOD -> {
                    newIntervalMin = when {
                        prevInterval <= ONE_DAY_MIN -> (ONE_DAY_MIN * prevEase).roundToLong().coerceAtLeast(2L * ONE_DAY_MIN)
                        else -> (prevInterval * prevEase).roundToLong().coerceAtLeast(prevInterval + ONE_DAY_MIN)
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
                    newIntervalMin = (prevInterval.coerceAtLeast(ONE_DAY_MIN) * newEase * 1.3f)
                        .roundToLong()
                        .coerceAtLeast(4L * ONE_DAY_MIN)
                    newReps = base.repetitions + 1
                    newState = if (newIntervalMin >= 14L * ONE_DAY_MIN) {
                        CardSrsState.MASTERED
                    } else {
                        CardSrsState.REVIEW
                    }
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
        nowMillis: Long = System.currentTimeMillis(),
        buriedCardIds: Set<String> = emptySet()
    ): DeckDueCounts {
        var newCount = 0
        var learningCount = 0
        var reviewCount = 0
        var masteredCount = 0

        for (card in cards) {
            if (card.id in buriedCardIds) continue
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

    private object SecureKotlinRandom : kotlin.random.Random() {
        private val secureRandom = SecureRandom()

        override fun nextBits(bitCount: Int): Int =
            if (bitCount == 0) 0 else secureRandom.nextInt() ushr (32 - bitCount)

        override fun nextInt(): Int = secureRandom.nextInt()
        override fun nextInt(until: Int): Int = secureRandom.nextInt(until)
        override fun nextLong(): Long = secureRandom.nextLong()
    }

    /**
     * Performs a Fisher-Yates shuffle using [random] and, when possible, swaps away
     * adjacent duplicate card IDs so the same card never appears back-to-back.
     */
    fun shuffleQueue(
        cards: List<FlashcardItem>,
        random: kotlin.random.Random = SecureKotlinRandom
    ): List<FlashcardItem> {
        if (cards.size <= 1) return cards.toList()
        val result = cards.toMutableList()
        for (i in result.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            if (i != j) {
                val tmp = result[i]
                result[i] = result[j]
                result[j] = tmp
            }
        }
        for (i in 1 until result.size) {
            if (result[i].id == result[i - 1].id) {
                val id = result[i].id
                val candidates = result.indices.filter { idx ->
                    result[idx].id != id &&
                        (idx == 0 || result[idx - 1].id != id) &&
                        (idx == result.lastIndex || result[idx + 1].id != id) &&
                        result[i - 1].id != result[idx].id &&
                        (i == result.lastIndex || result[i + 1].id != result[idx].id)
                }
                if (candidates.isNotEmpty()) {
                    val swapIdx = candidates[random.nextInt(candidates.size)]
                    val tmp = result[i]
                    result[i] = result[swapIdx]
                    result[swapIdx] = tmp
                }
            }
        }
        return result
    }

    /**
     * Builds an Anki study queue prioritized from:
     * 1. Overdue LEARNING cards
     * 2. Overdue REVIEW/MASTERED cards
     * 3. NEW cards (up to [maxNewPerSession])
     * Skips any [buriedCardIds] buried for today.
     * By default ([shuffleOrder] = true), card selection and placement inside the flashcard
     * session are randomized so learners practice genuine active recall instead of list order.
     * If [cramMode] is true, includes shuffled cards from the deck for free practice.
     */
    fun buildStudyQueue(
        cards: List<FlashcardItem>,
        progressMap: Map<String, CardSrsProgress>,
        nowMillis: Long = System.currentTimeMillis(),
        maxNewPerSession: Int = 20,
        cramMode: Boolean = false,
        buriedCardIds: Set<String> = emptySet(),
        shuffleOrder: Boolean = true,
        random: kotlin.random.Random = SecureKotlinRandom
    ): List<FlashcardItem> {
        val eligible = (if (buriedCardIds.isEmpty()) cards else cards.filter { it.id !in buriedCardIds })
            .distinctBy { it.id }
        if (eligible.isEmpty()) return emptyList()
        if (cramMode) return shuffleQueue(eligible, random).take(30)

        val learning = mutableListOf<FlashcardItem>()
        val dueReviews = mutableListOf<FlashcardItem>()
        val freshNew = mutableListOf<FlashcardItem>()

        for (card in eligible) {
            val p = progressMap[card.id]
            when {
                p == null || p.state == CardSrsState.NEW -> freshNew.add(card)
                p.state == CardSrsState.LEARNING -> learning.add(card)
                p.nextReviewAtMillis <= nowMillis -> dueReviews.add(card)
            }
        }

        if (!shuffleOrder) {
            return learning.sortedBy { progressMap[it.id]?.nextReviewAtMillis ?: 0L } +
                dueReviews.sortedBy { progressMap[it.id]?.nextReviewAtMillis ?: 0L } +
                freshNew.take(maxNewPerSession)
        }

        val pickedNew = shuffleQueue(freshNew, random).take(maxNewPerSession)
        val combined = learning + dueReviews + pickedNew
        return shuffleQueue(combined, random)
    }

    /**
     * Mastery-loop rule: a card is only removed from the active study session when graded
     * [AnkiGrade.EASY] ("Mudah"). All other grades ([AnkiGrade.AGAIN], [AnkiGrade.HARD],
     * [AnkiGrade.GOOD]) return a valid insertion index so the card always reappears until
     * every card in the session has been marked Mudah.
     *
     * Spacing scales proportionally with [remainingSize] so cards never loop closely
     * together in large (50+) sessions:
     * - [AnkiGrade.AGAIN]: returns sooner than HARD/GOOD, in [max(4, ceil(n * 0.25)), ceil(n * 0.50)]
     * - [AnkiGrade.HARD]: returns in [max(5, ceil(n * 0.40)), ceil(n * 0.65)]
     * - [AnkiGrade.GOOD]: returns rarely, far back in [max(7, ceil(n * 0.75)), n]
     * - [AnkiGrade.EASY]: returns `null` (card leaves session permanently)
     *
     * When [unseenCount] > 0, the card is also placed after all remaining unseen cards so
     * every card in the session gets a turn before any card repeats. Within the repeat zone
     * after unseen cards, AGAIN stays toward the front, HARD in the middle, and GOOD at the
     * far back.
     */
    fun requeueIndexUntilEasy(
        grade: AnkiGrade,
        remainingSize: Int,
        unseenCount: Int = 0,
        random: kotlin.random.Random = SecureKotlinRandom
    ): Int? {
        if (grade == AnkiGrade.EASY) return null
        if (remainingSize <= 0) return 0

        val n = remainingSize
        val (rawBaseMin, rawBaseMax) = when (grade) {
            AnkiGrade.AGAIN -> maxOf(4, ceil(n * 0.25).toInt()) to maxOf(4, ceil(n * 0.50).toInt())
            AnkiGrade.HARD -> maxOf(5, ceil(n * 0.40).toInt()) to maxOf(5, ceil(n * 0.65).toInt())
            AnkiGrade.GOOD -> maxOf(7, ceil(n * 0.75).toInt()) to n
            AnkiGrade.EASY -> return null
        }
        val baseMin = rawBaseMin.coerceIn(1, n)
        val baseMax = rawBaseMax.coerceIn(baseMin, n)

        val clampedUnseen = unseenCount.coerceIn(0, n)
        val (effectiveMin, effectiveMax) = if (clampedUnseen > 0) {
            val seenInQueue = (n - clampedUnseen).coerceAtLeast(0)
            val (zoneMin, zoneMax) = when (grade) {
                AnkiGrade.AGAIN -> clampedUnseen to (clampedUnseen + seenInQueue / 2)
                AnkiGrade.HARD -> (clampedUnseen + seenInQueue / 4) to (clampedUnseen + (seenInQueue * 3) / 4)
                AnkiGrade.GOOD -> (clampedUnseen + (seenInQueue * 3) / 4) to n
                AnkiGrade.EASY -> return null
            }
            val minIdx = maxOf(baseMin, zoneMin).coerceIn(1, n)
            val maxIdx = maxOf(minIdx, maxOf(baseMax, zoneMax)).coerceIn(minIdx, n)
            minIdx to maxIdx
        } else {
            baseMin to baseMax
        }

        return if (effectiveMin >= effectiveMax) {
            effectiveMin
        } else {
            random.nextInt(effectiveMin, effectiveMax + 1)
        }
    }
}
