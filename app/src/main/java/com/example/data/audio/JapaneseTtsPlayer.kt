package com.example.data.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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

data class SpeechSegment(
    val locale: Locale,
    val text: String,
    val rateMultiplier: Float = 1f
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
    private var currentOnDone: (() -> Unit)? = null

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
                    isJapaneseAvailable = available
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

    private fun advanceQueue() {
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
        val langResult = engine.setLanguage(segment.locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (segment.locale.language == "id") {
                engine.setLanguage(Locale.getDefault())
            } else {
                engine.setLanguage(Locale.JAPANESE)
            }
        }
        val effectiveRate = (speechRate * segment.rateMultiplier).coerceIn(0.6f, 1.4f)
        engine.setSpeechRate(effectiveRate)

        val id = "kitsune_${UUID.randomUUID()}"
        currentUtteranceId = id
        currentSpeakingLocale = segment.locale
        isSpeaking = true
        val res = engine.speak(segment.text, TextToSpeech.QUEUE_FLUSH, null, id)
        if (res == TextToSpeech.ERROR) {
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
