package com.example

import com.example.data.anki.AnkiDeckCatalog
import com.example.data.anki.AnkiGrade
import com.example.data.anki.AnkiSrsEngine
import com.example.data.anki.CardSrsState
import com.example.data.anki.StudyTrack
import com.example.data.tryout.TryoutExamBank
import com.example.data.tryout.TryoutExamType
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Local unit tests verifying all imported KitsuneGo study decks, flashcards, Anki SRS, curriculum tracks, and tryout banks.
 */
class ExampleUnitTest {

  @Test
  fun ankiDeckCatalog_containsFullImportedCatalog() {
    val decks = AnkiDeckCatalog.builtInDecks
    val cards = AnkiDeckCatalog.builtInCards
    assertEquals(165, decks.size)
    assertEquals(10081, cards.size)

    val deckIds = decks.map { it.id }.toSet()
    assertEquals(165, deckIds.size)
    assertTrue("All cards must belong to an existing deck", cards.all { it.deckId in deckIds })
    assertTrue("All cards must have non-blank front", cards.all { it.front.isNotBlank() })
    assertTrue("All cards must have non-blank Indonesian meaning", cards.all { it.meaningId.isNotBlank() })
    assertEquals("All card IDs must be unique", cards.size, cards.map { it.id }.toSet().size)
  }

  @Test
  fun studyTracks_coverAllBuiltInDecksCleanly() {
    val decks = AnkiDeckCatalog.builtInDecks
    assertEquals(2, decks.count { StudyTrack.KANA_BASICS.matches(it) })
    assertEquals(45, decks.count { StudyTrack.IRODORI_A1.matches(it) })
    assertEquals(54, decks.count { StudyTrack.IRODORI_A2_1.matches(it) })
    assertEquals(54, decks.count { StudyTrack.IRODORI_A2_2.matches(it) })
    assertEquals(153, decks.count { StudyTrack.IRODORI_ALL.matches(it) })
    assertEquals(4, decks.count { StudyTrack.JLPT_N5.matches(it) })
    assertEquals(4, decks.count { StudyTrack.JLPT_N4.matches(it) })
    assertEquals(3, decks.count { StudyTrack.JLPT_N3.matches(it) })
    assertEquals(10, decks.count { StudyTrack.JLPT_ALL.matches(it) })

    val specificTracks = listOf(
      StudyTrack.KANA_BASICS,
      StudyTrack.IRODORI_A1,
      StudyTrack.IRODORI_A2_1,
      StudyTrack.IRODORI_A2_2,
      StudyTrack.JLPT_N5,
      StudyTrack.JLPT_N4,
      StudyTrack.JLPT_N3
    )
    assertTrue(
      "Every built-in deck must belong to at least one specific StudyTrack",
      decks.all { deck -> specificTracks.any { it.matches(deck) } }
    )
  }

  @Test
  fun ankiSrsEngine_followsAuthenticAnkiLearningStepsRandomizationAndBuryFilter() {
    val cardId = "test_card_1"
    val now = 1_000_000L

    // NEW card previews match classic Anki steps: 1m / 6m / 10m / 4d
    assertEquals("1 mnt", AnkiSrsEngine.previewIntervalLabel(null, cardId, AnkiGrade.AGAIN))
    assertEquals("6 mnt", AnkiSrsEngine.previewIntervalLabel(null, cardId, AnkiGrade.HARD))
    assertEquals("10 mnt", AnkiSrsEngine.previewIntervalLabel(null, cardId, AnkiGrade.GOOD))
    assertEquals("4 hari", AnkiSrsEngine.previewIntervalLabel(null, cardId, AnkiGrade.EASY))

    // First GOOD puts card into LEARNING (10m) so it re-queues in-session
    val step1 = AnkiSrsEngine.scheduleNext(null, cardId, AnkiGrade.GOOD, now)
    assertEquals(CardSrsState.LEARNING, step1.state)
    assertEquals(10L, step1.intervalMinutes)

    // Second GOOD graduates LEARNING card to REVIEW (1 day)
    val graduated = AnkiSrsEngine.scheduleNext(step1, cardId, AnkiGrade.GOOD, now + 600_000L)
    assertEquals(CardSrsState.REVIEW, graduated.state)
    assertEquals(1440L, graduated.intervalMinutes)
    assertEquals("1 hari", AnkiSrsEngine.formatInterval(graduated.intervalMinutes))

    // Buried cards are excluded from study queues and due counts
    val sampleCards = AnkiDeckCatalog.builtInCards.take(30)
    val buriedId = sampleCards.first().id
    val queue = AnkiSrsEngine.buildStudyQueue(
      cards = sampleCards,
      progressMap = emptyMap(),
      buriedCardIds = setOf(buriedId),
      random = Random(42)
    )
    assertEquals(20, queue.size)
    assertFalse(queue.any { it.id == buriedId })

    // Study queue order is randomized by default (different from sequential input order)
    val sequentialIds = sampleCards.take(20).map { it.id }
    val shuffledA = AnkiSrsEngine.buildStudyQueue(sampleCards, emptyMap(), random = Random(11)).map { it.id }
    val shuffledB = AnkiSrsEngine.buildStudyQueue(sampleCards, emptyMap(), random = Random(99)).map { it.id }
    assertNotEquals(sequentialIds, shuffledA)
    assertNotEquals(shuffledA, shuffledB)
  }

