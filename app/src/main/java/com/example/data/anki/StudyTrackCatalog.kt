package com.example.data.anki

import androidx.compose.runtime.Immutable

enum class StudyTrackGroup(val labelId: String) {
    BASICS("Dasar & Huruf"),
    IRODORI("Seri Irodori (JFT-Basic)"),
    JLPT("Seri JLPT Lengkap"),
    OTHER("Lainnya")
}

/**
 * Structured study curriculum tracks so learners can focus cleanly on a single textbook
 * or exam level (e.g., Irodori A1 Dasar, Irodori A2-1, JLPT N5, JLPT N4, JLPT N3)
 * without being overwhelmed by all 165+ decks at once.
 */
@Immutable
enum class StudyTrack(
    val id: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val badge: String,
    val group: StudyTrackGroup,
    val accent: DeckAccent
) {
    KANA_BASICS(
        id = "track_kana",
        title = "Huruf Dasar (Kana)",
        shortTitle = "Huruf Kana",
        subtitle = "Hiragana & Katakana lengkap 46 huruf dasar + goresan",
        badge = "Kana",
        group = StudyTrackGroup.BASICS,
        accent = DeckAccent.SAKURA
    ),
    IRODORI_A1(
        id = "track_irodori_a1",
        title = "Irodori A1 — Dasar (入門)",
        shortTitle = "Irodori A1",
        subtitle = "Kotoba Bab 1–18, Bunpou Bab 2–18 & Kanji Bab 3–12",
        badge = "A1 • 入門",
        group = StudyTrackGroup.IRODORI,
        accent = DeckAccent.TORII
    ),
    IRODORI_A2_1(
        id = "track_irodori_a21",
        title = "Irodori A2-1 — Pemula 1 (初級1)",
        shortTitle = "Irodori A2-1",
        subtitle = "Buku Oren • Kotoba, Bunpou & Kanji Bab 1–18",
        badge = "A2 • 初級1",
        group = StudyTrackGroup.IRODORI,
        accent = DeckAccent.KOBAN
    ),
    IRODORI_A2_2(
        id = "track_irodori_a22",
        title = "Irodori A2-2 — Pemula 2 (初級2)",
        shortTitle = "Irodori A2-2",
        subtitle = "Buku Kuning • Kotoba, Bunpou & Kanji Bab 1–18",
        badge = "A2 • 初級2",
        group = StudyTrackGroup.IRODORI,
        accent = DeckAccent.MATCHA
    ),
    IRODORI_ALL(
        id = "track_irodori_all",
        title = "Semua Seri Irodori (A1 + A2)",
        shortTitle = "Semua Irodori",
        subtitle = "Gabungan lengkap Irodori A1 Dasar, A2-1 & A2-2",
        badge = "A1–A2",
        group = StudyTrackGroup.IRODORI,
        accent = DeckAccent.SORA
    ),
    JLPT_N5(
        id = "track_jlpt_n5",
        title = "JLPT N5 Lengkap",
        shortTitle = "JLPT N5",
        subtitle = "Kanji N5 (79), Kotoba N5 (778), Bunpou N5 (119) & Dasar",
        badge = "JLPT N5",
        group = StudyTrackGroup.JLPT,
        accent = DeckAccent.SORA
    ),
    JLPT_N4(
        id = "track_jlpt_n4",
        title = "JLPT N4 Lengkap",
        shortTitle = "JLPT N4",
        subtitle = "Kanji N4 (166), Kotoba N4 (740), Bunpou N4 (189) & Pola N5–N4",
        badge = "JLPT N4",
        group = StudyTrackGroup.JLPT,
        accent = DeckAccent.FUJI
    ),
    JLPT_N3(
        id = "track_jlpt_n3",
        title = "JLPT N3 Lengkap",
        shortTitle = "JLPT N3",
        subtitle = "Kanji N3 (367), Kotoba N3 (2.178) & Bunpou N3 (248)",
        badge = "JLPT N3",
        group = StudyTrackGroup.JLPT,
        accent = DeckAccent.TORII
    ),
    JLPT_ALL(
        id = "track_jlpt_all",
        title = "Semua JLPT (N5 – N3)",
        shortTitle = "Semua JLPT",
        subtitle = "Seluruh deck Kanji, Kotoba & Bunpou JLPT N5, N4 & N3",
        badge = "N5–N3",
        group = StudyTrackGroup.JLPT,
        accent = DeckAccent.FUJI
    ),
    CUSTOM_AND_GLOBAL(
        id = "track_custom",
        title = "Deck Kustom & Materi Global",
        shortTitle = "Deck Kustom",
        subtitle = "Deck buatanmu sendiri & materi tambahan resmi dari Sensei",
        badge = "Kustom",
        group = StudyTrackGroup.OTHER,
        accent = DeckAccent.MATCHA
    ),
    ALL(
        id = "track_all",
        title = "Semua Materi Lengkap",
        shortTitle = "Semua Materi",
        subtitle = "Tampilkan seluruh 165+ deck Irodori, JLPT & Kana sekaligus",
        badge = "Semua",
        group = StudyTrackGroup.OTHER,
        accent = DeckAccent.TORII
    );

    fun matches(deck: FlashcardDeck): Boolean = when (this) {
        ALL -> true
        KANA_BASICS -> deck.id == "deck_hiragana" || deck.id == "deck_katakana" || deck.category == DeckCategory.KANA
        IRODORI_A1 -> isIrodoriA1(deck)
        IRODORI_A2_1 -> isIrodoriA21(deck)
        IRODORI_A2_2 -> isIrodoriA22(deck)
        IRODORI_ALL -> isIrodoriA1(deck) || isIrodoriA21(deck) || isIrodoriA22(deck)
        JLPT_N5 -> isJlptN5(deck)
        JLPT_N4 -> isJlptN4(deck)
        JLPT_N3 -> isJlptN3(deck)
        JLPT_ALL -> isJlptN5(deck) || isJlptN4(deck) || isJlptN3(deck)
        CUSTOM_AND_GLOBAL -> deck.isCustom || deck.isGlobal
    }

    companion object {
        fun fromId(id: String?): StudyTrack? = entries.firstOrNull { it.id == id }

        private fun isIrodoriA1(deck: FlashcardDeck): Boolean {
            val id = deck.id
            if (id.startsWith("deck_irodori_") && !id.startsWith("deck_irodori_a2")) return true
            if (id.startsWith("deck_bunpou_bab")) return true
            if (id.startsWith("deck_kanji_bab")) return true
            return false
        }

        private fun isIrodoriA21(deck: FlashcardDeck): Boolean {
            val id = deck.id
            return id.startsWith("deck_irodori_a21_") ||
                id.startsWith("deck_bunpou_a21_") ||
                id.startsWith("deck_kanji_a21_")
        }

        private fun isIrodoriA22(deck: FlashcardDeck): Boolean {
            val id = deck.id
            return id.startsWith("deck_irodori_a22_") ||
                id.startsWith("deck_bunpou_a22_") ||
                id.startsWith("deck_kanji_a22_")
        }

        private fun isJlptN5(deck: FlashcardDeck): Boolean {
            val id = deck.id
            return id == "deck_kanji_n5" ||
                id == "deck_kotoba_n5" ||
                id == "deck_bunpou_n5" ||
                id == "deck_bunpou"
        }

        private fun isJlptN4(deck: FlashcardDeck): Boolean {
            val id = deck.id
            return id == "deck_kanji_n4" ||
                id == "deck_kotoba_n4" ||
                id == "deck_bunpou_n4" ||
                id == "deck_bunpou"
        }

        private fun isJlptN3(deck: FlashcardDeck): Boolean {
            val id = deck.id
            return id == "deck_kanji_n3" ||
                id == "deck_kotoba_n3" ||
                id == "deck_bunpou_n3"
        }
    }
}
