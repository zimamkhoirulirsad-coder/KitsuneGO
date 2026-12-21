package com.example.data.anki

/**
 * Katalog deck KitsuneGo FINAL: Irodori A1 per bab + Bunpou/Kanji per bab A1 +
 * JLPT N5 (79/778/119) + N4 (166/740/189) + N3 (367/2178/248) lengkap +
 * Irodori A2 (Kotoba 1254+1847, Bunpou 451, Kanji turunan 521) + suplemen
 * (Bunpou umum 40, Hiragana 46, Katakana 46). Dirakit 12 Des 2026.
 * Atribusi lisensi data ada di kepala tiap file deck (CC BY-SA 4.0, MIT,
 * ©The Japan Foundation) dan wajib tampil di halaman Tentang/Lisensi aplikasi.
 */
object AnkiDeckCatalog {

    val builtInDecks: List<FlashcardDeck> by lazy {
        IrodoriPdfDecks.decks + BunpouPerBab.decks + KanjiPerBab.decks +
        JlptN5Decks.decks + JlptN4Decks.decks + JlptN3Decks.decks +
        IrodoriA2KotobaA21.decks + IrodoriA2KotobaA22.decks +
        IrodoriA2Bunpou.decks + IrodoriA2Kanji.decks + listOf(
        FlashcardDeck(
            id = "deck_kanji_n5",
            title = "Kanji JLPT N5 Lengkap",
            subtitle = "79 kanji N5 lengkap: on/kun, goresan & contoh kata",
            category = DeckCategory.KANJI,
            levelBadge = "N5 • 79",
            accent = DeckAccent.TORII
        ),
        FlashcardDeck(
            id = "deck_kotoba_n5",
            title = "Kotoba JLPT N5 Lengkap",
            subtitle = "778 kosakata N5 lengkap furigana, romaji & contoh kalimat",
            category = DeckCategory.KOTOBA,
            levelBadge = "N5 • 778",
            accent = DeckAccent.SORA
        ),
        FlashcardDeck(
            id = "deck_kanji_n4",
            title = "Kanji JLPT N4 Lengkap",
            subtitle = "166 kanji N4 lengkap: on/kun, goresan & contoh kata",
            category = DeckCategory.KANJI,
            levelBadge = "N4 • 166",
            accent = DeckAccent.FUJI
        ),
        FlashcardDeck(
            id = "deck_kotoba_n4",
            title = "Kotoba JLPT N4 Lengkap",
            subtitle = "740 kosakata N4 lengkap furigana, romaji & contoh kalimat",
            category = DeckCategory.KOTOBA,
            levelBadge = "N4 • 740",
            accent = DeckAccent.MATCHA
        ),
        FlashcardDeck(
            id = "deck_bunpou",
            title = "Bunpou & Pola Kalimat N5–N4",
            subtitle = "40 pola tata bahasa inti lengkap contoh & catatan penggunaan",
            category = DeckCategory.BUNPOU,
            levelBadge = "N5–N4 • 40",
            accent = DeckAccent.KOBAN
        ),
        FlashcardDeck(
            id = "deck_hiragana",
            title = "Hiragana Lengkap (あ–ん)",
            subtitle = "46 huruf dasar hiragana, romaji, urutan goresan & contoh kata",
            category = DeckCategory.KANA,
            levelBadge = "Kana • 46",
            accent = DeckAccent.SAKURA
        ),
        FlashcardDeck(
            id = "deck_katakana",
            title = "Katakana Lengkap (ア–ン)",
            subtitle = "46 huruf dasar katakana untuk kata serapan asing & nama",
            category = DeckCategory.KANA,
            levelBadge = "Kana • 46",
            accent = DeckAccent.SORA
        )
    )
    }

    val builtInCards: List<FlashcardItem> by lazy {
        IrodoriPdfDecks.allCards +
            BunpouPerBab.cards +
            KanjiPerBab.cards +
            JlptN5Decks.kanjiCards +
            JlptN5Decks.kotobaCards +
            JlptN5Decks.bunpouCards +
            JlptN4Decks.kanjiCards +
            JlptN4Decks.kotobaCards +
            JlptN4Decks.bunpouCards +
            JlptN3Decks.kanjiCards +
            JlptN3Decks.kotobaCards +
            JlptN3Decks.bunpouCards +
            IrodoriA2KotobaA21.cards +
            IrodoriA2KotobaA22.cards +
            IrodoriA2Bunpou.cards +
            IrodoriA2Kanji.cards +
            AnkiDeckKanaAndGrammar.bunpouCards +
            AnkiDeckKanaAndGrammar.hiraganaCards +
            AnkiDeckKanaAndGrammar.katakanaCards
    }

    val builtInCardsByDeck: Map<String, List<FlashcardItem>> by lazy {
        builtInCards.groupBy { it.deckId }
    }
}
