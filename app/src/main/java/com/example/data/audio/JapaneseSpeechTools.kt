package com.example.data.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.speech.tts.TextToSpeech
import android.util.Log
import java.io.File
import java.util.Locale

private const val AUDIO_TAG = "JapaneseSpeechTools"

/**
 * Plays Japanese pronunciation using on-device Android TextToSpeech (Locale.JAPANESE).
 */
class JapaneseTtsPlayer(context: Context) {
    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady: Boolean = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val langResult = tts?.setLanguage(Locale.JAPANESE)
                isReady = langResult != TextToSpeech.LANG_MISSING_DATA &&
                    langResult != TextToSpeech.LANG_NOT_SUPPORTED
                if (!isReady) {
                    // Still allow speaking with default engine fallback rather than silently failing
                    isReady = true
                    Log.w(AUDIO_TAG, "Japanese TTS voice data missing on device; using default fallback")
                }
            } else {
                Log.e(AUDIO_TAG, "TextToSpeech initialization failed with status $status")
            }
        }
    }

    fun speak(text: String, slow: Boolean = false) {
        val engine = tts ?: return
        if (!isReady || text.isBlank()) return
        try {
            engine.setSpeechRate(if (slow) 0.68f else 0.96f)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kitsune_${System.currentTimeMillis()}")
        } catch (e: Exception) {
            Log.e(AUDIO_TAG, "Failed to play Japanese TTS", e)
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            isReady = false
        }
    }
}

/**
 * Records compact M4A/AAC voice audio for Firebase AI Logic audio transcription.
 */
class VoiceAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun startRecording(): Result<Unit> {
        return try {
            stopAndDiscard()
            val file = File(context.cacheDir, "kitsune_kaiwa_${System.currentTimeMillis()}.m4a")
            outputFile = file

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(16000)
            mr.setAudioEncodingBitRate(32000)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(AUDIO_TAG, "Failed to start audio recording", e)
            stopAndDiscard()
            Result.failure(e)
        }
    }

    fun stopAndReadBytes(): Result<ByteArray> {
        val mr = recorder ?: return Result.failure(IllegalStateException("Rekaman belum dimulai."))
        val file = outputFile
        return try {
            mr.stop()
            mr.release()
            recorder = null
            if (file == null || !file.exists() || file.length() == 0L) {
                Result.failure(IllegalStateException("Audio terlalu singkat. Coba tekan dan bicara lebih lama."))
            } else {
                val bytes = file.readBytes()
                file.delete()
                outputFile = null
                Result.success(bytes)
            }
        } catch (e: Exception) {
            Log.e(AUDIO_TAG, "Failed to stop recording cleanly", e)
            stopAndDiscard()
            Result.failure(IllegalStateException("Rekaman terlalu singkat atau terputus. Coba ulangi lagi."))
        }
    }

    fun stopAndDiscard() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        try {
            outputFile?.delete()
        } catch (_: Exception) {
        }
        outputFile = null
    }
}
