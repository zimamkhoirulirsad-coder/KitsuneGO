package com.example.data.ai

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Base64
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.data.anki.FlashcardItem
import com.example.data.local.DEFAULT_GEMINI_LIVE_MODEL
import com.example.data.local.DEFAULT_GEMINI_LIVE_VOICE
import com.example.data.local.JapaneseLevel
import com.example.data.local.normalizeGeminiLiveModel
import com.example.data.local.normalizeGeminiLiveVoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

private const val TAG = "GeminiLiveKaiwa"
private const val LIVE_WS_ENDPOINT =
    "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
private const val INPUT_SAMPLE_RATE = 16000
private const val OUTPUT_SAMPLE_RATE = 24000
// ~100ms chunk of 16kHz 16-bit mono PCM = 1600 samples * 2 bytes = 3200 bytes
private const val MIC_CHUNK_BYTES = 3200
private const val MAX_PLAYBACK_QUEUE_CHUNKS = 200

enum class LiveKaiwaStatus(val labelId: String) {
    IDLE("Siap mulai"),
    CONNECTING("Menghubungkan..."),
    LISTENING("Mendengarkan..."),
    SENSEI_SPEAKING("Sensei bicara"),
    ERROR("Terjadi kendala")
}

enum class LiveSenseiRole(
    val id: String,
    val label: String,
    val promptDescription: String
) {
    FRIENDLY_TUTOR(
        id = "tutor_ramah",
        label = "Tutor Ramah",
        promptDescription = "sensei wanita dewasa matang (vibe mommy/onee-san) yang lembut, percaya diri, hangat, sedikit menggoda ringan secara playful khas kitsune yang cerdas, namun tetap sangat fokus mengajar dan mengoreksi dengan manis"
    ),
    STRICT_TUTOR(
        id = "tutor_tegas",
        label = "Tutor Tegas",
        promptDescription = "tutor bahasa Jepang yang disiplin dan teliti; tetap sopan dan memotivasi, tapi tegas mengoreksi partikel/bentuk kata yang keliru"
    ),
    CHAT_FRIEND(
        id = "teman_ngobrol",
        label = "Teman Ngobrol",
        promptDescription = "teman ngobrol sebaya dari Jepang yang santai dan akrab untuk latihan percakapan sehari-hari"
    ),
    KONBINI_STAFF(
        id = "pelayan_konbini",
        label = "Pelayan Konbini",
        promptDescription = "staf kasir konbini Jepang yang ramah dan sigap melayani pelanggan di kasir"
    ),
    STATION_STAFF(
        id = "petugas_stasiun",
        label = "Petugas Stasiun",
        promptDescription = "petugas stasiun kereta Jepang yang sopan dan membantu penumpang mencari peron/jalur"
    )
}

@Immutable
data class LiveTranscriptLine(
    val id: String,
    val isFromUser: Boolean,
    val text: String
) {
    fun toTranscriptTurn(): KaiwaTranscriptTurn = KaiwaTranscriptTurn(
        speaker = if (isFromUser) "user" else "sensei",
        spokenLanguage = "ja",
        japanese = text
    )
}

@Immutable
data class LiveKaiwaSessionState(
    val status: LiveKaiwaStatus = LiveKaiwaStatus.IDLE,
    val messages: List<LiveTranscriptLine> = emptyList(),
    val pendingUserTranscript: String = "",
    val pendingSenseiTranscript: String = "",
    val micLevel: Float = 0f,
    val senseiLevel: Float = 0f,
    val isMuted: Boolean = false,
    val errorMessage: String? = null,
    val userTurns: Int = 0
)

/**
 * Real-time bidirectional voice client for Gemini Live API (`BidiGenerateContent` WebSocket).
 * Uses OkHttp WebSocket + AudioRecord (16kHz PCM16 mono, VOICE_COMMUNICATION with AEC/NS)
 * + AudioTrack (24kHz PCM16 mono, MODE_STREAM) with instant barge-in support.
 *
 * Security: API key is NEVER written to Logcat or surfaced inside error strings.
 */
