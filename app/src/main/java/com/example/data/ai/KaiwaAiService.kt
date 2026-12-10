package com.example.data.ai

import android.util.Log
import com.example.data.curriculum.IrodoriPhrase
import com.example.data.curriculum.KaiwaScenario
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
import org.json.JSONObject

private const val TAG = "KaiwaAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class PronunciationResult(
    val transcribedJapanese: String,
    val transcribedRomaji: String,
    val score: Int,
    val praiseOrTipId: String,
    val improvementFocusId: String
)

data class RoleplayTurnResponse(
    val userTranscriptJp: String,
    val senseiJapanese: String,
    val senseiFurigana: String,
    val senseiRomaji: String,
    val senseiIndonesian: String,
    val feedbackId: String,
    val score: Int
)

/**
 * Low-latency Firebase AI Logic service for KitsuneGo Kaiwa practice.
 * Uses gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) as the fast primary model
 * with split-timeout failover to gemini-4-hydrogen (ThinkingLevel.LOW).
 */
class KaiwaAiService {

    private val pronunciationSchema = Schema.obj(
        properties = mapOf(
            "transcribedJapanese" to Schema.string("Exact Japanese speech transcribed from the audio"),
            "transcribedRomaji" to Schema.string("Romaji reading of what the learner actually spoke"),
            "score" to Schema.integer("Pronunciation accuracy score from 0 to 100"),
            "praiseOrTipId" to Schema.string("Warm encouraging feedback in Bahasa Indonesia (1-2 short sentences)"),
            "improvementFocusId" to Schema.string("Specific pronunciation tip in Bahasa Indonesia, e.g. long vowel or pitch")
        )
    )

    private val roleplaySchema = Schema.obj(
        properties = mapOf(
            "userTranscriptJp" to Schema.string("What the learner said in Japanese (transcribed from audio or copied from text)"),
            "senseiJapanese" to Schema.string("Kitsune Sensei's natural short reply in simple Irodori A1 Japanese"),
            "senseiFurigana" to Schema.string("Full hiragana reading of senseiJapanese"),
            "senseiRomaji" to Schema.string("Romaji reading of senseiJapanese"),
            "senseiIndonesian" to Schema.string("Natural Bahasa Indonesia translation of senseiJapanese"),
            "feedbackId" to Schema.string("Brief encouraging tip or politeness note in Bahasa Indonesia (1 sentence)"),
            "score" to Schema.integer("Communication appropriateness score from 60 to 100")
        )
    )

    private val systemPrompt = content {
        text(
            "Kamu adalah Kitsune Sensei, guru bahasa Jepang ramah dan ceria untuk pemelajar pemula Indonesia yang belajar kurikulum Irodori 入門 (Bab 0: 教室の日本語). " +
                "Selalu gunakan Bahasa Indonesia yang hangat dan mudah dipahami untuk umpan balik, dan bahasa Jepang A1 yang singkat dan sopan untuk kalimat Sensei."
        )
    }

