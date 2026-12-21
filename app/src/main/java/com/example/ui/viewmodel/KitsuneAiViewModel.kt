package com.example.ui.viewmodel

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.CardSenseiInsight
import com.example.data.ai.KaiwaScenarioPreset
import com.example.data.ai.KaiwaScenarios
import com.example.data.ai.KaiwaTranscriptCodec
import com.example.data.ai.KaiwaTranscriptTurn
import com.example.data.ai.KitsuneAiService
import com.example.data.ai.SenseiLearnerContext
import com.example.data.anki.FlashcardItem
import com.example.data.audio.SpeechInputLanguage
import com.example.data.firebase.SenseiMemoryProfile
import com.example.data.local.JapaneseLevel
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "KitsuneAiViewModel"

@Immutable
sealed interface SenseiUiState {
    data object Idle : SenseiUiState
    data class Loading(val cardFront: String) : SenseiUiState
    data class Success(val insight: CardSenseiInsight) : SenseiUiState
    data class Error(val message: String) : SenseiUiState
}

@Immutable
data class KaiwaChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val spokenLanguage: SpeechInputLanguage = SpeechInputLanguage.JAPANESE,
    val japanese: String,
    val furigana: String = "",
    val romaji: String = "",
    val indonesian: String = "",
    val spokenCoachingId: String = "",
    val naturalSuggestionJp: String = ""
) {
    fun toTranscriptTurn(): KaiwaTranscriptTurn = KaiwaTranscriptTurn(
        speaker = if (isFromUser) "user" else "sensei",
        spokenLanguage = if (spokenLanguage == SpeechInputLanguage.INDONESIAN) "id" else "ja",
        japanese = japanese,
        furigana = furigana,
        romaji = romaji,
        indonesian = indonesian,
        senseiCoachingId = spokenCoachingId,
        naturalSuggestionJp = naturalSuggestionJp
    )
}

@Immutable
data class KaiwaSavePayload(
    val scenarioId: String,
    val scenarioTitle: String,
    val score: Int,
    val turns: Int,
    val summary: String,
    val transcriptJson: String,
    val senseiTakeaway: String,
    val focusTopics: List<String>,
    val weakPoints: List<String>,
    val updatedMemory: SenseiMemoryProfile
)

@Immutable
data class KaiwaUiState(
    val scenario: KaiwaScenarioPreset = KaiwaScenarios.presets.first(),
    val targetDeckTitle: String = "",
    val targetVocab: List<FlashcardItem> = emptyList(),
    val messages: List<KaiwaChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val isSavingSession: Boolean = false,
    val errorMessage: String? = null,
    val userTurns: Int = 0,
    val latestScore: Int = 78,
    val sessionSaved: Boolean = false,
    val observedWeakPoints: List<String> = emptyList(),
    val observedMasteredPoints: List<String> = emptyList(),
    val lastTakeaway: String? = null
)

