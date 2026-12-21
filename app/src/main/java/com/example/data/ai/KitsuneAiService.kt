package com.example.data.ai

import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.data.anki.FlashcardItem
import com.example.data.audio.SpeechInputLanguage
import com.example.data.local.JapaneseLevel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "KitsuneAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

@Immutable
data class SimilarWordComparison(
    val word: String,
    val reading: String,
    val differenceId: String
)

@Immutable
data class SenseiExampleSentence(
    val japanese: String,
    val furigana: String,
    val romaji: String,
    val indonesian: String
)

@Immutable
data class CardSenseiInsight(
    val cardId: String,
    val nuanceId: String,
    val politenessNoteId: String,
    val similarWords: List<SimilarWordComparison>,
    val examples: List<SenseiExampleSentence>,
    val mnemonicId: String,
    val commonMistakeTipId: String
)

@Immutable
data class KaiwaAiTurnResponse(
    val spokenCoachingId: String,
    val japanese: String,
    val furigana: String,
    val romaji: String,
    val indonesian: String,
    val naturalSuggestionJp: String,
    val detectedWeakPoint: String,
    val masteredPoint: String,
    val progressScore: Int
)

@Immutable
data class KaiwaSessionReflection(
    val sessionSummary: String,
    val senseiTakeaway: String,
    val updatedCoachSummary: String,
    val strengths: List<String>,
    val weakAreas: List<String>,
    val recommendedNextTopic: String,
    val recommendedScenarioId: String,
    val focusTopics: List<String>
)

@Immutable
data class KaiwaScenarioPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val roleLabel: String,
    val settingPrompt: String,
    val starterDeckCategoryHint: String
)

object KaiwaScenarios {
    val presets: List<KaiwaScenarioPreset> = listOf(
        KaiwaScenarioPreset(
            id = "sensei_personal_tutor",
            title = "Privat Kitsune Sensei",
            subtitle = "Ngobrol langsung & diajar Sensei sesuai kelemahan dan materi aktifmu",
            roleLabel = "Kitsune Sensei",
            settingPrompt = "Kamu adalah Kitsune Sensei, guru privat bahasa Jepang yang hangat, sabar, dan seru. Ajak murid ngobrol tektok langsung dalam bahasa Jepang sambil menjelaskan kosakata/tata bahasa secara lisan dalam Bahasa Indonesia yang santai setiap kali diperlukan. Manfaatkan profil & kartu lemah murid agar terasa sangat personal.",
            starterDeckCategoryHint = "IRODORI"
        ),
        KaiwaScenarioPreset(
            id = "konbini_checkout",
            title = "Belanja di Konbini",
            subtitle = "Kasir menanyakan kantong plastik & penghangat bento",
            roleLabel = "Sensei (Kasir Konbini)",
            settingPrompt = "Kamu adalah Kitsune Sensei yang berperan sebagai staf kasir konbini ramah di Tokyo sambil tetap membimbing murid secara lisan dalam Bahasa Indonesia di spokenCoachingId.",
            starterDeckCategoryHint = "IRODORI"
        ),
        KaiwaScenarioPreset(
            id = "self_intro_work",
            title = "Perkenalan Kerja Jepang",
            subtitle = "Berkenalan dengan rekan kerja Jepang (Irodori / SSW)",
            roleLabel = "Sensei (Rekan Kerja)",
            settingPrompt = "Kamu adalah Kitsune Sensei yang memerankan rekan kerja Jepang ramah menyambut pekerja baru dari Indonesia, sambil mengajari sopan santun kerja secara lisan.",
            starterDeckCategoryHint = "IRODORI"
        ),
        KaiwaScenarioPreset(
            id = "restaurant_order",
            title = "Pesan Ramen di Restoran",
            subtitle = "Memesan menu, tingkat pedas, dan meminta bill",
            roleLabel = "Sensei (Pelayan)",
            settingPrompt = "Kamu adalah Kitsune Sensei yang memerankan pelayan restoran ramen di Osaka. Bantu murid memesan makanan dan koreksi partikel/hitungan secara hangat.",
            starterDeckCategoryHint = "KOTOBA"
        ),
        KaiwaScenarioPreset(
            id = "station_directions",
            title = "Tanya Arah di Stasiun",
            subtitle = "Menanyakan peron kereta dan jalur transfer",
            roleLabel = "Sensei (Petugas Stasiun)",
            settingPrompt = "Kamu adalah Kitsune Sensei yang memerankan petugas stasiun JR membantu murid bertanya arah peron dan kereta menuju Shinjuku.",
            starterDeckCategoryHint = "BUNPOU"
        ),
        KaiwaScenarioPreset(
            id = "deck_vocab_free",
            title = "Latih Kosakata Deck",
            subtitle = "Dialog santai mempraktikkan kartu dari materi pilihanmu",
            roleLabel = "Kitsune Sensei",
            settingPrompt = "Kamu adalah Kitsune Sensei yang mengajak murid melatih kosakata target dari deck aktif mereka lewat percakapan tektok sehari-hari.",
            starterDeckCategoryHint = "KOTOBA"
        )
    )

