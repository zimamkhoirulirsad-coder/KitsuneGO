package com.example.data.anki

import androidx.compose.runtime.Immutable

@Immutable
enum class PracticeFlashcardMode(
    val labelId: String,
    val descriptionId: String,
    val category: DeckCategory
) {
    KANJI_SATUAN(
        labelId = "Kanji Satuan",
        descriptionId = "1 huruf kanji per kartu, acak sesuai rentang bab",
        category = DeckCategory.KANJI
    ),
    KOTOBA(
        labelId = "Kotoba",
        descriptionId = "Kosakata lengkap furigana & arti sesuai rentang bab",
        category = DeckCategory.KOTOBA
    )
}

@Immutable
enum class PracticeBookSource(
    val id: String,
    val shortTitle: String,
    val fullTitle: String,
    val badge: String,
    val accent: DeckAccent,
    val unitLabel: String,
    val isChapterBased: Boolean
) {
    IRODORI_A1(
        id = "book_irodori_a1",
        shortTitle = "Irodori A1",
        fullTitle = "Irodori A1 (入門)",
        badge = "A1",
        accent = DeckAccent.TORII,
        unitLabel = "Bab",
        isChapterBased = true
    ),
    IRODORI_A2_1(
        id = "book_irodori_a21",
        shortTitle = "Irodori A2-1",
        fullTitle = "Irodori A2-1 (初級1)",
        badge = "A2-1",
        accent = DeckAccent.KOBAN,
        unitLabel = "Bab",
        isChapterBased = true
    ),
    IRODORI_A2_2(
        id = "book_irodori_a22",
        shortTitle = "Irodori A2-2",
        fullTitle = "Irodori A2-2 (初級2)",
        badge = "A2-2",
        accent = DeckAccent.MATCHA,
        unitLabel = "Bab",
        isChapterBased = true
    ),
    JLPT_N5(
        id = "book_jlpt_n5",
        shortTitle = "JLPT N5",
        fullTitle = "JLPT N5 Lengkap",
        badge = "N5",
        accent = DeckAccent.SORA,
        unitLabel = "Bab",
        isChapterBased = false
    ),
    JLPT_N4(
        id = "book_jlpt_n4",
        shortTitle = "JLPT N4",
        fullTitle = "JLPT N4 Lengkap",
        badge = "N4",
        accent = DeckAccent.FUJI,
        unitLabel = "Bab",
        isChapterBased = false
    ),
    JLPT_N3(
        id = "book_jlpt_n3",
        shortTitle = "JLPT N3",
        fullTitle = "JLPT N3 Lengkap",
        badge = "N3",
        accent = DeckAccent.TORII,
        unitLabel = "Bab",
        isChapterBased = false
    );

    fun matchesDeck(deck: FlashcardDeck, mode: PracticeFlashcardMode): Boolean {
        val id = deck.id
        return when (this) {
            IRODORI_A1 -> when (mode) {
                PracticeFlashcardMode.KANJI_SATUAN -> id.startsWith("deck_kanji_bab")
                PracticeFlashcardMode.KOTOBA -> id.startsWith("deck_irodori_") && !id.startsWith("deck_irodori_a2")
            }
            IRODORI_A2_1 -> when (mode) {
                PracticeFlashcardMode.KANJI_SATUAN -> id.startsWith("deck_kanji_a21_")
                PracticeFlashcardMode.KOTOBA -> id.startsWith("deck_irodori_a21_")
            }
            IRODORI_A2_2 -> when (mode) {
                PracticeFlashcardMode.KANJI_SATUAN -> id.startsWith("deck_kanji_a22_")
                PracticeFlashcardMode.KOTOBA -> id.startsWith("deck_irodori_a22_")
            }
            JLPT_N5 -> when (mode) {
                PracticeFlashcardMode.KANJI_SATUAN -> id == "deck_kanji_n5"
                PracticeFlashcardMode.KOTOBA -> id == "deck_kotoba_n5"
            }
            JLPT_N4 -> when (mode) {
                PracticeFlashcardMode.KANJI_SATUAN -> id == "deck_kanji_n4"
                PracticeFlashcardMode.KOTOBA -> id == "deck_kotoba_n4"
            }
            JLPT_N3 -> when (mode) {
                PracticeFlashcardMode.KANJI_SATUAN -> id == "deck_kanji_n3"
                PracticeFlashcardMode.KOTOBA -> id == "deck_kotoba_n3"
            }
        }
    }

    companion object {
        fun availableForTrack(track: StudyTrack): List<PracticeBookSource> = when (track) {
            StudyTrack.IRODORI_A1 -> listOf(IRODORI_A1)
            StudyTrack.IRODORI_A2_1 -> listOf(IRODORI_A2_1)
            StudyTrack.IRODORI_A2_2 -> listOf(IRODORI_A2_2)
            StudyTrack.IRODORI_ALL -> listOf(IRODORI_A1, IRODORI_A2_1, IRODORI_A2_2)
            StudyTrack.JLPT_N5 -> listOf(JLPT_N5)
            StudyTrack.JLPT_N4 -> listOf(JLPT_N4)
            StudyTrack.JLPT_N3 -> listOf(JLPT_N3)
            StudyTrack.JLPT_ALL -> listOf(JLPT_N5, JLPT_N4, JLPT_N3)
            StudyTrack.KANA_BASICS,
            StudyTrack.CUSTOM_AND_GLOBAL,
            StudyTrack.ALL -> listOf(IRODORI_A1, IRODORI_A2_1, IRODORI_A2_2, JLPT_N5, JLPT_N4, JLPT_N3)
        }
    }
}

