package com.example

import com.example.data.anki.AnkiDeckCatalog
import com.example.data.anki.DeckCategory
import com.example.data.anki.IrodoriPdfDecks
import com.example.data.local.JapaneseLevel
import com.example.data.local.LearningGoal
import com.example.data.local.UserOnboardingProfile
import org.junit.Assert.*
import org.junit.Test

/**
 * Local unit tests verifying core Anki deck catalog initialization and onboarding recommendations.
 */
class ExampleUnitTest {
  @Test
  fun ankiDeckCatalog_initializesCleanly() {
    val decks = AnkiDeckCatalog.builtInDecks
    val cards = AnkiDeckCatalog.builtInCards
    assertEquals(25, decks.size)
    assertEquals(18, IrodoriPdfDecks.decks.size)
    assertEquals(841, IrodoriPdfDecks.allCards.size)
    assertTrue(cards.size > 1100)
    assertTrue(IrodoriPdfDecks.allCards.all { it.front.isNotBlank() && it.meaningId.isNotBlank() })
  }

  @Test
  fun onboardingProfile_alwaysRecommendsExistingBuiltInDeck() {
    val validDeckIds = AnkiDeckCatalog.builtInDecks.map { it.id }.toSet()
    val selectableCategories = DeckCategory.entries.filter { it != DeckCategory.CUSTOM }
    for (goal in LearningGoal.entries) {
      for (level in JapaneseLevel.entries) {
        for (cat in selectableCategories) {
          val profile = UserOnboardingProfile(
            completed = true,
            goal = goal,
            level = level,
            focusCategories = setOf(cat)
          )
          assertTrue(
            "Deck ${profile.recommendedDeckId} not found for $goal/$level/$cat",
            profile.recommendedDeckId in validDeckIds
          )
          assertTrue(profile.recommendedDeckLabel.isNotBlank())
        }
      }
    }
  }
}
