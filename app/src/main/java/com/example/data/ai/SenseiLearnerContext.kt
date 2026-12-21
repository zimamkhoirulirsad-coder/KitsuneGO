package com.example.data.ai

import androidx.compose.runtime.Immutable
import com.example.data.anki.CardSrsProgress
import com.example.data.anki.CardSrsState
import com.example.data.anki.FlashcardItem
import com.example.data.anki.StudyTrack
import com.example.data.firebase.KaiwaLog
import com.example.data.firebase.SenseiMemoryProfile
import com.example.data.firebase.TryoutLog
import com.example.data.local.JapaneseLevel
import com.example.data.local.LearningGoal
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single persisted turn in a user's saved Kaiwa transcript.
 */
@Immutable
data class KaiwaTranscriptTurn(
    val speaker: String, // "user" or "sensei"
    val spokenLanguage: String = "ja", // "ja" or "id"
    val japanese: String = "",
    val furigana: String = "",
    val romaji: String = "",
    val indonesian: String = "",
    val senseiCoachingId: String = "",
    val naturalSuggestionJp: String = ""
)

object KaiwaTranscriptCodec {
    fun encode(turns: List<KaiwaTranscriptTurn>): String {
        val arr = JSONArray()
        turns.take(80).forEach { t ->
            val obj = JSONObject()
            obj.put("s", t.speaker)
            if (t.spokenLanguage.isNotBlank()) obj.put("l", t.spokenLanguage)
            if (t.japanese.isNotBlank()) obj.put("jp", t.japanese.take(400))
            if (t.furigana.isNotBlank()) obj.put("fg", t.furigana.take(400))
            if (t.romaji.isNotBlank()) obj.put("rm", t.romaji.take(400))
            if (t.indonesian.isNotBlank()) obj.put("id", t.indonesian.take(400))
            if (t.senseiCoachingId.isNotBlank()) obj.put("coach", t.senseiCoachingId.take(500))
            if (t.naturalSuggestionJp.isNotBlank()) obj.put("sug", t.naturalSuggestionJp.take(300))
            arr.put(obj)
        }
        return arr.toString().take(38_000)
    }

