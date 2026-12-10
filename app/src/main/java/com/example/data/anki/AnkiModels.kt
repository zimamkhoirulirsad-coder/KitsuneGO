package com.example.data.anki

enum class DeckCategory(val labelId: String) {
    IRODORI("Irodori 入門"),
    KANA("Kana"),
    KOTOBA("Kotoba"),
    KANJI("Kanji"),
    BUNPOU("Bunpou"),
    CUSTOM("Buatan Saya")
}

enum class DeckAccent {
    TORII,
    MATCHA,
    SORA,
    FUJI,
    KOBAN,
    SAKURA
}

enum class CardSrsState {
    NEW,
    LEARNING,
    REVIEW,
    MASTERED
}

enum class AnkiGrade(
    val labelId: String,
    val shortHint: String,
    val firestoreConfidenceStep: Int,
    val remembered: Boolean
) {
    AGAIN("Ulangi", "Lupa", 0, false),
    HARD("Sulit", "Agak ragu", 1, true),
    GOOD("Baik", "Ingat pas", 2, true),
    EASY("Mudah", "Langsung hafal", 3, true)
}

data class FlashcardDeck(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: DeckCategory,
    val levelBadge: String,
    val accent: DeckAccent,
    val isCustom: Boolean = false
)

data class FlashcardItem(
    val id: String,
    val deckId: String,
    val category: DeckCategory,
    val front: String,
    val reading: String = "",
    val romaji: String = "",
    val meaningId: String,
    val onyomi: String = "",
    val kunyomi: String = "",
    val strokes: Int = 0,
    val exampleJp: String = "",
    val exampleReading: String = "",
    val exampleId: String = "",
    val noteId: String = "",
    val tag: String = "",
    val isCustom: Boolean = false
)

data class CardSrsProgress(
    val cardId: String,
    val state: CardSrsState = CardSrsState.NEW,
    val easeFactor: Float = 2.5f,
    val intervalMinutes: Long = 0L,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    val totalReviews: Int = 0,
    val correctReviews: Int = 0,
    val nextReviewAtMillis: Long = 0L,
    val lastReviewedAtMillis: Long = 0L
)

data class DeckDueCounts(
    val totalCards: Int,
    val newCount: Int,
    val learningCount: Int,
    val reviewCount: Int,
    val masteredCount: Int
) {
    val dueTotal: Int get() = newCount + learningCount + reviewCount
    val studiedCount: Int get() = (totalCards - newCount).coerceAtLeast(0)
}
