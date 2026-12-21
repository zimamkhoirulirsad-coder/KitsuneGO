package com.example.data.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

enum class SpeechInputLanguage(
    val bcp47: String,
    val shortLabel: String,
    val hintLabel: String
) {
    JAPANESE("ja-JP", "Bicara Jepang", "Ngobrol dalam bahasa Jepang"),
    INDONESIAN("id-ID", "Tanya Sensei (ID)", "Tanya penjelasan dalam Bahasa Indonesia")
}

/**
 * Live Android SpeechRecognizer wrapper for back-and-forth ("tektok") voice Kaiwa.
 * Supports switching seamlessly between Japanese (ja-JP) conversation and
 * Indonesian (id-ID) questions directly to Kitsune Sensei.
 */
@Stable
class JapaneseSpeechRecognizer(
    private val context: Context,
    private val onFinalResult: (transcript: String, language: SpeechInputLanguage) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var activeLanguage: SpeechInputLanguage = SpeechInputLanguage.JAPANESE

    val isAvailable: Boolean = SpeechRecognizer.isRecognitionAvailable(context.applicationContext)

    var isListening by mutableStateOf(false)
        private set

    var partialTranscript by mutableStateOf("")
        private set

    var rmsLevel by mutableFloatStateOf(0f)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!isAvailable) return null
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        mainHandler.post {
                            isListening = true
                            errorMessage = null
                        }
                    }

                    override fun onBeginningOfSpeech() {
                        mainHandler.post {
                            isListening = true
                        }
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        mainHandler.post {
                            rmsLevel = normalized
                        }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        mainHandler.post {
                            isListening = false
                            rmsLevel = 0f
                        }
                    }

                    override fun onError(error: Int) {
                        mainHandler.post {
                            isListening = false
                            rmsLevel = 0f
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH ->
                                    "Suara belum tertangkap jelas. Ketuk mikrofon lalu bicara agak dekat."
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                    "Belum ada suara masuk. Ketuk mikrofon kapan pun siap bicara."
                                SpeechRecognizer.ERROR_AUDIO ->
                                    "Mikrofon sedang dipakai aplikasi lain atau tidak tersedia."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                    "Izin mikrofon belum aktif. Izinkan akses mikrofon dulu ya."
                                SpeechRecognizer.ERROR_NETWORK,
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                    "Pengenalan suara butuh koneksi internet yang stabil."
                                SpeechRecognizer.ERROR_CLIENT -> null
                                else -> "Pengenalan suara terhenti sebentar. Ketuk mikrofon untuk coba lagi."
                            }
                            if (msg != null) {
                                errorMessage = msg
                            }
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val best = matches?.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                        val lang = activeLanguage
                        mainHandler.post {
                            isListening = false
                            rmsLevel = 0f
                            partialTranscript = ""
                            if (best.isNotBlank()) {
                                errorMessage = null
                                onFinalResult(best, lang)
                            } else {
                                errorMessage = "Suara belum terdengar jelas, coba ucapkan lagi ya."
                            }
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            mainHandler.post {
                                partialTranscript = partial
                            }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }
        }
        return recognizer
    }

    fun startListening(language: SpeechInputLanguage = SpeechInputLanguage.JAPANESE) {
        mainHandler.post {
            if (!isAvailable) {
                errorMessage = "Perangkat ini belum memiliki layanan pengenalan suara (Google Speech Services)."
                return@post
            }
            activeLanguage = language
            errorMessage = null
            partialTranscript = ""
            rmsLevel = 0f

            val engine = ensureRecognizer() ?: return@post
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.bcp47)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
            }
            runCatching {
                engine.cancel()
                engine.startListening(intent)
                isListening = true
            }.onFailure {
                isListening = false
                errorMessage = "Gagal menyalakan mikrofon. Coba ketuk sekali lagi."
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            isListening = false
            rmsLevel = 0f
            runCatching { recognizer?.stopListening() }
        }
    }

    fun cancel() {
        mainHandler.post {
            isListening = false
            rmsLevel = 0f
            partialTranscript = ""
            runCatching { recognizer?.cancel() }
        }
    }

    fun clearError() {
        errorMessage = null
    }

    fun release() {
        mainHandler.post {
            isListening = false
            rmsLevel = 0f
            partialTranscript = ""
            runCatching {
                recognizer?.cancel()
                recognizer?.destroy()
            }
            recognizer = null
        }
    }
}

@Composable
fun rememberJapaneseSpeechRecognizer(
    onFinalResult: (transcript: String, language: SpeechInputLanguage) -> Unit
): JapaneseSpeechRecognizer {
    val context = LocalContext.current
    val latestCallback by rememberUpdatedState(onFinalResult)
    val manager = remember(context) {
        JapaneseSpeechRecognizer(context) { text, lang ->
            latestCallback(text, lang)
        }
    }
    DisposableEffect(manager) {
        onDispose { manager.release() }
    }
    return manager
}
