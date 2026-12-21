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

    // AGAIN must place the card far away (at least max(4, ceil(n * 0.5)) capped at n), never immediately next
    val smallCases = listOf(
      1 to 1,
      2 to 2,
      3 to 3,
      4 to 4,
      5 to 4,
      6 to 4,
      10 to 5,
      19 to 10,
      20 to 10,
      40 to 20
    )
    for ((remaining, expectedMin) in smallCases) {
      val positions = (0 until 100).map {
        AnkiSrsEngine.requeueIndexUntilEasy(AnkiGrade.AGAIN, remainingSize = remaining, random = Random(100 + it))!!
      }
      assertTrue(
        "AGAIN for remaining=$remaining must never return 0",
        positions.all { it >= 1 }
      )
      assertTrue(
        "AGAIN for remaining=$remaining must be >= $expectedMin and <= $remaining (got ${positions.min()}..${positions.max()})",
        positions.all { it in expectedMin..remaining }
      )
      if (remaining >= 5) {
        assertTrue(
          "AGAIN for remaining=$remaining should vary randomly (got $positions)",
          positions.toSet().size >= 2
        )
      }
    }

    // HARD and GOOD keep their existing spacing ranges (3..4 and 5..7)
    val hardPositions = (0 until 50).map {
      AnkiSrsEngine.requeueIndexUntilEasy(AnkiGrade.HARD, remainingSize = 20, random = Random(it))!!
    }
    val goodPositions = (0 until 50).map {
      AnkiSrsEngine.requeueIndexUntilEasy(AnkiGrade.GOOD, remainingSize = 20, random = Random(it))!!
    }
    assertTrue("HARD should stay in 3..4", hardPositions.all { it in 3..4 })
    assertTrue("GOOD should stay in 5..7", goodPositions.all { it in 5..7 })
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