@Immutable
data class PracticeBabBucket(
    val number: Int,
    val label: String,
    val topicTitle: String,
    val cards: List<FlashcardItem>
)

object PracticeRangeHelper {

    private val BAB_REGEX = Regex("bab\\s*0?(\\d+)", RegexOption.IGNORE_CASE)
    private val TRAILING_NUM_REGEX = Regex("_0?(\\d+)$")

    fun isSingleKanjiCard(card: FlashcardItem): Boolean {
        val text = card.front.trim()
        return text.codePointCount(0, text.length) == 1
    }

    fun buildBabBuckets(
        decks: List<FlashcardDeck>,
        cardsByDeck: Map<String, List<FlashcardItem>>,
        source: PracticeBookSource,
        mode: PracticeFlashcardMode
    ): List<PracticeBabBucket> {
        val matchedDecks = decks.filter { source.matchesDeck(it, mode) }
        if (matchedDecks.isEmpty()) return emptyList()

        if (source.isChapterBased) {
            return matchedDecks.mapNotNull { deck ->
                val rawCards = cardsByDeck[deck.id].orEmpty()
                val filtered = filterCardsForMode(rawCards, mode)
                if (filtered.isEmpty()) return@mapNotNull null

                val babNumber = extractBabNumber(deck) ?: return@mapNotNull null
                PracticeBabBucket(
                    number = babNumber,
                    label = "${source.unitLabel} $babNumber",
                    topicTitle = extractTopicTitle(deck),
                    cards = filtered
                )
            }.sortedBy { it.number }
        }

        // Consolidated JLPT deck (e.g., 79 Kanji N5 or 778 Kotoba N5): chunk cleanly into numbered Bab
        val allCards = matchedDecks
            .flatMap { cardsByDeck[it.id].orEmpty() }
            .let { filterCardsForMode(it, mode) }
        if (allCards.isEmpty()) return emptyList()

        val chunkSize = if (mode == PracticeFlashcardMode.KANJI_SATUAN) 20 else 40
        return allCards.chunked(chunkSize).mapIndexed { index, chunk ->
            val babNum = index + 1
            val startIdx = index * chunkSize + 1
            val endIdx = startIdx + chunk.size - 1
            val kind = if (mode == PracticeFlashcardMode.KANJI_SATUAN) "Kanji" else "Kata"
            PracticeBabBucket(
                number = babNum,
                label = "${source.unitLabel} $babNum",
                topicTitle = "$kind #$startIdx–$endIdx",
                cards = chunk
            )
        }
    }

    fun collectCardsInRange(
        buckets: List<PracticeBabBucket>,
        fromBab: Int,
        toBab: Int,
        mode: PracticeFlashcardMode
    ): List<FlashcardItem> {
        val minBab = minOf(fromBab, toBab)
        val maxBab = maxOf(fromBab, toBab)
        val combined = buckets
            .filter { it.number in minBab..maxBab }
            .flatMap { it.cards }

        return when (mode) {
            PracticeFlashcardMode.KANJI_SATUAN -> combined
                .filter(::isSingleKanjiCard)
                .distinctBy { it.front.trim() }

            PracticeFlashcardMode.KOTOBA -> combined
                .distinctBy { "${it.front.trim()}|${it.reading.trim()}" }
        }
    }

    private fun filterCardsForMode(
        cards: List<FlashcardItem>,
        mode: PracticeFlashcardMode
    ): List<FlashcardItem> = when (mode) {
        PracticeFlashcardMode.KANJI_SATUAN -> cards
            .filter { it.category == DeckCategory.KANJI && isSingleKanjiCard(it) }
            .distinctBy { it.front.trim() }

        PracticeFlashcardMode.KOTOBA -> cards
            .filter { it.category == DeckCategory.IRODORI || it.category == DeckCategory.KOTOBA }
    }

    private fun extractBabNumber(deck: FlashcardDeck): Int? {
        BAB_REGEX.find(deck.id)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
        BAB_REGEX.find(deck.title)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
        TRAILING_NUM_REGEX.find(deck.id)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
        return null
    }

    private fun extractTopicTitle(deck: FlashcardDeck): String {
        val raw = deck.title
        val separators = listOf(" — ", " - ", ": ", " • ")
        for (sep in separators) {
            val idx = raw.indexOf(sep)
            if (idx >= 0 && idx + sep.length < raw.length) {
                return raw.substring(idx + sep.length).trim()
            }
        }
        return deck.subtitle.substringBefore("•").trim()
    }
}
