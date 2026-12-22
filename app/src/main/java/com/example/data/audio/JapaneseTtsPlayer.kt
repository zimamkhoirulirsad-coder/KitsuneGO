package com.example.data.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import java.util.UUID

enum class VoiceGender {
    FEMALE,
    UNKNOWN,
    MALE
}

enum class SpeechContext(
    val defaultRateMultiplier: Float,
    val defaultPitch: Float,
    val defaultPauseAfterMs: Long
) {
    INDONESIAN_COACHING(defaultRateMultiplier = 1.02f, defaultPitch = 1.0f, defaultPauseAfterMs = 260L),
    JAPANESE_DIALOGUE(defaultRateMultiplier = 0.94f, defaultPitch = 1.0f, defaultPauseAfterMs = 220L),
    JAPANESE_EXAMPLE(defaultRateMultiplier = 0.88f, defaultPitch = 1.0f, defaultPauseAfterMs = 280L)
}

data class SpeechSegment(
    val locale: Locale,
    val text: String,
    val rateMultiplier: Float = 1f,
    val context: SpeechContext = if (locale.language == Locale.JAPANESE.language) {
        SpeechContext.JAPANESE_DIALOGUE
    } else {
        SpeechContext.INDONESIAN_COACHING
    },
    val pitchOverride: Float? = null,
    val pauseAfterMs: Long? = null
)

/**
 * Bilingual Text-to-Speech player for Japanese flashcards, listening quizzes,
 * and live voice-to-voice AI Sensei coaching (Indonesian explanations + Japanese dialogue).
 */