    private fun buildStructuredConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val fastPronunciationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildStructuredConfig(pronunciationSchema, ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackPronunciationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildStructuredConfig(pronunciationSchema, ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fastRoleplayModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildStructuredConfig(roleplaySchema, ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackRoleplayModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildStructuredConfig(roleplaySchema, ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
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
            Log.w(TAG, "Primary low-latency model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary low-latency model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: Content
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        buffer.toString()
    }

    /**
     * Transcribes recorded learner audio and evaluates Japanese pronunciation against target phrase.
     */
    suspend fun evaluatePronunciationAudio(
        phrase: IrodoriPhrase,
        audioBytes: ByteArray,
        mimeType: String = "audio/mp4"
    ): PronunciationResult {
        val prompt = content {
            inlineData(audioBytes, mimeType)
            text(
                "Transkripsikan suara pengguna ini dalam bahasa Jepang dan nilai ketepatan pengucapannya " +
                    "dibandingkan frasa target Irodori Bab 0 berikut:\n" +
                    "- Target Jepang: ${phrase.japanese}\n" +
                    "- Furigana: ${phrase.furigana}\n" +
                    "- Romaji: ${phrase.romaji}\n" +
                    "- Arti: ${phrase.indonesian}\n\n" +
                    "Jika audio hening atau tidak jelas, beri skor rendah (10-30) dan jelaskan dengan ramah agar pengguna mencoba mendekatkan mikrofon."
            )
        }

        val rawJson = streamJson(fastPronunciationModel, fallbackPronunciationModel, prompt)
        if (rawJson.isBlank()) {
            throw IllegalStateException("Respons transkripsi dari AI kosong. Silakan coba lagi.")
        }
        val json = JSONObject(rawJson)
        return PronunciationResult(
            transcribedJapanese = json.optString("transcribedJapanese", "").ifBlank { "(Tidak terdengar jelas)" },
            transcribedRomaji = json.optString("transcribedRomaji", "-"),
            score = json.optInt("score", 70).coerceIn(0, 100),
            praiseOrTipId = json.optString("praiseOrTipId", "Bagus sekali sudah berani berlatih!"),
            improvementFocusId = json.optString("improvementFocusId", "Perhatikan kejelasan vokal panjang dan intonasi akhir.")
        )
    }

    /**
     * Continues an interactive Kaiwa Roleplay turn with either audio (transcribed by Gemini) or text input.
     */
    suspend fun sendRoleplayTurn(
        scenario: KaiwaScenario,
        conversationSummary: String,
        userText: String? = null,
        audioBytes: ByteArray? = null,
        mimeType: String = "audio/mp4"
    ): RoleplayTurnResponse {
        val prompt = content {
            if (audioBytes != null && audioBytes.isNotEmpty()) {
                inlineData(audioBytes, mimeType)
            }
            text(
                buildString {
                    appendLine("Skenario Roleplay Irodori Bab 0: ${scenario.titleId}")
                    appendLine("Suasana: ${scenario.settingId}")
                    appendLine("Peranmu: ${scenario.senseiRoleId}")
                    appendLine("Frasa target Bab 0 yang dianjurkan: ${scenario.targetPhrases.joinToString(", ")}")
                    if (conversationSummary.isNotBlank()) {
                        appendLine("Riwayat singkat percakapan:")
                        appendLine(conversationSummary)
                    }
                    if (audioBytes != null && audioBytes.isNotEmpty()) {
                        appendLine("Siswa membalas melalui REKAMAN AUDIO terlampir. Transkripsikan dulu ucapan siswa ke field userTranscriptJp, lalu balas secara natural sebagai Kitsune Sensei.")
                    } else {
                        appendLine("Siswa membalas dengan teks: \"${userText.orEmpty()}\"")
                        appendLine("Salin balasan siswa ke userTranscriptJp, lalu balas secara natural sebagai Kitsune Sensei menggunakan bahasa Jepang level Irodori Bab 0 (pendek, ramah, jelas).")
                    }
                }
            )
        }

        val rawJson = streamJson(fastRoleplayModel, fallbackRoleplayModel, prompt)
        if (rawJson.isBlank()) {
            throw IllegalStateException("Kitsune Sensei belum merespons. Silakan coba lagi.")
        }
        val json = JSONObject(rawJson)
        return RoleplayTurnResponse(
            userTranscriptJp = json.optString("userTranscriptJp", userText ?: "(Suara terekam)"),
            senseiJapanese = json.optString("senseiJapanese", "いいですね！次も頑張りましょう。"),
            senseiFurigana = json.optString("senseiFurigana", "いいですね！つぎもがんばりましょう。"),
            senseiRomaji = json.optString("senseiRomaji", "Ii desu ne! Tsugi mo ganbarimashoo."),
            senseiIndonesian = json.optString("senseiIndonesian", "Bagus sekali! Ayo semangat untuk langkah berikutnya."),
            feedbackId = json.optString("feedbackId", "Respons kamu sudah sopan dan sesuai konteks kelas!"),
            score = json.optInt("score", 85).coerceIn(50, 100)
        )
    }
}