class KitsuneAiViewModel(
    private val aiService: KitsuneAiService = KitsuneAiService()
) : ViewModel() {

    private val insightCache = LinkedHashMap<String, CardSenseiInsight>()

    private val _senseiState = MutableStateFlow<SenseiUiState>(SenseiUiState.Idle)
    val senseiState: StateFlow<SenseiUiState> = _senseiState.asStateFlow()

    private val _kaiwaState = MutableStateFlow(KaiwaUiState())
    val kaiwaState: StateFlow<KaiwaUiState> = _kaiwaState.asStateFlow()

    private val kaiwaHistory = mutableListOf<Content>()
    private var msgSeq = 0

    // --- Card AI Sensei ---

    fun loadCardInsight(
        card: FlashcardItem,
        userLevel: JapaneseLevel,
        learnerContext: SenseiLearnerContext? = null,
        customQuestion: String? = null,
        forceRefresh: Boolean = false
    ) {
        val cacheKey = "${card.id}_${userLevel.name}_${customQuestion.orEmpty().trim()}"
        if (!forceRefresh && customQuestion.isNullOrBlank()) {
            insightCache[cacheKey]?.let { cached ->
                _senseiState.value = SenseiUiState.Success(cached)
                return
            }
        }

        viewModelScope.launch {
            _senseiState.value = SenseiUiState.Loading(card.front)
            try {
                val insight = aiService.analyzeCard(
                    card = card,
                    userLevel = userLevel,
                    learnerContext = learnerContext,
                    customQuestion = customQuestion
                )
                if (customQuestion.isNullOrBlank()) {
                    insightCache[cacheKey] = insight
                }
                _senseiState.value = SenseiUiState.Success(insight)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Sensei timed out after fallback", e)
                _senseiState.value = SenseiUiState.Error(
                    "Koneksi ke AI Sensei melewati batas waktu. Coba ketuk Ulangi."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Sensei failed", e)
                _senseiState.value = SenseiUiState.Error(
                    e.localizedMessage ?: "Gagal memuat penjelasan AI Sensei."
                )
            }
        }
    }

    fun clearSenseiState() {
        _senseiState.value = SenseiUiState.Idle
    }

    // --- Live Voice-First AI Kaiwa Sensei ---

    fun startKaiwaSession(
        scenario: KaiwaScenarioPreset,
        learnerContext: SenseiLearnerContext,
        deckTitle: String,
        targetVocab: List<FlashcardItem>
    ) {
        kaiwaHistory.clear()
        msgSeq = 0
        val pickedVocab = targetVocab.shuffled().take(6)
        _kaiwaState.value = KaiwaUiState(
            scenario = scenario,
            targetDeckTitle = deckTitle,
            targetVocab = pickedVocab,
            messages = emptyList(),
            isLoading = true,
            isSavingSession = false,
            errorMessage = null,
            userTurns = 0,
            latestScore = 78,
            sessionSaved = false,
            observedWeakPoints = emptyList(),
            observedMasteredPoints = emptyList(),
            lastTakeaway = null
        )

        viewModelScope.launch {
            try {
                val turn = aiService.generateKaiwaTurn(
                    scenario = scenario,
                    learnerContext = learnerContext,
                    targetVocab = pickedVocab,
                    history = emptyList(),
                    userInput = null
                )
                kaiwaHistory.add(content("user") { text("Mulai skenario suara: ${scenario.title}") })
                kaiwaHistory.add(content("model") { text("${turn.spokenCoachingId}\n${turn.japanese}") })

                val openingMsg = KaiwaChatMessage(
                    id = "m_${++msgSeq}",
                    isFromUser = false,
                    japanese = turn.japanese,
                    furigana = turn.furigana,
                    romaji = turn.romaji,
                    indonesian = turn.indonesian,
                    spokenCoachingId = turn.spokenCoachingId
                )
                _kaiwaState.value = _kaiwaState.value.copy(
                    messages = listOf(openingMsg),
                    isLoading = false,
                    errorMessage = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Kaiwa start timed out", e)
                _kaiwaState.value = _kaiwaState.value.copy(
                    isLoading = false,
                    errorMessage = "Waktu tunggu Kitsune Sensei habis. Ketuk Muat Ulang untuk memulai."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Kaiwa start failed", e)
                _kaiwaState.value = _kaiwaState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Gagal terhubung ke Kitsune Sensei."
                )
            }
        }
    }

    fun sendVoiceTurn(
        transcript: String,
        spokenLanguage: SpeechInputLanguage,
        learnerContext: SenseiLearnerContext
    ) {
        val clean = transcript.trim()
        if (clean.isEmpty()) return
        val current = _kaiwaState.value
        if (current.isLoading || current.isSavingSession) return

        val userMsg = KaiwaChatMessage(
            id = "m_${++msgSeq}",
            isFromUser = true,
            spokenLanguage = spokenLanguage,
            japanese = clean
        )
        _kaiwaState.value = current.copy(
            messages = current.messages + userMsg,
            isLoading = true,
            errorMessage = null,
            userTurns = current.userTurns + 1,
            sessionSaved = false
        )

        viewModelScope.launch {
            try {
                val turn = aiService.generateKaiwaTurn(
                    scenario = current.scenario,
                    learnerContext = learnerContext,
                    targetVocab = current.targetVocab,
                    history = kaiwaHistory.toList(),
                    userInput = clean,
                    spokenLanguage = spokenLanguage
                )
                kaiwaHistory.add(content("user") { text(clean) })
                kaiwaHistory.add(content("model") { text("${turn.spokenCoachingId}\n${turn.japanese}") })

                val aiMsg = KaiwaChatMessage(
                    id = "m_${++msgSeq}",
                    isFromUser = false,
                    japanese = turn.japanese,
                    furigana = turn.furigana,
                    romaji = turn.romaji,
                    indonesian = turn.indonesian,
                    spokenCoachingId = turn.spokenCoachingId,
                    naturalSuggestionJp = turn.naturalSuggestionJp
                )
                val updated = _kaiwaState.value
                val nextWeak = if (turn.detectedWeakPoint.isNotBlank()) {
                    (updated.observedWeakPoints + turn.detectedWeakPoint).distinct().take(10)
                } else {
                    updated.observedWeakPoints
                }
                val nextMastered = if (turn.masteredPoint.isNotBlank()) {
                    (updated.observedMasteredPoints + turn.masteredPoint).distinct().take(10)
                } else {
                    updated.observedMasteredPoints
                }

                _kaiwaState.value = updated.copy(
                    messages = updated.messages + aiMsg,
                    isLoading = false,
                    errorMessage = null,
                    latestScore = turn.progressScore,
                    observedWeakPoints = nextWeak,
                    observedMasteredPoints = nextMastered
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Kaiwa reply timed out", e)
                _kaiwaState.value = _kaiwaState.value.copy(
                    isLoading = false,
                    errorMessage = "Sensei agak lama merespons. Coba ucapkan lagi ya."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Kaiwa reply failed", e)
                _kaiwaState.value = _kaiwaState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Gagal mendapatkan balasan Kitsune Sensei."
                )
            }
        }
    }

    /**
     * Saves the full per-user transcript AND lets Gemini distill what Kitsune Sensei learned
     * about this learner into an updated [SenseiMemoryProfile].
     */
    fun finalizeAndSaveSession(
        learnerContext: SenseiLearnerContext,
        onReadyToPersist: (KaiwaSavePayload) -> Unit
    ) {
        val current = _kaiwaState.value
        if (current.isSavingSession || current.userTurns <= 0 || current.sessionSaved) return

        _kaiwaState.value = current.copy(isSavingSession = true, errorMessage = null)
        val turns = current.messages.map { it.toTranscriptTurn() }
        val transcriptJson = KaiwaTranscriptCodec.encode(turns)

        viewModelScope.launch {
            val existingMem = learnerContext.memory
            val reflection = try {
                aiService.summarizeSessionAndLearn(
                    scenario = current.scenario,
                    learnerContext = learnerContext,
                    transcriptTurns = turns,
                    observedWeakPoints = current.observedWeakPoints,
                    observedMasteredPoints = current.observedMasteredPoints
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Using deterministic Sensei reflection fallback", e)
                null
            }

            val mergedStrengths = (
                (reflection?.strengths.orEmpty()) +
                    current.observedMasteredPoints +
                    (existingMem?.strengths.orEmpty())
                ).map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)

            val mergedWeakAreas = (
                (reflection?.weakAreas.orEmpty()) +
                    current.observedWeakPoints +
                    (existingMem?.weakAreas.orEmpty())
                ).map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)

            val focusTopics = (
                reflection?.focusTopics.orEmpty().ifEmpty { listOf(current.scenario.title) }
                ).distinct().take(10)

            val mergedPracticed = (
                (existingMem?.practicedTopics.orEmpty()) + focusTopics
                ).map { it.trim() }.filter { it.isNotBlank() }.distinct().takeLast(18)

            val summary = reflection?.sessionSummary?.take(380)
                ?: "Ngobrol ${current.scenario.title} (${current.userTurns} giliran bicara) • Skor ${current.latestScore}/100"
            val takeaway = reflection?.senseiTakeaway?.take(760)
                ?: "Bagus sudah melatih ${current.scenario.title} secara lisan! Lanjutkan latihan rutin agar makin lancar."
            val coachSummary = reflection?.updatedCoachSummary?.take(960)
                ?: existingMem?.coachSummary?.takeIf { it.isNotBlank() }
                ?: "${learnerContext.learnerName} aktif berlatih ${current.scenario.title} pada materi ${learnerContext.activeTrackTitle}."
            val nextTopic = reflection?.recommendedNextTopic?.take(220)
                ?: if (mergedWeakAreas.isNotEmpty()) {
                    "Perkuat ${mergedWeakAreas.first()} sambil ngobrol santai bersama Sensei."
                } else {
                    "Coba skenario baru dari materi ${learnerContext.activeTrackTitle}."
                }
            val nextScenarioId = reflection?.recommendedScenarioId?.ifBlank { "sensei_personal_tutor" }
                ?: "sensei_personal_tutor"

            val updatedMemory = SenseiMemoryProfile(
                id = "profile",
                userId = existingMem?.userId.orEmpty(),
                coachSummary = coachSummary,
                strengths = mergedStrengths,
                weakAreas = mergedWeakAreas,
                recommendedNextTopic = nextTopic,
                recommendedScenarioId = nextScenarioId,
                practicedTopics = mergedPracticed,
                totalVoiceSessions = (existingMem?.totalVoiceSessions ?: 0) + 1,
                totalVoiceTurns = (existingMem?.totalVoiceTurns ?: 0) + current.userTurns
            )

            val payload = KaiwaSavePayload(
                scenarioId = current.scenario.id,
                scenarioTitle = current.scenario.title,
                score = current.latestScore.coerceIn(50, 100),
                turns = current.userTurns,
                summary = summary,
                transcriptJson = transcriptJson,
                senseiTakeaway = takeaway,
                focusTopics = focusTopics,
                weakPoints = current.observedWeakPoints.distinct().take(10),
                updatedMemory = updatedMemory
            )

            _kaiwaState.value = _kaiwaState.value.copy(
                isSavingSession = false,
                sessionSaved = true,
                lastTakeaway = takeaway
            )
            onReadyToPersist(payload)
        }
    }
}
