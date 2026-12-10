package com.example.data.curriculum

/**
 * Modular curriculum data structures for KitsuneGo (Irodori Japanese Course).
 * New lessons (Bab 1, Bab 2, etc.) can be appended seamlessly to IrodoriCatalog.lessons
 * without altering existing Firestore progress keys.
 */
enum class LessonStatus {
    READY,
    COMING_SOON
}

enum class UnitAccent {
    TORII,
    MATCHA,
    SORA,
    FUJI,
    KOBAN
}

enum class IrodoriLevel(
    val id: String,
    val shortLabel: String,
    val fullLabel: String,
    val jpLabel: String
) {
    STARTER("STARTER", "Starter", "Irodori 入門 (Starter)", "入門"),
    A1("A1", "A1", "Irodori 初級1 (A1)", "初級1"),
    A2("A2", "A2", "Irodori 初級2 (A2)", "初級2")
}

data class IrodoriLesson(
    val id: String,
    val numberLabel: String,
    val titleJp: String,
    val titleFurigana: String,
    val titleId: String,
    val subtitleId: String,
    val levelTag: String,
    val status: LessonStatus,
    val units: List<IrodoriUnit>,
    val levelId: String = "STARTER"
)

enum class StudyLayoutType {
    DIALOGUE,
    SCHEDULE_TIMELINE,
    INSTRUCTION_GRID,
    REVIEW_OVERVIEW
}

data class IrodoriUnit(
    val id: String,
    val lessonId: String,
    val order: Int,
    val audioTrack: String,
    val titleJp: String,
    val titleFurigana: String,
    val titleId: String,
    val canDoId: String,
    val xpReward: Int,
    val gemsReward: Int,
    val accent: UnitAccent,
    val isBossReview: Boolean = false,
    val pdfPageNumber: Int = 1,
    val studyLayout: StudyLayoutType = StudyLayoutType.DIALOGUE,
    val phrases: List<IrodoriPhrase>,
    val exercises: List<QuizExercise>
)

data class IrodoriPhrase(
    val id: String,
    val lessonId: String,
    val unitId: String,
    val japanese: String,
    val furigana: String,
    val romaji: String,
    val indonesian: String,
    val speakerRole: String,
    val usageNoteId: String,
    val labelTag: String = "",
    val sceneCueId: String = ""
)

enum class ExerciseType {
    MULTIPLE_CHOICE_MEANING,
    LISTEN_AND_CHOOSE,
    WORD_BANK_BUILD,
    MATCH_PAIRS
}

data class MatchPair(
    val id: String,
    val japanese: String,
    val reading: String,
    val indonesian: String
)

data class QuizExercise(
    val id: String,
    val type: ExerciseType,
    val promptId: String,
    val japaneseText: String = "",
    val furiganaText: String = "",
    val romajiText: String = "",
    val audioJapanese: String = "",
    val options: List<String> = emptyList(),
    val correctOption: String = "",
    val wordBankTokens: List<String> = emptyList(),
    val correctSequence: List<String> = emptyList(),
    val matchPairs: List<MatchPair> = emptyList(),
    val explanationId: String
)

data class KotobaCard(
    val id: String,
    val lessonId: String,
    val japanese: String,
    val furigana: String,
    val romaji: String,
    val indonesian: String,
    val categoryId: String,
    val exampleJp: String,
    val exampleId: String,
    val levelId: String = "STARTER"
)

data class KanjiCard(
    val id: String,
    val lessonId: String,
    val character: String,
    val meaningId: String,
    val onyomi: String,
    val kunyomi: String,
    val strokes: Int,
    val mnemonicId: String,
    val sampleWordJp: String,
    val sampleWordFurigana: String,
    val sampleWordId: String,
    val levelId: String = "STARTER"
)

data class KaiwaScenario(
    val id: String,
    val lessonId: String,
    val titleId: String,
    val subtitleId: String,
    val settingId: String,
    val senseiRoleId: String,
    val targetPhrases: List<String>,
    val openingJapanese: String,
    val openingFurigana: String,
    val openingRomaji: String,
    val openingIndonesian: String,
    val quickReplies: List<QuickReplyChip>,
    val levelId: String = "STARTER"
)

data class QuickReplyChip(
    val japanese: String,
    val romaji: String,
    val indonesian: String
)
