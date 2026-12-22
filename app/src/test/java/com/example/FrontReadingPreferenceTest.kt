package com.example

import com.example.data.anki.DeckCategory
import com.example.data.anki.FlashcardItem
import com.example.ui.screens.resolveFrontReadingState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FrontReadingPreferenceTest {

    private val vocabCard = FlashcardItem(
        id = "v1",
        deckId = "deck_n5",
        category = DeckCategory.VOCAB,
        front = "食べる",
        reading = "たべる",
        romaji = "taberu",
        meaningId = "makan"
    )

    private val kanjiCard = FlashcardItem(
        id = "k1",
        deckId = "deck_kanji",
        category = DeckCategory.KANJI,
        front = "食",
        reading = "ショク",
        romaji = "shoku",
        meaningId = "makan"
    )

    private val kanaCard = FlashcardItem(
        id = "ka1",
        deckId = "deck_kana",
        category = DeckCategory.KANA,
        front = "あ",
        reading = "あ",
        romaji = "a",
        meaningId = "a"
    )

    @Test
    fun bothEnabled_showsFuriganaAndRomaji_disablesPeek() {
        val state = resolveFrontReadingState(
            card = vocabCard,
            showFrontFurigana = true,
            showFrontRomaji = true,
            peekedReading = false,
            reverseMode = false
        )
        assertTrue(state.showFurigana)
        assertTrue(state.showRomaji)
        assertFalse(state.canPeekReading)
    }

    @Test
    fun furiganaOnly_showsOnlyFurigana_allowsPeekForRomaji() {
        val state = resolveFrontReadingState(
            card = vocabCard,
            showFrontFurigana = true,
            showFrontRomaji = false,
            peekedReading = false,
            reverseMode = false
        )
        assertTrue(state.showFurigana)
        assertFalse(state.showRomaji)
        assertTrue(state.canPeekReading)
    }

    @Test
    fun romajiOnly_showsOnlyRomaji_allowsPeekForFurigana() {
        val state = resolveFrontReadingState(
            card = vocabCard,
            showFrontFurigana = false,
            showFrontRomaji = true,
            peekedReading = false,
            reverseMode = false
        )
        assertFalse(state.showFurigana)
        assertTrue(state.showRomaji)
        assertTrue(state.canPeekReading)
    }

    @Test
    fun bothDisabled_hidesAll_allowsPeek() {
        val state = resolveFrontReadingState(
            card = vocabCard,
            showFrontFurigana = false,
            showFrontRomaji = false,
            peekedReading = false,
            reverseMode = false
        )
        assertFalse(state.showFurigana)
        assertFalse(state.showRomaji)
        assertTrue(state.canPeekReading)
    }

    @Test
    fun peekedReading_revealsBothAvailableReadings_disablesPeek() {
        val state = resolveFrontReadingState(
            card = vocabCard,
            showFrontFurigana = false,
            showFrontRomaji = false,
            peekedReading = true,
            reverseMode = false
        )
        assertTrue(state.showFurigana)
        assertTrue(state.showRomaji)
        assertFalse(state.canPeekReading)
    }

    @Test
    fun reverseMode_disablesPeek() {
        val state = resolveFrontReadingState(
            card = vocabCard,
            showFrontFurigana = false,
            showFrontRomaji = false,
            peekedReading = false,
            reverseMode = true
        )
        assertFalse(state.canPeekReading)
    }

    @Test
    fun kanjiCard_neverShowsFurigana_respectsRomajiToggle() {
        val onState = resolveFrontReadingState(
            card = kanjiCard,
            showFrontFurigana = true,
            showFrontRomaji = true,
            peekedReading = false,
            reverseMode = false
        )
        assertFalse(onState.showFurigana)
        assertTrue(onState.showRomaji)
        assertFalse(onState.canPeekReading)

        val offState = resolveFrontReadingState(
            card = kanjiCard,
            showFrontFurigana = false,
            showFrontRomaji = true,
            peekedReading = false,
            reverseMode = false
        )
        assertFalse(offState.showFurigana)
        assertTrue(offState.showRomaji)
        assertFalse(offState.canPeekReading)
    }

    @Test
    fun kanaCard_neverShowsRomajiOrDuplicateFurigana() {
        val state = resolveFrontReadingState(
            card = kanaCard,
            showFrontFurigana = true,
            showFrontRomaji = true,
            peekedReading = false,
            reverseMode = false
        )
        assertFalse(state.showFurigana)
        assertFalse(state.showRomaji)
        assertFalse(state.canPeekReading)

        val hiddenState = resolveFrontReadingState(
            card = kanaCard,
            showFrontFurigana = false,
            showFrontRomaji = false,
            peekedReading = false,
            reverseMode = false
        )
        assertFalse(hiddenState.canPeekReading)
    }

    @Test
    fun sameReadingAsFront_hidesDuplicateFurigana() {
        val hiraganaVocab = vocabCard.copy(front = "たべる", reading = "たべる", romaji = "taberu")
        val state = resolveFrontReadingState(
            card = hiraganaVocab,
            showFrontFurigana = true,
            showFrontRomaji = true,
            peekedReading = false,
            reverseMode = false
        )
        assertFalse(state.showFurigana)
        assertTrue(state.showRomaji)
        assertFalse(state.canPeekReading)
    }
}