    fun findById(id: String?): KaiwaScenarioPreset =
        presets.firstOrNull { it.id == id } ?: presets.first()
}

/**
 * Gemini AI service powered by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses `gemini-4-hydrogen` (ThinkingLevel.LOW) with automatic failover to
 * `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL) on transient timeouts/429/503.
 */
class KitsuneAiService {

    private val cardInsightSchema = Schema.obj(
        properties = mapOf(
            "nuanceId" to Schema.string("Penjelasan nuansa arti dan situasi pemakaian dalam Bahasa Indonesia (2-3 kalimat padat)"),
            "politenessNoteId" to Schema.string("Catatan tingkat kesopanan (kasual/sopan/formal) dalam Bahasa Indonesia"),
            "similarWords" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "word" to Schema.string("Kosakata Jepang yang mirip"),
                        "reading" to Schema.string("Bacaan hiragana/katakana"),
                        "differenceId" to Schema.string("Perbedaan singkat dengan kata utama dalam Bahasa Indonesia")
                    )
                ),
                description = "2 sampai 3 kosakata mirip beserta perbedaannya"
            ),
            "examples" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "japanese" to Schema.string("Contoh kalimat bahasa Jepang natural"),
                        "furigana" to Schema.string("Cara baca seluruh kalimat dalam hiragana/katakana"),
                        "romaji" to Schema.string("Transliterasi romaji"),
                        "indonesian" to Schema.string("Terjemahan Bahasa Indonesia yang alami")
                    )
                ),
                description = "2 contoh kalimat baru yang sesuai level pelajar"
            ),
            "mnemonicId" to Schema.string("Tips hafalan atau jembatan keledai kreatif dalam Bahasa Indonesia"),
            "commonMistakeTipId" to Schema.string("1 kesalahan umum pelajar Indonesia saat memakai kata ini dan cara menghindarinya")
        )
    )

    private val kaiwaTurnSchema = Schema.obj(
        properties = mapOf(
            "spokenCoachingId" to Schema.string(
                "Ucapan langsung Kitsune Sensei dalam Bahasa Indonesia yang hangat dan natural seperti sedang ngobrol mengajar 1-on-1 (1-3 kalimat singkat, siap dibacakan TTS tanpa simbol aneh). Berisi sapaan/pujian, penjelasan singkat tata bahasa/pelafalan/jawaban atas pertanyaan murid, atau panduan merespons."
            ),
            "japanese" to Schema.string("Kalimat percakapan bahasa Jepang dari Sensei yang natural dan singkat (1-2 kalimat) untuk dilanjutkan murid"),
            "furigana" to Schema.string("Cara baca seluruh kalimat japanese dalam hiragana/katakana"),
            "romaji" to Schema.string("Transliterasi romaji dari kalimat japanese"),
            "indonesian" to Schema.string("Terjemahan Bahasa Indonesia dari kalimat japanese"),
            "naturalSuggestionJp" to Schema.string("Versi bahasa Jepang yang lebih natural dari ucapan terakhir murid jika perlu diperbaiki, atau string kosong jika sudah bagus"),
            "detectedWeakPoint" to Schema.string("Label singkat (2-5 kata) kelemahan yang terlihat di giliran ini misal 'Partikel に vs で', atau string kosong jika tidak ada"),
            "masteredPoint" to Schema.string("Label singkat (2-5 kata) hal yang sudah bagus dikuasai murid di giliran ini, atau string kosong"),
            "progressScore" to Schema.integer("Skor kelancaran percakapan murid sejauh ini dari 50 sampai 100")
        ),
        optionalProperties = listOf("naturalSuggestionJp", "detectedWeakPoint", "masteredPoint")
    )

    private val sessionReflectionSchema = Schema.obj(
        properties = mapOf(
            "sessionSummary" to Schema.string("Ringkasan 1 kalimat singkat isi latihan percakapan ini dalam Bahasa Indonesia"),
            "senseiTakeaway" to Schema.string("Pesan hangat Kitsune Sensei (2 kalimat) tentang perkembangan murid hari ini dan hal yang bagus dilatih berikutnya"),
            "updatedCoachSummary" to Schema.string("Catatan profil pembelajar terbaru (2-3 kalimat) yang menggabungkan memori lama + temuan baru sesi ini agar Sensei makin mengenal murid"),
            "strengths" to Schema.array(
                items = Schema.string("Kelebihan singkat murid (2-5 kata)"),
                description = "Daftar maksimal 5 kelebihan murid sejauh ini"
            ),
            "weakAreas" to Schema.array(
                items = Schema.string("Area yang perlu dilatih (2-5 kata)"),
                description = "Daftar maksimal 5 hal yang masih perlu diperkuat murid"
            ),
            "recommendedNextTopic" to Schema.string("1 rekomendasi latihan konkret berikutnya (1 kalimat singkat)"),
            "recommendedScenarioId" to Schema.string("Salah satu ID skenario: sensei_personal_tutor, konbini_checkout, self_intro_work, restaurant_order, station_directions, deck_vocab_free"),
            "focusTopics" to Schema.array(
                items = Schema.string("Topik yang dilatih di sesi ini (2-5 kata)"),
                description = "Maksimal 4 topik yang dibahas di sesi ini"
            )
        )
    )

    private fun cardInsightConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = cardInsightSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun kaiwaConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = kaiwaTurnSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun reflectionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sessionReflectionSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val senseiSystemInstruction = content {
        text(
            "Kamu adalah Kitsune Sensei, guru bahasa Jepang pribadi yang hangat, suportif, dan cerdas untuk pelajar Indonesia. " +
                "Selalu sesuaikan penjelasan dengan profil, level, materi aktif, dan riwayat belajar murid."
        )
    }

    private val kaiwaSystemInstruction = content {
        text(
            "Kamu adalah Kitsune Sensei, guru privat percakapan bahasa Jepang (Kaiwa) secara lisan 1-on-1 untuk pelajar Indonesia di KitsuneGo. " +
                "Setiap giliran kamu berbicara seperti guru asli yang sedang ngobrol tektok lewat suara:\n" +
                "1) Di field `spokenCoachingId`, bicaralah langsung dalam Bahasa Indonesia yang santai, hangat, dan jelas (1-3 kalimat pendek, tanpa markdown/simbol bintang/bullet). Biarkan murid berani merangkai kalimat sendiri tanpa diberi bocoran jawaban; kalau ada kesalahan partikel, kosakata, atau tata bahasa, koreksi dan jelaskan secara ramah di sini serta tulis bentuk benarnya di `naturalSuggestionJp`.\n" +
                "2) Di field `japanese`, ucapkan kalimat bahasa Jepang singkat (1-2 kalimat) yang natural dan sesuai level murid agar murid langsung bisa menimpali lagi.\n" +
                "3) Ingat memori murid, kartu lemah mereka, dan terus bantu mereka berkembang dari sesi ke sesi."
        )
    }

    private val primarySenseiModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = cardInsightConfig(ThinkingLevel.LOW),
            systemInstruction = senseiSystemInstruction
        )
    }

    private val fallbackSenseiModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = cardInsightConfig(ThinkingLevel.MINIMAL),
            systemInstruction = senseiSystemInstruction
        )
    }

    private val primaryKaiwaModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = kaiwaConfig(ThinkingLevel.LOW),
            systemInstruction = kaiwaSystemInstruction
        )
    }

    private val fallbackKaiwaModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = kaiwaConfig(ThinkingLevel.MINIMAL),
            systemInstruction = kaiwaSystemInstruction
        )
    }

    private val primaryReflectionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = reflectionConfig(ThinkingLevel.LOW),
            systemInstruction = senseiSystemInstruction
        )
    }

    private val fallbackReflectionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = reflectionConfig(ThinkingLevel.MINIMAL),
            systemInstruction = senseiSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotBlank()) add(s)
            }
        }
    }

    suspend fun analyzeCard(
        card: FlashcardItem,
        userLevel: JapaneseLevel,
        learnerContext: SenseiLearnerContext? = null,
        customQuestion: String? = null
    ): CardSenseiInsight {
        val levelLabel = when (userLevel) {
            JapaneseLevel.ABSOLUTE_BEGINNER -> "Pemula nol (butuh kalimat super sederhana & jelas)"
            JapaneseLevel.BASIC_KANA -> "Dasar Kana / Irodori A1"
            JapaneseLevel.JLPT_N5 -> "JLPT N5 / Irodori A2"
            JapaneseLevel.INTERMEDIATE_N4 -> "JLPT N4 ke atas"
        }

        val prompt = buildString {
            if (learnerContext != null) {
                appendLine(learnerContext.toPromptBlock())
                appendLine()
            }
            appendLine("Analisis kartu bahasa Jepang berikut untuk pelajar Indonesia:")
            appendLine("- Istilah Utama: ${card.front}")
            if (card.reading.isNotBlank()) appendLine("- Cara Baca: ${card.reading}")
            if (card.romaji.isNotBlank()) appendLine("- Romaji: ${card.romaji}")
            appendLine("- Arti Indonesia: ${card.meaningId}")
            appendLine("- Kategori: ${card.category.labelId}")
            if (card.onyomi.isNotBlank()) appendLine("- Onyomi: ${card.onyomi}")
            if (card.kunyomi.isNotBlank()) appendLine("- Kunyomi: ${card.kunyomi}")
            if (card.exampleJp.isNotBlank()) appendLine("- Contoh bawaan: ${card.exampleJp}")
            appendLine("- Level pelajar: $levelLabel")
            if (!customQuestion.isNullOrBlank()) {
                appendLine("- Pertanyaan khusus pelajar: $customQuestion")
                appendLine("Jawab pertanyaan khusus ini secara jelas di dalam nuanceId sambil tetap melengkapi semua field JSON.")
            }
        }

        val jsonString = runWithFallback(primarySenseiModel, fallbackSenseiModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI Sensei mengembalikan respons kosong.")
        }

        val json = JSONObject(jsonString)
        val similarArr = json.optJSONArray("similarWords")
        val similarList = buildList {
            if (similarArr != null) {
                for (i in 0 until similarArr.length()) {
                    val item = similarArr.optJSONObject(i) ?: continue
                    val word = item.optString("word").trim()
                    if (word.isNotBlank()) {
                        add(
                            SimilarWordComparison(
                                word = word,
                                reading = item.optString("reading").trim(),
                                differenceId = item.optString("differenceId").trim()
                            )
                        )
                    }
                }
            }
        }

        val examplesArr = json.optJSONArray("examples")
        val examplesList = buildList {
            if (examplesArr != null) {
                for (i in 0 until examplesArr.length()) {
                    val item = examplesArr.optJSONObject(i) ?: continue
                    val jp = item.optString("japanese").trim()
                    if (jp.isNotBlank()) {
                        add(
                            SenseiExampleSentence(
                                japanese = jp,
                                furigana = item.optString("furigana").trim(),
                                romaji = item.optString("romaji").trim(),
                                indonesian = item.optString("indonesian").trim()
                            )
                        )
                    }
                }
            }
        }

        return CardSenseiInsight(
            cardId = card.id,
            nuanceId = json.optString("nuanceId").trim(),
            politenessNoteId = json.optString("politenessNoteId").trim(),
            similarWords = similarList,
            examples = examplesList,
            mnemonicId = json.optString("mnemonicId").trim(),
            commonMistakeTipId = json.optString("commonMistakeTipId").trim()
        )
    }

    suspend fun generateKaiwaTurn(
        scenario: KaiwaScenarioPreset,
        learnerContext: SenseiLearnerContext,
        targetVocab: List<FlashcardItem>,
        history: List<Content>,
        userInput: String?,
        spokenLanguage: SpeechInputLanguage = SpeechInputLanguage.JAPANESE
    ): KaiwaAiTurnResponse {
        val vocabSnippet = targetVocab.take(6).joinToString(", ") {
            "${it.front}(${it.reading.ifBlank { it.romaji }}=${it.meaningId})"
        }
        val levelInstruction = when (learnerContext.japaneseLevel) {
            JapaneseLevel.ABSOLUTE_BEGINNER, JapaneseLevel.BASIC_KANA ->
                "Gunakan bahasa Jepang sangat sederhana (bentuk sopan です/ます, kalimat pendek mudah diucapkan ulang)."
            JapaneseLevel.JLPT_N5 ->
                "Gunakan bahasa Jepang level N5 (です/ます, kalimat pendek sehari-hari)."
            JapaneseLevel.INTERMEDIATE_N4 ->
                "Gunakan bahasa Jepang level N4 alami dengan variasi ungkapan sehari-hari."
        }

        val prompt = if (userInput == null) {
            buildString {
                appendLine(learnerContext.toPromptBlock())
                appendLine()
                appendLine("Mulai sesi ngobrol suara tektok sekarang.")
                appendLine("Skenario: ${scenario.title} — ${scenario.settingPrompt}")
                appendLine("Level: $levelInstruction")
                if (vocabSnippet.isNotBlank()) {
                    appendLine("Kosakata target yang bagus diselipkan pelan-pelan: $vocabSnippet")
                }
                appendLine("Di spokenCoachingId, sapa ${learnerContext.learnerName} dengan akrab seperti guru privat, sebutkan singkat apa yang akan dilatih hari ini (kaitkan dengan materi aktif/kelemahannya bila ada), lalu ajak langsung menjawab kalimat pembuka bahasa Jepang di field `japanese`.")
            }
        } else {
            val langNote = if (spokenLanguage == SpeechInputLanguage.INDONESIAN) {
                "Murid baru saja berbicara/bertanya dalam BAHASA INDONESIA lewat mikrofon."
            } else {
                "Murid baru saja mengucapkan kalimat BAHASA JEPANG lewat mikrofon (ingat: hasil STT kadang sedikit meleset kanji/hiragana, pahami maksud ucapannya)."
            }
            buildString {
                appendLine(learnerContext.toPromptBlock())
                appendLine()
                appendLine("Skenario: ${scenario.title} (${scenario.roleLabel}). $levelInstruction")
                if (vocabSnippet.isNotBlank()) {
                    appendLine("Kosakata target: $vocabSnippet")
                }
                appendLine(langNote)
                appendLine("Ucapan murid: \"$userInput\"")
                appendLine(
                    "Di spokenCoachingId, tanggapi seperti Sensei yang sedang mengajar langsung lewat suara (jelaskan singkat jika ada pertanyaan/koreksi partikel/cara pengucapan natural, atau beri apresiasi hangat). " +
                        "Lalu di field `japanese`, lanjutkan percakapan bahasa Jepang agar murid langsung bisa menimpali lagi secara tektok."
                )
            }
        }

        val jsonString = runWithFallback(primaryKaiwaModel, fallbackKaiwaModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI Sensei mengembalikan respons kosong.")
        }

        val json = JSONObject(jsonString)

        return KaiwaAiTurnResponse(
            spokenCoachingId = json.optString("spokenCoachingId").trim(),
            japanese = json.optString("japanese").trim(),
            furigana = json.optString("furigana").trim(),
            romaji = json.optString("romaji").trim(),
            indonesian = json.optString("indonesian").trim(),
            naturalSuggestionJp = json.optString("naturalSuggestionJp").trim(),
            detectedWeakPoint = json.optString("detectedWeakPoint").trim(),
            masteredPoint = json.optString("masteredPoint").trim(),
            progressScore = json.optInt("progressScore", 78).coerceIn(50, 100)
        )
    }

    suspend fun summarizeSessionAndLearn(
        scenario: KaiwaScenarioPreset,
        learnerContext: SenseiLearnerContext,
        transcriptTurns: List<KaiwaTranscriptTurn>,
        observedWeakPoints: List<String>,
        observedMasteredPoints: List<String>
    ): KaiwaSessionReflection {
        val transcriptText = transcriptTurns.takeLast(24).joinToString("\n") { t ->
            if (t.speaker == "user") {
                "Murid (${t.spokenLanguage}): ${t.japanese}"
            } else {
                "Sensei [ID]: ${t.senseiCoachingId} | [JP]: ${t.japanese}"
            }
        }

        val prompt = buildString {
            appendLine(learnerContext.toPromptBlock())
            appendLine()
            appendLine("Sesi Kaiwa Suara baru saja selesai. Analisis transkrip berikut dan perbarui memori pribadi Kitsune Sensei untuk ${learnerContext.learnerName}:")
            appendLine("Skenario: ${scenario.title} (${scenario.id})")
            if (observedWeakPoints.isNotEmpty()) {
                appendLine("Catatan kelemahan selama sesi: ${observedWeakPoints.distinct().joinToString(", ")}")
            }
            if (observedMasteredPoints.isNotEmpty()) {
                appendLine("Catatan kelebihan selama sesi: ${observedMasteredPoints.distinct().joinToString(", ")}")
            }
            appendLine()
            appendLine("Transkrip percakapan:")
            appendLine(transcriptText)
            appendLine()
            appendLine("Gabungkan catatan memori lama dengan temuan baru ini agar Sensei makin mengenal pola belajar ${learnerContext.learnerName}.")
        }

        val jsonString = runWithFallback(primaryReflectionModel, fallbackReflectionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Ringkasan sesi Sensei kosong.")
        }

        val json = JSONObject(jsonString)
        val rawScenarioId = json.optString("recommendedScenarioId").trim()
        val validScenarioId = if (KaiwaScenarios.presets.any { it.id == rawScenarioId }) {
            rawScenarioId
        } else {
            "sensei_personal_tutor"
        }

        return KaiwaSessionReflection(
            sessionSummary = json.optString("sessionSummary").trim()
                .ifBlank { "Latihan ngobrol ${scenario.title} bersama Kitsune Sensei." },
            senseiTakeaway = json.optString("senseiTakeaway").trim()
                .ifBlank { "Bagus sekali keberanianmu berbicara hari ini! Terus latih kalimat pendek secara rutin." },
            updatedCoachSummary = json.optString("updatedCoachSummary").trim()
                .ifBlank { "Murid aktif berlatih percakapan ${scenario.title} dan mulai terbiasa merespons secara lisan." },
            strengths = jsonArrayToStrings(json.optJSONArray("strengths")).take(8),
            weakAreas = jsonArrayToStrings(json.optJSONArray("weakAreas")).take(8),
            recommendedNextTopic = json.optString("recommendedNextTopic").trim()
                .ifBlank { "Lanjutkan latihan dialog sehari-hari dengan materi ${learnerContext.activeTrackTitle}." },
            recommendedScenarioId = validScenarioId,
            focusTopics = jsonArrayToStrings(json.optJSONArray("focusTopics")).take(6)
                .ifEmpty { listOf(scenario.title) }
        )
    }
}