    fun decode(raw: String): List<KaiwaTranscriptTurn> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        KaiwaTranscriptTurn(
                            speaker = obj.optString("s", "sensei"),
                            spokenLanguage = obj.optString("l", "ja"),
                            japanese = obj.optString("jp", ""),
                            furigana = obj.optString("fg", ""),
                            romaji = obj.optString("rm", ""),
                            indonesian = obj.optString("id", ""),
                            senseiCoachingId = obj.optString("coach", ""),
                            naturalSuggestionJp = obj.optString("sug", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * Full app-wide learner context synthesized from flashcards (SRS), study track,
 * tryout exams, past Kaiwa transcripts, and Sensei's adaptive memory for this specific user.
 */
@Immutable
data class SenseiLearnerContext(
    val learnerName: String = "Pelajar",
    val japaneseLevel: JapaneseLevel = JapaneseLevel.BASIC_KANA,
    val learningGoal: LearningGoal = LearningGoal.WORK_IRODORI,
    val activeTrackTitle: String = StudyTrack.ALL.shortTitle,
    val retentionPercent: Int = 0,
    val totalMasteredCards: Int = 0,
    val streakCount: Int = 1,
    val weakCards: List<String> = emptyList(),
    val recentMasteredCards: List<String> = emptyList(),
    val weakestTryoutSection: String = "",
    val memory: SenseiMemoryProfile? = null,
    val recentSessionTakeaways: List<String> = emptyList()
) {
    fun toPromptBlock(): String = buildString {
        appendLine("=== PROFIL & MEMORI PELAJAR (PERSONALISASI SENSEI) ===")
        appendLine("- Nama panggilan: $learnerName")
        appendLine("- Level: ${japaneseLevel.title} | Tujuan: ${learningGoal.title}")
        appendLine("- Fokus materi aktif di app: $activeTrackTitle")
        appendLine("- Statistik hafalan: $totalMasteredCards kartu dikuasai, retensi $retentionPercent%, streak $streakCount hari")
        if (weakCards.isNotEmpty()) {
            appendLine("- Kartu flashcard yang MASIH SERING LUPA (selipkan pelan-pelan dalam latihan bila relevan): ${weakCards.joinToString("; ")}")
        }
        if (recentMasteredCards.isNotEmpty()) {
            appendLine("- Kosakata/materi yang baru dikuasai: ${recentMasteredCards.joinToString("; ")}")
        }
        if (weakestTryoutSection.isNotBlank()) {
            appendLine("- Bagian terlemah di Tryout JLPT/JFT terakhir: $weakestTryoutSection")
        }
        if (memory != null) {
            if (memory.coachSummary.isNotBlank()) {
                appendLine("- Catatan Sensei sebelumnya: ${memory.coachSummary}")
            }
            if (memory.strengths.isNotEmpty()) {
                appendLine("- Kelebihan pelajar: ${memory.strengths.joinToString(", ")}")
            }
            if (memory.weakAreas.isNotEmpty()) {
                appendLine("- Area yang sedang dilatih / sering salah: ${memory.weakAreas.joinToString(", ")}")
            }
            if (memory.recommendedNextTopic.isNotBlank()) {
                appendLine("- Fokus latihan berikutnya: ${memory.recommendedNextTopic}")
            }
            if (memory.practicedTopics.isNotEmpty()) {
                appendLine("- Topik yang sudah pernah dilatih: ${memory.practicedTopics.takeLast(6).joinToString(", ")}")
            }
        }
        if (recentSessionTakeaways.isNotEmpty()) {
            appendLine("- Ringkasan sesi Kaiwa terakhir: ${recentSessionTakeaways.joinToString(" | ")}")
        }
    }

    companion object {
        fun build(
            learnerName: String,
            japaneseLevel: JapaneseLevel,
            learningGoal: LearningGoal,
            activeTrack: StudyTrack,
            allCards: List<FlashcardItem>,
            srsProgress: Map<String, CardSrsProgress>,
            retentionPercent: Int,
            totalMasteredCards: Int,
            streakCount: Int,
            tryoutLogs: List<TryoutLog>,
            kaiwaLogs: List<KaiwaLog>,
            memory: SenseiMemoryProfile?
        ): SenseiLearnerContext {
            val cardMap = allCards.associateBy { it.id }

            // Weakest cards: high lapses or still in LEARNING with multiple reviews
            val weakCards = srsProgress.values
                .filter { it.lapses > 0 || (it.state == CardSrsState.LEARNING && it.totalReviews >= 1) }
                .sortedWith(
                    compareByDescending<CardSrsProgress> { it.lapses }
                        .thenBy { it.easeFactor }
                        .thenByDescending { it.lastReviewedAtMillis }
                )
                .mapNotNull { prog ->
                    val card = cardMap[prog.cardId] ?: return@mapNotNull null
                    val read = card.reading.ifBlank { card.romaji }
                    if (read.isNotBlank() && read != card.front) {
                        "${card.front}($read)=${card.meaningId}"
                    } else {
                        "${card.front}=${card.meaningId}"
                    }
                }
                .distinct()
                .take(8)

            // Recently mastered or strong review cards
            val recentStrong = srsProgress.values
                .filter { it.state == CardSrsState.MASTERED || it.state == CardSrsState.REVIEW }
                .sortedByDescending { it.lastReviewedAtMillis }
                .mapNotNull { prog ->
                    val card = cardMap[prog.cardId] ?: return@mapNotNull null
                    "${card.front}=${card.meaningId}"
                }
                .distinct()
                .take(5)

            val weakestSection = tryoutLogs.firstOrNull()?.weakestSection.orEmpty()
            val takeaways = kaiwaLogs
                .mapNotNull { log ->
                    log.senseiTakeaway.ifBlank { log.summary }.takeIf { it.isNotBlank() }
                }
                .take(3)

            return SenseiLearnerContext(
                learnerName = learnerName.ifBlank { "Pelajar" },
                japaneseLevel = japaneseLevel,
                learningGoal = learningGoal,
                activeTrackTitle = activeTrack.shortTitle,
                retentionPercent = retentionPercent,
                totalMasteredCards = totalMasteredCards,
                streakCount = streakCount,
                weakCards = weakCards,
                recentMasteredCards = recentStrong,
                weakestTryoutSection = weakestSection,
                memory = memory,
                recentSessionTakeaways = takeaways
            )
        }
    }
}
