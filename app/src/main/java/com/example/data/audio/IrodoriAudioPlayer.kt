package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val HYBRID_AUDIO_TAG = "IrodoriAudioPlayer"

/**
 * Hybrid Japanese audio player for KitsuneGo.
 * - Plays native Irodori MP3/M4A tracks with local disk caching when a native audio base URL
 *   is configured (e.g. Cloudflare R2, Firebase Storage, or GitHub Releases) with speed control.
 * - Automatically falls back to on-device [JapaneseTtsPlayer] when offline or no native track
 *   is configured yet, ensuring uninterrupted study and minimal APK size.
 */
class IrodoriAudioPlayer(
    context: Context,
    private val baseUrlProvider: () -> String
) {
    private val appContext = context.applicationContext
    private val ttsPlayer = JapaneseTtsPlayer(appContext)
    private val cacheDir = File(appContext.filesDir, "irodori_audio_cache").apply { mkdirs() }
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var mediaPlayer: MediaPlayer? = null

    fun speak(text: String, slow: Boolean = false) {
        stopMediaPlayer()
        ttsPlayer.speak(text, slow)
    }

    /**
     * Plays an Irodori track by [trackKey] (e.g. "00-01" or "L00_PH_01") at [playbackSpeed]
     * (e.g. 0.75f or 1.0f), caching native audio locally if a base URL is configured,
     * otherwise seamlessly speaking [fallbackJapanese] via Japanese TTS.
     */
    fun playTrackOrSpeak(
        trackKey: String?,
        fallbackJapanese: String,
        playbackSpeed: Float = 1.0f,
        onFinished: (() -> Unit)? = null
    ) {
        stop()
        val safeSpeed = playbackSpeed.coerceIn(0.65f, 1.25f)
        val cleanKey = trackKey?.trim().orEmpty()
        val baseUrl = baseUrlProvider().trim().trimEnd('/')

        if (cleanKey.isNotEmpty() && (isTrackCached(cleanKey) || baseUrl.startsWith("https://"))) {
            ioScope.launch {
                val cachedFile = resolveOrDownloadTrack(cleanKey, baseUrl)
                withContext(Dispatchers.Main) {
                    if (cachedFile != null && cachedFile.exists() && cachedFile.length() > 0L) {
                        playLocalFile(cachedFile, safeSpeed, onFinished)
                    } else {
                        ttsPlayer.speak(fallbackJapanese, slow = safeSpeed < 0.85f)
                        onFinished?.invoke()
                    }
                }
            }
        } else {
            ttsPlayer.speak(fallbackJapanese, slow = safeSpeed < 0.85f)
        }
    }

    fun isTrackCached(trackKey: String): Boolean {
        val safeName = sanitizeKey(trackKey)
        return resolveCachedFile(safeName) != null
    }

    private fun resolveCachedFile(safeName: String): File? {
        val opus = File(cacheDir, "$safeName.opus")
        if (opus.exists() && opus.length() > 0L) return opus
        val mp3 = File(cacheDir, "$safeName.mp3")
        if (mp3.exists() && mp3.length() > 0L) return mp3
        return null
    }

    fun getCacheSizeBytes(): Long {
        return cacheDir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    fun getCachedTrackCount(): Int {
        return cacheDir.listFiles()?.count { it.isFile && it.length() > 0L } ?: 0
    }

    fun clearCache(): Boolean {
        stopMediaPlayer()
        return try {
            cacheDir.listFiles()?.forEach { it.delete() }
            true
        } catch (e: Exception) {
            Log.w(HYBRID_AUDIO_TAG, "Failed to clear audio cache", e)
            false
        }
    }

    private fun resolveBaseUrlForTrack(safeName: String, configuredBaseUrl: String): String {
        if (!configuredBaseUrl.contains("github.com/zimamkhoirulirsad-coder/KitsuneGO/releases/download")) {
            return configuredBaseUrl
        }
        val tag = when {
            safeName.startsWith("Y_") -> "irodori-a1-v1"
            safeName.startsWith("Z_") -> "irodori-a2-v1"
            else -> "irodori-starter-v1"
        }
        return "https://github.com/zimamkhoirulirsad-coder/KitsuneGO/releases/download/$tag"
    }

    private fun resolveOrDownloadTrack(trackKey: String, baseUrl: String): File? {
        val safeName = sanitizeKey(trackKey)
        resolveCachedFile(safeName)?.let { return it }
        val effectiveBaseUrl = resolveBaseUrlForTrack(safeName, baseUrl)
        if (!effectiveBaseUrl.startsWith("https://")) return null

        for (ext in listOf("opus", "mp3")) {
            val downloaded = downloadTrackWithExt(safeName, ext, effectiveBaseUrl)
            if (downloaded != null) return downloaded
        }
        return null
    }

    private fun downloadTrackWithExt(safeName: String, ext: String, baseUrl: String): File? {
        val target = File(cacheDir, "$safeName.$ext")
        val temp = File(cacheDir, "$safeName.$ext.tmp")
        return try {
            val url = URL("$baseUrl/$safeName.$ext")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 12000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { input ->
                    temp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (temp.length() > 0L && temp.renameTo(target)) {
                    target
                } else {
                    temp.delete()
                    null
                }
            } else {
                conn.disconnect()
                null
            }
        } catch (e: Exception) {
            Log.w(HYBRID_AUDIO_TAG, "Native track download skipped for $safeName.$ext: ${e.message}")
            temp.delete()
            null
        }
    }

    private fun playLocalFile(file: File, speed: Float, onFinished: (() -> Unit)?) {
        stopMediaPlayer()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(file.absolutePath)
                prepare()
                try {
                    playbackParams = playbackParams.setSpeed(speed)
                } catch (_: Exception) {
                }
                setOnCompletionListener {
                    stopMediaPlayer()
                    onFinished?.invoke()
                }
                start()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.e(HYBRID_AUDIO_TAG, "MediaPlayer failed for ${file.name}", e)
            stopMediaPlayer()
            onFinished?.invoke()
        }
    }

    private fun sanitizeKey(raw: String): String =
        raw.trim()
            .removeSuffix(".opus")
            .removeSuffix(".mp3")
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')

    private fun stopMediaPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun stop() {
        stopMediaPlayer()
        ttsPlayer.stop()
    }

    fun release() {
        stop()
        ttsPlayer.release()
        ioScope.cancel()
    }
}