class GeminiLiveKaiwaClient {

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow(LiveKaiwaSessionState())
    val state: StateFlow<LiveKaiwaSessionState> = _state.asStateFlow()

    private var scope: CoroutineScope? = null
    private var webSocket: WebSocket? = null
    private var micJob: Job? = null
    private var playbackThread: Thread? = null

    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var audioTrack: AudioTrack? = null

    private val playbackQueue = LinkedBlockingQueue<ByteArray>(MAX_PLAYBACK_QUEUE_CHUNKS)
    private val isActive = AtomicBoolean(false)
    private val isSetupComplete = AtomicBoolean(false)
    private val isPlaybackRunning = AtomicBoolean(false)
    private val isMutedFlag = AtomicBoolean(false)

    private var activeApiKeyForRedaction: String = ""
    private var lineSeq = 0
    private val userTurnBuffer = StringBuilder()
    private val senseiTurnBuffer = StringBuilder()

    private fun sanitizeError(raw: String?): String {
        val fallback = "Koneksi ke Gemini Live gagal. Periksa API key dan jaringan internetmu."
        if (raw.isNullOrBlank()) return fallback
        val key = activeApiKeyForRedaction
        val cleaned = if (key.isNotBlank()) raw.replace(key, "[REDACTED]") else raw
        return cleaned.trim().take(280).ifBlank { fallback }
    }

    fun startSession(
        apiKey: String,
        model: String,
        voiceName: String,
        systemInstruction: String,
        kickoffGreeting: String
    ) {
        stopSession(resetMessages = true)

        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            _state.value = LiveKaiwaSessionState(
                status = LiveKaiwaStatus.ERROR,
                errorMessage = "API key Gemini belum diisi. Buka Pengaturan Live untuk memasukkan key."
            )
            return
        }

        val cleanModel = normalizeGeminiLiveModel(model).ifBlank { DEFAULT_GEMINI_LIVE_MODEL }
        val cleanVoice = normalizeGeminiLiveVoice(voiceName).ifBlank { DEFAULT_GEMINI_LIVE_VOICE }
        activeApiKeyForRedaction = cleanKey

        isActive.set(true)
        isSetupComplete.set(false)
        isMutedFlag.set(false)
        userTurnBuffer.clear()
        senseiTurnBuffer.clear()
        lineSeq = 0

        val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = sessionScope

        _state.value = LiveKaiwaSessionState(
            status = LiveKaiwaStatus.CONNECTING,
            errorMessage = null
        )

        val encodedKey = try {
            URLEncoder.encode(cleanKey, "UTF-8")
        } catch (_: Exception) {
            cleanKey
        }
        val url = "$LIVE_WS_ENDPOINT?key=$encodedKey"
        val request = Request.Builder().url(url).build()

        webSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                if (!isActive.get()) {
                    ws.close(1000, "Session cancelled")
                    return
                }
                Log.d(TAG, "WebSocket opened; sending setup message")
                val setupJson = buildSetupJson(cleanModel, cleanVoice, systemInstruction)
                val sent = ws.send(setupJson)
                if (!sent) {
                    failSession("Gagal mengirim konfigurasi setup ke server Gemini Live.")
                }
            }

            override fun onMessage(ws: WebSocket, text: String) {
                if (!isActive.get()) return
                handleServerJson(ws, text, kickoffGreeting)
            }

            override fun onMessage(ws: WebSocket, bytes: ByteString) {
                if (!isActive.get()) return
                handleServerJson(ws, bytes.utf8(), kickoffGreeting)
            }

            override fun onClosing(ws: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket closing: code=$code")
                ws.close(1000, null)
                if (isActive.get()) {
                    val isErrorClose = code != 1000
                    if (isErrorClose) {
                        val reasonMsg = sanitizeError(reason).let {
                            if (it.isNotBlank()) "Koneksi ditutup ($code): $it" else "Koneksi ditutup oleh server (kode $code)."
                        }
                        failSession(reasonMsg)
                    } else {
                        stopSession(resetMessages = false)
                    }
                }
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket closed: code=$code")
                if (isActive.get()) {
                    if (code != 1000) {
                        val reasonText = if (reason.isNotBlank()) ": ${sanitizeError(reason)}" else ""
                        failSession("Koneksi terputus (kode $code)$reasonText")
                    } else {
                        stopSession(resetMessages = false)
                    }
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                Log.w(TAG, "WebSocket failure: code=${response?.code}")
                if (!isActive.get()) return
                val serverDetail = try {
                    response?.body?.string()?.take(240)
                } catch (_: Exception) {
                    null
                }
                val rawMessage = buildString {
                    if (response != null) {
                        append("HTTP ${response.code}")
                        if (!response.message.isNullOrBlank()) append(" ${response.message}")
                    }
                    if (!serverDetail.isNullOrBlank()) {
                        if (isNotEmpty()) append(" — ")
                        append(serverDetail)
                    } else if (!t.message.isNullOrBlank()) {
                        if (isNotEmpty()) append(" — ")
                        append(t.message)
                    }
                }
                failSession(sanitizeError(rawMessage))
            }
        })
    }

    private fun buildSetupJson(
        model: String,
        voiceName: String,
        systemInstruction: String
    ): String {
        val voiceConfig = JSONObject().put(
            "prebuiltVoiceConfig",
            JSONObject().put("voiceName", voiceName)
        )
        val speechConfig = JSONObject().put("voiceConfig", voiceConfig)
        val generationConfig = JSONObject()
            .put("responseModalities", JSONArray().put("AUDIO"))
            .put("speechConfig", speechConfig)
        val instructionObj = JSONObject().put(
            "parts",
            JSONArray().put(JSONObject().put("text", systemInstruction))
        )
        val setup = JSONObject()
            .put("model", "models/$model")
            .put("generationConfig", generationConfig)
            .put("systemInstruction", instructionObj)
            .put("inputAudioTranscription", JSONObject())
            .put("outputAudioTranscription", JSONObject())
        return JSONObject().put("setup", setup).toString()
    }

    private fun buildKickoffJson(text: String): String {
        val turn = JSONObject()
            .put("role", "user")
            .put("parts", JSONArray().put(JSONObject().put("text", text)))
        val clientContent = JSONObject()
            .put("turns", JSONArray().put(turn))
            .put("turnComplete", true)
        return JSONObject().put("clientContent", clientContent).toString()
    }

    private fun handleServerJson(ws: WebSocket, rawText: String, kickoffGreeting: String) {
        val json = try {
            JSONObject(rawText)
        } catch (e: Exception) {
            Log.w(TAG, "Ignoring malformed JSON message from server")
            return
        }

        // Top-level server error object
        if (json.has("error")) {
            val errObj = json.optJSONObject("error")
            val msg = errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json.optString("error")
            failSession("Error server Gemini Live: ${sanitizeError(msg)}")
            return
        }

        // 1. Setup acknowledged -> send kickoff greeting & start bidirectional audio
        if (json.has("setupComplete")) {
            if (isSetupComplete.compareAndSet(false, true)) {
                Log.d(TAG, "Setup complete; starting audio I/O and sending kickoff")
                startAudioPlayback()
                startMicStreaming(ws)
                val kickoffJson = buildKickoffJson(kickoffGreeting)
                ws.send(kickoffJson)
                updateState { copy(status = LiveKaiwaStatus.LISTENING, errorMessage = null) }
            }
            return
        }

        // 2. Server content (audio chunks, barge-in, transcriptions, turnComplete)
        val serverContent = json.optJSONObject("serverContent") ?: return

        // Handle barge-in interruption immediately
        if (serverContent.optBoolean("interrupted", false)) {
            Log.d(TAG, "Server signaled interrupted (barge-in); flushing AudioTrack")
            flushPlaybackAudio()
            finalizeSenseiTurnIfAny()
            updateState { copy(status = LiveKaiwaStatus.LISTENING) }
        }

        // Input transcription (user's speech)
        serverContent.optJSONObject("inputTranscription")?.optString("text")?.let { delta ->
            if (delta.isNotEmpty()) {
                synchronized(userTurnBuffer) {
                    userTurnBuffer.append(delta)
                }
                val liveText = synchronized(userTurnBuffer) { userTurnBuffer.toString().trim() }
                updateState { copy(pendingUserTranscript = liveText) }
            }
        }

        // Output transcription (Sensei's speech)
        serverContent.optJSONObject("outputTranscription")?.optString("text")?.let { delta ->
            if (delta.isNotEmpty()) {
                // When Sensei starts speaking, finalize the user's buffered turn first
                finalizeUserTurnIfAny()
                synchronized(senseiTurnBuffer) {
                    senseiTurnBuffer.append(delta)
                }
                val liveText = synchronized(senseiTurnBuffer) { senseiTurnBuffer.toString().trim() }
                updateState { copy(pendingSenseiTranscript = liveText) }
            }
        }

        // Model turn audio chunks
        val modelTurn = serverContent.optJSONObject("modelTurn")
        val parts = modelTurn?.optJSONArray("parts")
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                val inlineData = part.optJSONObject("inlineData") ?: continue
                val mimeType = inlineData.optString("mimeType", "")
                if (mimeType.startsWith("audio/pcm")) {
                    val b64 = inlineData.optString("data", "")
                    if (b64.isNotEmpty()) {
                        try {
                            val pcm = Base64.decode(b64, Base64.DEFAULT)
                            if (pcm.isNotEmpty()) {
                                enqueuePlaybackChunk(pcm)
                                if (_state.value.status != LiveKaiwaStatus.SENSEI_SPEAKING) {
                                    updateState { copy(status = LiveKaiwaStatus.SENSEI_SPEAKING) }
                                }
                            }
                        } catch (_: IllegalArgumentException) {
                            Log.w(TAG, "Failed to decode base64 audio chunk")
                        }
                    }
                }
            }
        }

        // Turn complete -> finalize buffered transcripts
        if (serverContent.optBoolean("turnComplete", false)) {
            finalizeUserTurnIfAny()
            finalizeSenseiTurnIfAny()
            if (isActive.get()) {
                updateState { copy(status = LiveKaiwaStatus.LISTENING) }
            }
        }
    }

    private fun finalizeUserTurnIfAny() {
        val text = synchronized(userTurnBuffer) {
            val s = userTurnBuffer.toString().trim()
            userTurnBuffer.clear()
            s
        }
        if (text.isNotBlank()) {
            val line = LiveTranscriptLine(
                id = "live_${++lineSeq}",
                isFromUser = true,
                text = text
            )
            updateState {
                copy(
                    messages = messages + line,
                    pendingUserTranscript = "",
                    userTurns = userTurns + 1
                )
            }
        } else if (_state.value.pendingUserTranscript.isNotEmpty()) {
            updateState { copy(pendingUserTranscript = "") }
        }
    }

    private fun finalizeSenseiTurnIfAny() {
        val text = synchronized(senseiTurnBuffer) {
            val s = senseiTurnBuffer.toString().trim()
            senseiTurnBuffer.clear()
            s
        }
        if (text.isNotBlank()) {
            val line = LiveTranscriptLine(
                id = "live_${++lineSeq}",
                isFromUser = false,
                text = text
            )
            updateState {
                copy(
                    messages = messages + line,
                    pendingSenseiTranscript = ""
                )
            }
        } else if (_state.value.pendingSenseiTranscript.isNotEmpty()) {
            updateState { copy(pendingSenseiTranscript = "") }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startMicStreaming(ws: WebSocket) {
        val currentScope = scope ?: return
        micJob?.cancel()
        micJob = currentScope.launch {
            val minBuf = AudioRecord.getMinBufferSize(
                INPUT_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                failSession("Mikrofon tidak mendukung format audio 16kHz PCM16.")
                return@launch
            }
            val recordBufSize = maxOf(minBuf * 2, MIC_CHUNK_BYTES * 2)
            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    INPUT_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    recordBufSize
                )
            } catch (e: SecurityException) {
                failSession("Izin mikrofon (RECORD_AUDIO) ditolak.")
                return@launch
            } catch (e: Exception) {
                failSession("Gagal membuka mikrofon: ${sanitizeError(e.message)}")
                return@launch
            }

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder.release() }
                failSession("Mikrofon gagal diinisialisasi. Pastikan tidak dipakai aplikasi lain.")
                return@launch
            }

            audioRecord = recorder
            val sessionId = recorder.audioSessionId
            try {
                if (AcousticEchoCanceler.isAvailable()) {
                    echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
                }
            } catch (_: Exception) {
                Log.w(TAG, "AEC unavailable on this device")
            }
            try {
                if (NoiseSuppressor.isAvailable()) {
                    noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
                }
            } catch (_: Exception) {
                Log.w(TAG, "NoiseSuppressor unavailable on this device")
            }

            val pcmBuffer = ByteArray(MIC_CHUNK_BYTES)
            try {
                recorder.startRecording()
                var lastLevelEmit = 0L
                while (isActive && this@GeminiLiveKaiwaClient.isActive.get()) {
                    val read = recorder.read(pcmBuffer, 0, pcmBuffer.size)
                    if (read > 0) {
                        if (isMutedFlag.get()) {
                            if (_state.value.micLevel != 0f) {
                                updateState { copy(micLevel = 0f) }
                            }
                            continue
                        }
                        val b64 = Base64.encodeToString(pcmBuffer, 0, read, Base64.NO_WRAP)
                        val msg = JSONObject().put(
                            "realtimeInput",
                            JSONObject().put(
                                "audio",
                                JSONObject()
                                    .put("data", b64)
                                    .put("mimeType", "audio/pcm;rate=16000")
                            )
                        ).toString()
                        ws.send(msg)

                        val now = System.currentTimeMillis()
                        if (now - lastLevelEmit >= 90L) {
                            lastLevelEmit = now
                            val level = computeRmsNormalized(pcmBuffer, read)
                            updateState { copy(micLevel = level) }
                        }
                    } else if (read == AudioRecord.ERROR_INVALID_OPERATION || read == AudioRecord.ERROR_BAD_VALUE) {
                        break
                    }
                }
            } catch (e: Exception) {
                if (this@GeminiLiveKaiwaClient.isActive.get()) {
                    failSession("Error saat merekam suara: ${sanitizeError(e.message)}")
                }
            } finally {
                releaseRecorderOnly()
            }
        }
    }

    private fun startAudioPlayback() {
        stopAudioPlayback()
        val minBuf = AudioTrack.getMinBufferSize(
            OUTPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            failSession("Speaker tidak mendukung pemutaran audio 24kHz PCM16.")
            return
        }
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(OUTPUT_SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf * 2, 9600))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            failSession("Gagal menyiapkan output suara: ${sanitizeError(e.message)}")
            return
        }

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track.release() }
            failSession("AudioTrack gagal diinisialisasi.")
            return
        }

        audioTrack = track
        playbackQueue.clear()
        isPlaybackRunning.set(true)
        runCatching { track.play() }

        playbackThread = Thread({
            var lastSenseiEmit = 0L
            while (isPlaybackRunning.get()) {
                val chunk = try {
                    playbackQueue.poll(120, TimeUnit.MILLISECONDS)
                } catch (_: InterruptedException) {
                    break
                }
                if (chunk == null) {
                    if (_state.value.senseiLevel != 0f) {
                        updateState { copy(senseiLevel = 0f) }
                    }
                    continue
                }
                val currentTrack = audioTrack ?: break
                if (!isPlaybackRunning.get()) break
                try {
                    if (currentTrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        currentTrack.play()
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastSenseiEmit >= 45L) {
                        lastSenseiEmit = now
                        val level = computeRmsNormalized(chunk, chunk.size)
                        updateState { copy(senseiLevel = level) }
                    }
                    currentTrack.write(chunk, 0, chunk.size)
                } catch (_: Exception) {
                    break
                }
            }
            if (_state.value.senseiLevel != 0f) {
                updateState { copy(senseiLevel = 0f) }
            }
        }, "GeminiLiveAudioPlayback").apply {
            isDaemon = true
            start()
        }
    }

    private fun enqueuePlaybackChunk(chunk: ByteArray) {
        if (!playbackQueue.offer(chunk)) {
            playbackQueue.poll()
            playbackQueue.offer(chunk)
        }
    }

    private fun flushPlaybackAudio() {
        playbackQueue.clear()
        updateState { copy(senseiLevel = 0f) }
        val track = audioTrack ?: return
        try {
            if (track.state == AudioTrack.STATE_INITIALIZED) {
                track.pause()
                track.flush()
            }
        } catch (_: Exception) {
            // Safe ignore during teardown/interruption
        }
    }

    private fun stopAudioPlayback() {
        isPlaybackRunning.set(false)
        playbackQueue.clear()
        val thread = playbackThread
        playbackThread = null
        thread?.interrupt()
        val track = audioTrack
        audioTrack = null
        if (track != null) {
            runCatching {
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.pause()
                    track.flush()
                    track.stop()
                }
                track.release()
            }
        }
    }

    private fun releaseRecorderOnly() {
        runCatching { echoCanceler?.release() }
        echoCanceler = null
        runCatching { noiseSuppressor?.release() }
        noiseSuppressor = null
        val recorder = audioRecord
        audioRecord = null
        if (recorder != null) {
            runCatching {
                if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.stop()
                }
                recorder.release()
            }
        }
    }

    private fun failSession(message: String) {
        val safeMsg = sanitizeError(message)
        if (!isActive.getAndSet(false)) {
            updateState { copy(status = LiveKaiwaStatus.ERROR, errorMessage = safeMsg, micLevel = 0f) }
            return
        }
        isSetupComplete.set(false)
        finalizeUserTurnIfAny()
        finalizeSenseiTurnIfAny()
        teardownResources()
        updateState {
            copy(
                status = LiveKaiwaStatus.ERROR,
                errorMessage = safeMsg,
                micLevel = 0f,
                senseiLevel = 0f
            )
        }
    }

    fun setMuted(muted: Boolean) {
        isMutedFlag.set(muted)
        updateState { copy(isMuted = muted, micLevel = if (muted) 0f else micLevel) }
    }

    fun toggleMute() {
        setMuted(!isMutedFlag.get())
    }

    fun stopSession(resetMessages: Boolean = false) {
        isActive.set(false)
        isSetupComplete.set(false)
        isMutedFlag.set(false)
        if (!resetMessages) {
            finalizeUserTurnIfAny()
            finalizeSenseiTurnIfAny()
        } else {
            synchronized(userTurnBuffer) { userTurnBuffer.clear() }
            synchronized(senseiTurnBuffer) { senseiTurnBuffer.clear() }
        }
        teardownResources()
        if (resetMessages) {
            _state.value = LiveKaiwaSessionState(status = LiveKaiwaStatus.IDLE)
        } else {
            updateState {
                copy(
                    status = LiveKaiwaStatus.IDLE,
                    pendingUserTranscript = "",
                    pendingSenseiTranscript = "",
                    micLevel = 0f,
                    senseiLevel = 0f,
                    isMuted = false
                )
            }
        }
    }

    private fun teardownResources() {
        micJob?.cancel()
        micJob = null
        releaseRecorderOnly()
        stopAudioPlayback()
        val ws = webSocket
        webSocket = null
        runCatching { ws?.close(1000, "Session ended") }
        val s = scope
        scope = null
        s?.cancel()
    }

    fun release() {
        stopSession(resetMessages = false)
    }

    private fun updateState(transform: LiveKaiwaSessionState.() -> LiveKaiwaSessionState) {
        _state.value = _state.value.transform()
    }

    private fun computeRmsNormalized(buffer: ByteArray, readBytes: Int): Float {
        if (readBytes < 2) return 0f
        var sum = 0.0
        val samples = readBytes / 2
        var i = 0
        while (i + 1 < readBytes) {
            val lo = buffer[i].toInt() and 0xFF
            val hi = buffer[i + 1].toInt()
            val sample = (hi shl 8) or lo
            val normalized = sample / 32768.0
            sum += normalized * normalized
            i += 2
        }
        val rms = sqrt(sum / samples)
        return (rms * 5.0).toFloat().coerceIn(0f, 1f)
    }

    companion object {
        val IRODORI_CHAPTER_OPTIONS: List<String> = listOf("Bebas") + (1..14).map { "Bab $it" }

        fun buildSystemInstruction(
            chapter: String,
            scenario: KaiwaScenarioPreset,
            level: JapaneseLevel,
            role: LiveSenseiRole,
            learnerName: String,
            targetVocab: List<FlashcardItem>
        ): String {
            val levelDesc = when (level) {
                JapaneseLevel.ABSOLUTE_BEGINNER -> "Pemula nol (pakai ungkapan paling dasar, kalimat super pendek dan lambat, bentuk です/ます)"
                JapaneseLevel.BASIC_KANA -> "Dasar Kana / Irodori A1 (kosakata dasar sehari-hari, kalimat pendek sopan です/ます)"
                JapaneseLevel.JLPT_N5 -> "JLPT N5 / Irodori A2 (kalimat pendek-sedang sehari-hari, bentuk です/ます)"
                JapaneseLevel.INTERMEDIATE_N4 -> "JLPT N4 (percakapan alami tingkat menengah dengan variasi pola)"
            }
            val chapterRule = if (chapter == "Bebas") {
                "Bab bebas — pilih kosakata/pola yang cocok dengan level murid dan situasi."
            } else {
                "Fokus pada Irodori $chapter — utamakan kosakata dan pola kalimat yang relevan dengan $chapter dan level terpilih."
            }
            val vocabLine = targetVocab.take(8)
                .joinToString(", ") { "${it.front}(${it.reading.ifBlank { it.romaji }}=${it.meaningId})" }

            return buildString {
                appendLine("Kamu adalah ${role.promptDescription} untuk pelajar Indonesia bernama $learnerName di aplikasi KitsuneGo.")
                appendLine("Situasi percakapan: ${scenario.title} — ${scenario.subtitle}.")
                appendLine("Level murid: $levelDesc.")
                appendLine("Cakupan materi: $chapterRule")
                if (vocabLine.isNotBlank()) {
                    appendLine("Contoh kosakata yang boleh diselipkan: $vocabLine")
                }
                appendLine("ATURAN WAJIB:")
                appendLine("1. Gunakan gaya bicara wanita dewasa yang lembut, percaya diri, hangat, dan menggoda ringan secara sopan khas kitsune; tetap fokus mengajar, bukan sekadar basa-basi.")
                appendLine("2. Hanya gunakan kosakata dan pola kalimat sesuai bab dan level terpilih.")
                appendLine("3. Jalankan peran sesuai pilihan (${role.label}).")
                appendLine("4. Koreksi kesalahan murid dengan manis, lembut, dan singkat.")
                appendLine("5. Selalu tanya balik di akhir giliran agar murid yang paling banyak bicara.")
                appendLine("6. Gunakan kalimat pendek dan natural seperti ngobrol lisan sungguhan.")
                appendLine("7. Campur Bahasa Indonesia HANYA untuk penjelasan singkat bila murid terlihat bingung atau buntu.")
                appendLine("8. Berikan pujian hangat yang sedikit playful saat murid berhasil menjawab dengan baik.")
                appendLine("9. Jangan ceramah panjang; maksimal 2-3 kalimat singkat per giliran.")
            }
        }

        fun buildKickoffGreeting(
            chapter: String,
            scenario: KaiwaScenarioPreset,
            role: LiveSenseiRole,
            learnerName: String
        ): String {
            val materiLabel = if (chapter == "Bebas") "percakapan bebas" else "Irodori $chapter"
            return "Mulai sesi sekarang sebagai ${role.label} dalam situasi \"${scenario.title}\" ($materiLabel). " +
                "Sapa $learnerName dengan singkat dan hangat lalu langsung ajukan satu pertanyaan pembuka dalam bahasa Jepang."
        }
    }
}