  @Test
  fun tryoutExamBank_buildsAllFourExamTypesAndOfficialSamples() {
    assertEquals(15, TryoutExamBank.buildExamQuestions(TryoutExamType.JLPT_N5).size)
    assertEquals(10, TryoutExamBank.buildExamQuestions(TryoutExamType.JLPT_N4).size)
    assertEquals(10, TryoutExamBank.buildExamQuestions(TryoutExamType.JLPT_N3).size)
    assertEquals(15, TryoutExamBank.buildExamQuestions(TryoutExamType.JFT_BASIC).size)
    assertEquals(9, TryoutExamBank.jftContohResmi.size)
  }

  @Test
  fun ankiSrsEngine_repeatsAllGradesUntilEasy() {
    val rng = Random(7)

    // AGAIN, HARD, and GOOD must always requeue the card even if it is the last card remaining
    for (grade in listOf(AnkiGrade.AGAIN, AnkiGrade.HARD, AnkiGrade.GOOD)) {
      assertEquals(0, AnkiSrsEngine.requeueIndexUntilEasy(grade, remainingSize = 0, random = rng))
      val nextIdx = AnkiSrsEngine.requeueIndexUntilEasy(grade, remainingSize = 10, random = rng)
      assertTrue("Non-EASY grade $grade must requeue", nextIdx != null && nextIdx in 1..10)
    }

    // Only EASY removes the card from the session queue
    assertEquals(null, AnkiSrsEngine.requeueIndexUntilEasy(AnkiGrade.EASY, remainingSize = 0, random = rng))
    assertEquals(null, AnkiSrsEngine.requeueIndexUntilEasy(AnkiGrade.EASY, remainingSize = 10, random = rng))

    // Ordering check: AGAIN returns sooner than HARD, which returns sooner than GOOD
    val againPositions = (0 until 200).map {
      AnkiSrsEngine.requeueIndexUntilEasy(AnkiGrade.AGAIN, remainingSize = 50, random = Random(100 + it))!!
    }
    val hardPositions = (0 until 200).map {
      AnkiSrsEngine.requeueIndexUntilEasy(AnkiGrade.HARD, remainingSize = 50, random = Random(200 + it))!!
    }
    val goodPositions = (0 until 200).map {
      AnkiSrsEngine.requeueIndexUntilEasy(AnkiGrade.GOOD, remainingSize = 50, random = Random(300 + it))!!
    }
    // Proportional ranges for remainingSize = 50:
    // AGAIN: 13..25 (25%..50%), HARD: 20..33 (40%..65%), GOOD: 38..50 (75%..100%)
    assertTrue("AGAIN for n=50 should be in 13..25 (got ${againPositions.min()}..${againPositions.max()})", againPositions.all { it in 13..25 })
    assertTrue("HARD for n=50 should be in 20..33 (got ${hardPositions.min()}..${hardPositions.max()})", hardPositions.all { it in 20..33 })
    assertTrue("GOOD for n=50 should be in 38..50 (got ${goodPositions.min()}..${goodPositions.max()})", goodPositions.all { it in 38..50 })
    assertTrue("AGAIN average (${againPositions.average()}) should be < HARD average (${hardPositions.average()})", againPositions.average() < hardPositions.average())
    assertTrue("HARD average (${hardPositions.average()}) should be < GOOD average (${goodPositions.average()})", hardPositions.average() < goodPositions.average())
    assertTrue("AGAIN should vary randomly", againPositions.toSet().size >= 3)
    assertTrue("HARD should vary randomly", hardPositions.toSet().size >= 3)
    assertTrue("GOOD should vary randomly", goodPositions.toSet().size >= 3)

    // Small remaining sizes never return 0 and respect floor spacing
    for (remaining in 1..4) {
      for (grade in listOf(AnkiGrade.AGAIN, AnkiGrade.HARD, AnkiGrade.GOOD)) {
        val pos = AnkiSrsEngine.requeueIndexUntilEasy(grade, remainingSize = remaining, random = Random(remaining))!!
        assertEquals("Small remaining=$remaining grade=$grade should go to end", remaining, pos)
      }
    }

    // With unseenCount > 0, non-EASY cards must always be inserted at or after unseenCount
    for (grade in listOf(AnkiGrade.AGAIN, AnkiGrade.HARD, AnkiGrade.GOOD)) {
      val positions = (0 until 50).map {
        AnkiSrsEngine.requeueIndexUntilEasy(
          grade = grade,
          remainingSize = 50,
          unseenCount = 35,
          random = Random(500 + it)
        )!!
      }
      assertTrue(
        "$grade with unseenCount=35 must be placed >= 35 (got ${positions.min()}..${positions.max()})",
        positions.all { it in 35..50 }
      )
    }
  }