@Stable
class JapaneseTtsPlayer(context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var pendingSegments: List<SpeechSegment>? = null
    private var pendingOnDone: (() -> Unit)? = null
    private var activeQueue: MutableList<SpeechSegment> = mutableListOf()
    private var currentUtteranceId: String? = null
    private var pendingSilenceAfterMs: Long = 0L
    private var isPlayingSilence: Boolean = false
    private var currentOnDone: (() -> Unit)? = null
    private var bestJapaneseVoice: Voice? = null
    private var bestIndonesianVoice: Voice? = null

    var isReady by mutableStateOf(false)
        private set

    var isSpeaking by mutableStateOf(false)
        private set

    var currentSpeakingLocale by mutableStateOf<Locale?>(null)
        private set

    var isJapaneseAvailable by mutableStateOf(true)
        private set

    var speechRate by mutableFloatStateOf(0.95f)
        private set

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                val langResult = engine?.setLanguage(Locale.JAPANESE)
                    ?: TextToSpeech.LANG_NOT_SUPPORTED
                val available = langResult != TextToSpeech.LANG_MISSING_DATA &&
                    langResult != TextToSpeech.LANG_NOT_SUPPORTED
                engine?.setSpeechRate(speechRate)
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId == currentUtteranceId) {
                                isSpeaking = true
                            }
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId == currentUtteranceId) {
                                advanceQueue()
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId == currentUtteranceId) {
                                advanceQueue()
                            }
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        mainHandler.post {
                            if (utteranceId == currentUtteranceId) {
                                advanceQueue()
                            }
                        }
                    }
                })
                mainHandler.post {
                    bestJapaneseVoice = selectBestVoice(engine, Locale.JAPAN)
                    bestIndonesianVoice = selectBestVoice(engine, LOCALE_INDONESIAN)
                    bestJapaneseVoice?.let { voice ->
                        runCatching { engine?.setVoice(voice) }
                    }
                    isJapaneseAvailable = available || bestJapaneseVoice != null
                    isReady = true
                    val queued = pendingSegments
                    val queuedCb = pendingOnDone
                    pendingSegments = null
                    pendingOnDone = null
                    if (!queued.isNullOrEmpty()) {
                        speakSequence(queued, onAllDone = queuedCb)
                    }
                }
            } else {
                mainHandler.post {
                    isJapaneseAvailable = false
                    isReady = false
                }
            }
        }
    }

    private fun selectBestVoice(engine: TextToSpeech?, targetLocale: Locale): Voice? {
        val voices = runCatching { engine?.voices }.getOrNull().orEmpty()
        if (voices.isEmpty()) return null
        val targetLang = targetLocale.language.lowercase(Locale.ROOT)
        val targetCountry = targetLocale.country.uppercase(Locale.ROOT)
        val installed = voices.filter { voice ->
            val vLang = voice.locale?.language?.lowercase(Locale.ROOT)
            vLang == targetLang &&
                voice.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
        }
        if (installed.isEmpty()) return null
        val nonMale = installed.filter { classifyVoiceGender(it.name) != VoiceGender.MALE }
        val candidates = if (nonMale.isNotEmpty()) nonMale else installed
        return candidates
            .sortedWith(
                compareByDescending<Voice> { classifyVoiceGender(it.name) == VoiceGender.FEMALE }
                    .thenByDescending { it.locale?.country?.uppercase(Locale.ROOT) == targetCountry }
                    .thenByDescending { !it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
                    .thenBy { it.latency }
            )
            .firstOrNull()
    }

    private fun advanceQueue() {
        val engine = tts
        val silenceMs = pendingSilenceAfterMs
        if (!isPlayingSilence && silenceMs > 0L && activeQueue.isNotEmpty() && engine != null) {
            pendingSilenceAfterMs = 0L
            isPlayingSilence = true
            val silenceId = "kitsune_silence_${UUID.randomUUID()}"
            currentUtteranceId = silenceId
            val res = engine.playSilentUtterance(silenceMs, TextToSpeech.QUEUE_ADD, silenceId)
            if (res == TextToSpeech.SUCCESS) {
                return
            }
            isPlayingSilence = false
        }
        isPlayingSilence = false
        pendingSilenceAfterMs = 0L
        if (activeQueue.isNotEmpty()) {
            val next = activeQueue.removeAt(0)
            speakSingleInternal(next)
        } else {
            isSpeaking = false
            currentSpeakingLocale = null
            currentUtteranceId = null
            val callback = currentOnDone
            currentOnDone = null
            callback?.invoke()
        }
    }

    private fun speakSingleInternal(segment: SpeechSegment) {
        val engine = tts
        if (engine == null) {
            isSpeaking = false
            currentSpeakingLocale = null
            val callback = currentOnDone
            currentOnDone = null
            callback?.invoke()
            return
        }
        val preferredVoice = when (segment.locale.language.lowercase(Locale.ROOT)) {
            Locale.JAPANESE.language -> bestJapaneseVoice
            "id" -> bestIndonesianVoice
            else -> null
        }
        if (preferredVoice != null) {
            runCatching { engine.setVoice(preferredVoice) }
        } else {
            val langResult = engine.setLanguage(segment.locale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                if (segment.locale.language == "id") {
                    engine.setLanguage(Locale.getDefault())
                } else {
                    engine.setLanguage(Locale.JAPANESE)
                }
            }
        }
        val effectiveRate = (speechRate * segment.rateMultiplier * segment.context.defaultRateMultiplier)
            .coerceIn(0.6f, 1.4f)
        val effectivePitch = (segment.pitchOverride ?: segment.context.defaultPitch)
            .coerceIn(0.9f, 1.1f)
        engine.setSpeechRate(effectiveRate)
        engine.setPitch(effectivePitch)

        pendingSilenceAfterMs = (segment.pauseAfterMs ?: segment.context.defaultPauseAfterMs)
            .coerceIn(0L, 1200L)
        isPlayingSilence = false

        val id = "kitsune_${UUID.randomUUID()}"
        currentUtteranceId = id
        currentSpeakingLocale = segment.locale
        isSpeaking = true
        val res = engine.speak(segment.text, TextToSpeech.QUEUE_FLUSH, null, id)
        if (res == TextToSpeech.ERROR) {
            pendingSilenceAfterMs = 0L
            advanceQueue()
        }
    }

    fun updateSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.4f)
        speechRate = clamped
        tts?.setSpeechRate(clamped)
    }

    fun speak(
        text: String,
        rateOverride: Float? = null,
        onDone: (() -> Unit)? = null
    ) {
        val cleaned = cleanJapaneseForSpeech(text)
        if (cleaned.isBlank()) {
            onDone?.invoke()
            return
        }
        val multiplier = if (rateOverride != null && speechRate > 0f) {
            rateOverride / speechRate
        } else {
            1f
        }
        speakSequence(
            segments = listOf(SpeechSegment(Locale.JAPANESE, cleaned, multiplier)),
            onAllDone = onDone
        )
    }

    fun speakSequence(
        segments: List<SpeechSegment>,
        onAllDone: (() -> Unit)? = null
    ) {
        val cleaned = segments.mapNotNull { seg ->
            val txt = if (seg.locale.language == Locale.JAPANESE.language) {
                cleanJapaneseForSpeech(seg.text)
            } else {
                cleanIndonesianForSpeech(seg.text)
            }
            if (txt.isBlank()) null else seg.copy(text = txt)
        }
        if (cleaned.isEmpty()) {
            onAllDone?.invoke()
            return
        }
        if (!isReady) {
            pendingSegments = cleaned
            pendingOnDone = onAllDone
            return
        }
        stop()
        currentOnDone = onAllDone
        activeQueue.addAll(cleaned)
        advanceQueue()
    }

    fun stop() {
        pendingSegments = null
        pendingOnDone = null
        activeQueue.clear()
        currentUtteranceId = null
        pendingSilenceAfterMs = 0L
        isPlayingSilence = false
        currentOnDone = null
        isSpeaking = false
        currentSpeakingLocale = null
        tts?.stop()
    }

    fun release() {
        stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        val LOCALE_INDONESIAN: Locale = Locale("id", "ID")

        private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9]+")
        private val FEMALE_NAME_MARKERS = setOf(
            "woman", "girl", "nanami", "haruka", "ayumi", "kyoko", "keiko",
            "mizuki", "akari", "sakura", "yui", "hanako", "gadis", "putri",
            "dewi", "sari", "siti"
        )
        private val MALE_NAME_MARKERS = setOf("male", "man", "boy", "otoko", "pria")

        fun classifyVoiceGender(voiceName: String): VoiceGender {
            val lower = voiceName.lowercase(Locale.ROOT)
            if (lower.contains("#female") || lower.contains("female")) {
                return VoiceGender.FEMALE
            }
            if (lower.contains("-x-jab") || lower.contains("-x-htm")) {
                return VoiceGender.FEMALE
            }
            if (lower.contains("-x-jac") || lower.contains("-x-jad") || lower.contains("#male")) {
                return VoiceGender.MALE
            }
            val tokens = lower.split(TOKEN_SPLIT_REGEX).filter { it.isNotEmpty() }.toSet()
            if (tokens.any { it in FEMALE_NAME_MARKERS }) {
                return VoiceGender.FEMALE
            }
            if (tokens.any { it in MALE_NAME_MARKERS }) {
                return VoiceGender.MALE
            }
            return VoiceGender.UNKNOWN
        }

        fun cleanJapaneseForSpeech(raw: String): String {
            return raw
                .replace(Regex("[（(][^）)]*[）)]"), "")
                .replace("〜", "")
                .replace("~", "")
                .replace("／", "、")
                .replace("/", "、")
                .trim()
        }

        fun cleanIndonesianForSpeech(raw: String): String {
            return raw
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .replace("•", ",")
                .replace("—", ",")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }
}

@Composable
fun rememberJapaneseTtsPlayer(): JapaneseTtsPlayer {
    val context = LocalContext.current
    val player = remember(context) { JapaneseTtsPlayer(context) }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    return player
}