  @Test
  fun ankiSrsEngine_fiftyPlusCardSessionSpacingAndFairness() {
    val cards = AnkiDeckCatalog.builtInCards.take(60)
    val rng = Random(2026)
    val queue = AnkiSrsEngine.shuffleQueue(cards, random = rng).toMutableList()
    val seenIds = mutableSetOf<String>()
    val easyIds = mutableSetOf<String>()
    val lastSeenTurn = mutableMapOf<String, Int>()
    val lastGrade = mutableMapOf<String, AnkiGrade>()
    val gradeCounts = mutableMapOf<AnkiGrade, Int>()
    val turnHistory = mutableListOf<String>()

    val goodRepeatGaps = mutableListOf<Int>()
    val hardRepeatGaps = mutableListOf<Int>()
    val againRepeatGaps = mutableListOf<Int>()

    // Simulate 160 turns of mixed realistic grading (AGAIN/HARD/GOOD/EASY)
    val totalTurns = 160
    for (turn in 0 until totalTurns) {
      if (queue.isEmpty()) break
      val card = queue.removeAt(0)
      turnHistory.add(card.id)

      // EASY cards must never reappear
      assertFalse("EASY card ${card.id} reappeared at turn $turn", card.id in easyIds)

      // Verify minimum repeat distance whenever a card reappears
      val prevTurn = lastSeenTurn[card.id]
      if (prevTurn != null) {
        val gap = turn - prevTurn
        val prevGrade = lastGrade[card.id]!!
        // Never close together (real minimum distance scaled to active queue)
        val remainingCount = queue.size + 1
        val minExpectedGap = when (prevGrade) {
          AnkiGrade.AGAIN -> maxOf(4, kotlin.math.ceil(remainingCount * 0.20).toInt())
          AnkiGrade.HARD -> maxOf(5, kotlin.math.ceil(remainingCount * 0.30).toInt())
          AnkiGrade.GOOD -> maxOf(7, kotlin.math.ceil(remainingCount * 0.60).toInt())
          AnkiGrade.EASY -> Int.MAX_VALUE
        }
        assertTrue(
          "Card ${card.id} (prevGrade=$prevGrade) repeated too soon at turn $turn after turn $prevTurn (gap=$gap, minExpected=$minExpectedGap, remaining=$remainingCount)",
          gap >= minExpectedGap
        )
        when (prevGrade) {
          AnkiGrade.AGAIN -> againRepeatGaps.add(gap)
          AnkiGrade.HARD -> hardRepeatGaps.add(gap)
          AnkiGrade.GOOD -> goodRepeatGaps.add(gap)
          AnkiGrade.EASY -> {}
        }
      }

      // First-pass fairness: simulate realistic grades (25% AGAIN, 25% HARD, 30% GOOD, 20% EASY)
      val grade = when (val roll = rng.nextInt(100)) {
        in 0 until 25 -> AnkiGrade.AGAIN
        in 25 until 50 -> AnkiGrade.HARD
        in 50 until 80 -> AnkiGrade.GOOD
        else -> AnkiGrade.EASY
      }
      gradeCounts[grade] = (gradeCounts[grade] ?: 0) + 1
      seenIds.add(card.id)
      lastSeenTurn[card.id] = turn
      lastGrade[card.id] = grade

      val unseenCount = queue.count { it.id !in seenIds }
      val insertAt = AnkiSrsEngine.requeueIndexUntilEasy(
        grade = grade,
        remainingSize = queue.size,
        unseenCount = unseenCount,
        random = rng
      )
      if (insertAt == null) {
        easyIds.add(card.id)
      } else {
        queue.add(insertAt, card)
      }
    }

    // ALL 60 cards must appear in the first 60 turns before ANY card repeats
    val firstPass = turnHistory.take(cards.size)
    assertEquals(
      "All ${cards.size} unique cards must appear once before any repeats",
      cards.size,
      firstPass.toSet().size
    )

    // No single card may dominate the session
    val appearances = turnHistory.groupingBy { it }.eachCount()
    val maxAppearances = appearances.values.maxOrNull() ?: 0
    val minAppearances = appearances.values.minOrNull() ?: 0
    assertTrue(
      "No card should dominate (max=$maxAppearances, min=$minAppearances, counts=${appearances.values.sorted()})",
      maxAppearances <= 8
    )

    // GOOD cards must repeat far back (much later than AGAIN on average)
    assertTrue("Expected AGAIN repeats in simulation", againRepeatGaps.isNotEmpty())
    assertTrue("Expected HARD repeats in simulation", hardRepeatGaps.isNotEmpty())
    assertTrue("Expected GOOD repeats in simulation", goodRepeatGaps.isNotEmpty())
    assertTrue(
      "GOOD avg gap (${goodRepeatGaps.average()}) must be > AGAIN avg gap (${againRepeatGaps.average()})",
      goodRepeatGaps.average() > againRepeatGaps.average()
    )
    assertTrue(
      "GOOD avg gap (${goodRepeatGaps.average()}) must be > HARD avg gap (${hardRepeatGaps.average()})",
      goodRepeatGaps.average() > hardRepeatGaps.average()
    )
  }

  @Test
  fun ankiSrsEngine_buildStudyQueueDeduplicatesInputCards() {
    val base = AnkiDeckCatalog.builtInCards.take(30)
    val duplicated = base + base
    val queue = AnkiSrsEngine.buildStudyQueue(
      cards = duplicated,
      progressMap = emptyMap(),
      maxNewPerSession = 50,
      random = Random(42)
    )
    assertEquals(30, queue.size)
    assertEquals(30, queue.map { it.id }.toSet().size)
  }

  @Test
  fun ankiSrsEngine_shuffleQueueAvoidsConsecutiveDuplicates() {
    val base = AnkiDeckCatalog.builtInCards.take(5)
    val withDuplicates = base + base + base // 15 cards, each ID repeated 3 times
    for (seed in 1..20) {
      val shuffled = AnkiSrsEngine.shuffleQueue(withDuplicates, random = Random(seed))
      assertEquals(withDuplicates.size, shuffled.size)
      for (i in 1 until shuffled.size) {
        assertNotEquals(
          "Adjacent duplicate card ID ${shuffled[i].id} found for seed=$seed at index $i",
          shuffled[i - 1].id,
          shuffled[i].id
        )
      }
    }
  }
}
