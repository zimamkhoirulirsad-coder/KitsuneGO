package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.KaiwaAiService
import com.example.data.ai.PronunciationResult
import com.example.data.curriculum.ExerciseType
import com.example.data.curriculum.IrodoriCatalog
import com.example.data.curriculum.IrodoriPhrase
import com.example.data.curriculum.IrodoriUnit
import com.example.data.curriculum.KaiwaScenario
import com.example.data.curriculum.QuizExercise
import com.example.data.curriculum.UnitAccent
import com.example.data.firebase.CardMastery
import com.example.data.firebase.KaiwaLog
import com.example.data.firebase.KitsuneProgressStore
import com.example.data.firebase.UnitProgress
import com.example.data.firebase.UserProfile
import com.example.data.local.LearningAssistPreferences
import com.example.data.local.ReminderSettings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val VM_TAG = "KitsuneViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

data class LearnerDashboardData(
    val profile: UserProfile,
    val unitProgress: Map<String, UnitProgress>,
    val cardMastery: Map<String, CardMastery>,
    val kaiwaLogs: List<KaiwaLog>
)

data class ActiveQuizState(
    val unit: IrodoriUnit,
    val currentIndex: Int = 0,
    val selectedOption: String? = null,
    val selectedWordTokens: List<Int> = emptyList(),
    val matchedPairIds: Set<String> = emptySet(),
    val selectedJpPairId: String? = null,
    val wrongPairFlashId: String? = null,
    val answeredCorrectly: Boolean? = null,
    val correctCount: Int = 0,
    val comboCount: Int = 0,
    val sessionHearts: Int = 5,
    val isFinished: Boolean = false,
    val outOfHearts: Boolean = false,
    val earnedXp: Int = 0,
    val earnedGems: Int = 0
)

data class PronunciationUiState(
    val selectedPhrase: IrodoriPhrase = IrodoriCatalog.bab0Phrases.first(),
    val isRecording: Boolean = false,
    val isAnalyzing: Boolean = false,
    val result: PronunciationResult? = null,
    val errorMessage: String? = null
)

data class RoleplayMessage(
    val id: String,
    val fromSensei: Boolean,
    val japanese: String,
    val furigana: String = "",
    val romaji: String = "",
    val indonesian: String = "",
    val feedbackId: String = "",
    val score: Int? = null
)

data class RoleplayUiState(
    val selectedScenario: KaiwaScenario = IrodoriCatalog.kaiwaScenarios.first(),
    val messages: List<RoleplayMessage> = listOf(initialSenseiMessage(IrodoriCatalog.kaiwaScenarios.first())),
    val isRecording: Boolean = false,
    val isSending: Boolean = false,
    val errorMessage: String? = null,
    val turnsCompleted: Int = 0
)

private fun initialSenseiMessage(scenario: KaiwaScenario): RoleplayMessage = RoleplayMessage(
    id = "intro_${scenario.id}",
    fromSensei = true,
    japanese = scenario.openingJapanese,
    furigana = scenario.openingFurigana,
    romaji = scenario.openingRomaji,
    indonesian = scenario.openingIndonesian
)

class KitsuneViewModel(
    private val repository: KitsuneProgressStore,
    private val assistPrefs: LearningAssistPreferences,
    private val aiService: KaiwaAiService = KaiwaAiService()
) : ViewModel() {

    private val _initError = MutableStateFlow<String?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val missedExerciseIds: StateFlow<Set<String>> = assistPrefs.missedExerciseIds
    val kotobaClaimedToday: StateFlow<Boolean> = assistPrefs.kotobaClaimedToday
    val reminderSettings: StateFlow<ReminderSettings> = assistPrefs.reminderSettings
    val nativeAudioBaseUrl: StateFlow<String> = assistPrefs.nativeAudioBaseUrl

    private val _activeQuiz = MutableStateFlow<ActiveQuizState?>(null)
    val activeQuiz: StateFlow<ActiveQuizState?> = _activeQuiz.asStateFlow()

    private val _pronunciationState = MutableStateFlow(PronunciationUiState())
    val pronunciationState: StateFlow<PronunciationUiState> = _pronunciationState.asStateFlow()

    private val _roleplayState = MutableStateFlow(RoleplayUiState())
    val roleplayState: StateFlow<RoleplayUiState> = _roleplayState.asStateFlow()

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfileInitialized()
            result.onFailure { err ->
                _initError.value = err.localizedMessage ?: "Gagal menyiapkan profil belajar."
            }
        }
    }

    val dashboardState: StateFlow<DataUiState<LearnerDashboardData>> = combine(
        repository.observeUserProfile(),
        repository.observeUnitProgress(),
        repository.observeCardMastery(),
        repository.observeKaiwaLogs()
    ) { profile, units, cards, logs ->
        LearnerDashboardData(
            profile = profile ?: UserProfile(),
            unitProgress = units.associateBy { it.unitId },
            cardMastery = cards.associateBy { it.cardId },
            kaiwaLogs = logs
        )
    }
        .map<LearnerDashboardData, DataUiState<LearnerDashboardData>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Gagal memuat progres belajar."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    private fun currentProfileOrDefault(): UserProfile {
        return (dashboardState.value as? DataUiState.Success)?.data?.profile ?: UserProfile()
    }

    private fun currentUnitProgressMap(): Map<String, UnitProgress> {
        return (dashboardState.value as? DataUiState.Success)?.data?.unitProgress ?: emptyMap()
    }

    private fun currentCardMasteryMap(): Map<String, CardMastery> {
        return (dashboardState.value as? DataUiState.Success)?.data?.cardMastery ?: emptyMap()
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // --- QUIZ SESSION FLOW ---

    fun startUnitQuiz(unit: IrodoriUnit) {
        val profile = currentProfileOrDefault()
        if (profile.hearts <= 0) {
            _snackbarMessage.value = "Hati kamu habis! Isi ulang di tab Profil pakai Koban ya."
            return
        }
        _activeQuiz.value = ActiveQuizState(
            unit = unit,
            sessionHearts = profile.hearts.coerceIn(1, 5)
        )
    }

    /**
     * Dynamically constructs a targeted Smart Review ("Latihan Kelemahan") session
     * combining previously missed quiz items, weak Kotoba/Kanji cards, and Bab 0 contrast drills.
     */
    fun startSmartReviewSession() {
        val profile = currentProfileOrDefault()
        if (profile.hearts <= 0) {
            _snackbarMessage.value = "Hati kamu habis! Isi ulang di tab Profil pakai Koban ya."
            return
        }

        val allExercisesById = IrodoriCatalog.getAllUnits()
            .flatMap { it.exercises }
            .associateBy { it.id }

        val selected = mutableListOf<QuizExercise>()

        // 1) Add exercises previously answered incorrectly
        missedExerciseIds.value.forEach { exId ->
            allExercisesById[exId]?.let { selected.add(it) }
        }

        // 2) Add auto-generated drills from weak flashcards (reviewed but mastery < 2)
        val weakCards = currentCardMasteryMap().values
            .filter { it.reviewCount > 0 && it.masteryLevel < 2 }
            .take(3)

        weakCards.forEach { mastery ->
            val kotoba = IrodoriCatalog.kotobaCards.firstOrNull { it.id == mastery.cardId }
            if (kotoba != null) {
                val distractors = IrodoriCatalog.kotobaCards
                    .filter { it.id != kotoba.id }
                    .shuffled()
                    .take(3)
                    .map { it.indonesian }
                selected.add(
                    QuizExercise(
                        id = "WEAK_KOT_${kotoba.id}",
                        type = ExerciseType.MULTIPLE_CHOICE_MEANING,
                        promptId = "Review Kartu Lemah: Apa arti kata ini?",
                        japaneseText = kotoba.japanese,
                        furiganaText = kotoba.furigana,
                        romajiText = kotoba.romaji,
                        audioJapanese = kotoba.furigana.ifBlank { kotoba.japanese },
                        options = (distractors + kotoba.indonesian).shuffled(),
                        correctOption = kotoba.indonesian,
                        explanationId = "「${kotoba.japanese} (${kotoba.romaji})」 artinya '${kotoba.indonesian}'. Contoh: ${kotoba.exampleJp}"
                    )
                )
            } else {
                val kanji = IrodoriCatalog.kanjiCards.firstOrNull { it.id == mastery.cardId }
                if (kanji != null) {
                    val distractors = IrodoriCatalog.kanjiCards
                        .filter { it.id != kanji.id }
                        .shuffled()
                        .take(3)
                        .map { it.meaningId }
                    selected.add(
                        QuizExercise(
                            id = "WEAK_KAN_${kanji.id}",
                            type = ExerciseType.MULTIPLE_CHOICE_MEANING,
                            promptId = "Review Kanji Lemah: Apa arti Kanji 「${kanji.character}」?",
                            japaneseText = kanji.character,
                            furiganaText = kanji.sampleWordFurigana,
                            romajiText = "On: ${kanji.onyomi} / Kun: ${kanji.kunyomi}",
                            audioJapanese = kanji.sampleWordFurigana,
                            options = (distractors + kanji.meaningId).shuffled(),
                            correctOption = kanji.meaningId,
                            explanationId = "${kanji.character} = ${kanji.meaningId}. Trik ingat: ${kanji.mnemonicId}"
                        )
                    )
                }
            }
        }

        // 3) Top up with tricky Bab 0 contrast items so Smart Review is always a crisp 4+ item drill
        if (selected.size < 4) {
            val trickyIds = listOf("L00_U04_E4", "L00_B_E2", "L00_U05_E1", "L00_U04_E1", "L00_U02_E1")
            trickyIds.forEach { id ->
                if (selected.size < 4 && selected.none { it.id == id }) {
                    allExercisesById[id]?.let { selected.add(it) }
                }
            }
        }

        val reviewUnit = IrodoriUnit(
            id = "SMART_REVIEW",
            lessonId = "L00",
            order = 99,
            audioTrack = "REVIEW",
            titleJp = "弱点復習",
            titleFurigana = "じゃくてんふくしゅう",
            titleId = "Latihan Kelemahan",
            canDoId = "Memperkuat soal yang pernah salah dan kartu Kotoba/Kanji yang masih perlu diulang.",
            xpReward = 25,
            gemsReward = 10,
            accent = UnitAccent.FUJI,
            isBossReview = false,
            phrases = emptyList(),
            exercises = selected.take(6)
        )

        _activeQuiz.value = ActiveQuizState(
            unit = reviewUnit,
            sessionHearts = profile.hearts.coerceIn(1, 5)
        )
    }

    fun closeQuiz() {
        _activeQuiz.value = null
    }

    fun selectQuizOption(option: String) {
        _activeQuiz.update { state ->
            if (state == null || state.answeredCorrectly != null) state
            else state.copy(selectedOption = option)
        }
    }

    fun toggleWordBankToken(tokenIndex: Int) {
        _activeQuiz.update { state ->
            if (state == null || state.answeredCorrectly != null) state
            else {
                val updated = if (tokenIndex in state.selectedWordTokens) {
                    state.selectedWordTokens - tokenIndex
                } else {
                    state.selectedWordTokens + tokenIndex
                }
                state.copy(selectedWordTokens = updated)
            }
        }
    }

    fun selectMatchPairSide(pairId: String, isJapaneseSide: Boolean) {
        _activeQuiz.update { state ->
            if (state == null || state.answeredCorrectly != null) return@update state
            if (pairId in state.matchedPairIds) return@update state

            if (isJapaneseSide) {
                state.copy(selectedJpPairId = pairId, wrongPairFlashId = null)
            } else {
                val chosenJp = state.selectedJpPairId ?: return@update state
                if (chosenJp == pairId) {
                    val newMatched = state.matchedPairIds + pairId
                    val exercise = state.unit.exercises[state.currentIndex]
                    val allMatched = newMatched.size >= exercise.matchPairs.size
                    if (allMatched) {
                        state.copy(
                            matchedPairIds = newMatched,
                            selectedJpPairId = null,
                            wrongPairFlashId = null,
                            answeredCorrectly = true,
                            correctCount = state.correctCount + 1,
                            comboCount = state.comboCount + 1
                        )
                    } else {
                        state.copy(
                            matchedPairIds = newMatched,
                            selectedJpPairId = null,
                            wrongPairFlashId = null
                        )
                    }
                } else {
                    val exercise = state.unit.exercises.getOrNull(state.currentIndex)
                    if (exercise != null && !exercise.id.startsWith("WEAK_")) {
                        assistPrefs.recordMissedExercise(exercise.id)
                    }
                    val nextHearts = (state.sessionHearts - 1).coerceAtLeast(0)
                    state.copy(
                        selectedJpPairId = null,
                        wrongPairFlashId = pairId,
                        sessionHearts = nextHearts,
                        comboCount = 0,
                        outOfHearts = nextHearts == 0
                    )
                }
            }
        }
    }

    fun submitCurrentExercise() {
        val state = _activeQuiz.value ?: return
        if (state.answeredCorrectly != null) return
        val exercise = state.unit.exercises.getOrNull(state.currentIndex) ?: return

        val isCorrect = when (exercise.type) {
            ExerciseType.MULTIPLE_CHOICE_MEANING,
            ExerciseType.LISTEN_AND_CHOOSE -> state.selectedOption == exercise.correctOption

            ExerciseType.WORD_BANK_BUILD -> {
                val assembled = state.selectedWordTokens.mapNotNull { exercise.wordBankTokens.getOrNull(it) }
                assembled == exercise.correctSequence
            }

            ExerciseType.MATCH_PAIRS -> state.matchedPairIds.size >= exercise.matchPairs.size
        }

        if (!isCorrect && !exercise.id.startsWith("WEAK_")) {
            assistPrefs.recordMissedExercise(exercise.id)
        }

        val nextHearts = if (isCorrect) state.sessionHearts else (state.sessionHearts - 1).coerceAtLeast(0)
        _activeQuiz.value = state.copy(
            answeredCorrectly = isCorrect,
            correctCount = state.correctCount + if (isCorrect) 1 else 0,
            comboCount = if (isCorrect) state.comboCount + 1 else 0,
            sessionHearts = nextHearts,
            outOfHearts = nextHearts == 0
        )
    }

    fun advanceQuizStep() {
        val state = _activeQuiz.value ?: return
        if (state.outOfHearts) {
            persistHeartsAfterFailure(state.sessionHearts)
            _activeQuiz.value = null
            return
        }
        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.unit.exercises.size) {
            val total = state.unit.exercises.size.coerceAtLeast(1)
            val accuracy = ((state.correctCount * 100) / total).coerceIn(0, 100)
            val bonusXp = if (accuracy == 100) 10 else 0
            val xpEarned = state.unit.xpReward + bonusXp
            val gemsEarned = state.unit.gemsReward

            _activeQuiz.value = state.copy(
                isFinished = true,
                earnedXp = xpEarned,
                earnedGems = gemsEarned
            )

            viewModelScope.launch {
                val profile = currentProfileOrDefault()
                val isSmartReview = state.unit.id == "SMART_REVIEW"
                val unitRes = if (isSmartReview) {
                    if (accuracy >= 75) {
                        assistPrefs.markExercisesMastered(state.unit.exercises.map { it.id })
                    }
                    Result.success(Unit)
                } else {
                    val existingUnit = currentUnitProgressMap()[state.unit.id]
                    repository.recordUnitCompletion(
                        unitId = state.unit.id,
                        lessonId = state.unit.lessonId,
                        scorePercent = accuracy,
                        existing = existingUnit
                    )
                }
                val xpRes = repository.awardXpAndGems(
                    currentProfile = profile,
                    xpDelta = xpEarned,
                    gemsDelta = gemsEarned,
                    heartsRemaining = state.sessionHearts
                )
                if (unitRes.isFailure || xpRes.isFailure) {
                    _snackbarMessage.value = "Progres selesai, namun gagal sinkron ke awan."
                }
            }
        } else {
            _activeQuiz.value = state.copy(
                currentIndex = nextIndex,
                selectedOption = null,
                selectedWordTokens = emptyList(),
                matchedPairIds = emptySet(),
                selectedJpPairId = null,
                wrongPairFlashId = null,
                answeredCorrectly = null
            )
        }
    }

    private fun persistHeartsAfterFailure(heartsRemaining: Int) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            repository.awardXpAndGems(
                currentProfile = profile,
                xpDelta = 0,
                gemsDelta = 0,
                heartsRemaining = heartsRemaining
            )
        }
    }

    // --- FLASHCARD SRS & SPEED MATCH ---

    fun rateFlashcard(cardId: String, cardType: String, confidenceLevel: Int) {
        // confidenceLevel: 0 = Lupa (-1), 1 = Ragu (+0 / +1), 2 = Hafal (+1)
        val remembered = confidenceLevel >= 1
        val step = when (confidenceLevel) {
            0 -> -1
            1 -> 0
            else -> 1
        }
        val xpGain = when (confidenceLevel) {
            2 -> 5
            1 -> 3
            else -> 1
        }

        viewModelScope.launch {
            val existing = currentCardMasteryMap()[cardId]
            val reviewRes = repository.recordCardReview(
                cardId = cardId,
                cardType = cardType,
                remembered = remembered,
                confidenceStep = step,
                existing = existing
            )
            val profile = currentProfileOrDefault()
            repository.awardXpAndGems(
                currentProfile = profile,
                xpDelta = xpGain,
                gemsDelta = if (confidenceLevel == 2) 1 else 0
            )
            if (reviewRes.isFailure) {
                _snackbarMessage.value = "Gagal menyimpan status kartu."
            }
        }
    }

    fun recordSpeedMatchVictory(pairsMatched: Int, secondsLeft: Int) {
        val xpGain = (15 + (secondsLeft / 5)).coerceAtMost(35)
        val gemsGain = 8
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val res = repository.awardXpAndGems(
                currentProfile = profile,
                xpDelta = xpGain,
                gemsDelta = gemsGain
            )
            _snackbarMessage.value = if (res.isSuccess) {
                "Mode Kilat selesai! +$xpGain XP & +$gemsGain Koban ($pairsMatched pasang)"
            } else {
                "Selesai, tapi gagal menyimpan bonus XP."
            }
        }
    }

    // --- KAIWA PRONUNCIATION DRILL (AUDIO TRANSCRIPTION) ---

    fun selectPronunciationPhrase(phrase: IrodoriPhrase) {
        _pronunciationState.update {
            it.copy(
                selectedPhrase = phrase,
                result = null,
                errorMessage = null
            )
        }
    }

    fun setPronunciationRecording(recording: Boolean) {
        _pronunciationState.update { it.copy(isRecording = recording, errorMessage = null) }
    }

    fun setPronunciationError(message: String) {
        _pronunciationState.update { it.copy(isRecording = false, isAnalyzing = false, errorMessage = message) }
    }

    fun analyzePronunciationAudio(audioBytes: ByteArray) {
        val phrase = _pronunciationState.value.selectedPhrase
        viewModelScope.launch {
            _pronunciationState.update {
                it.copy(isRecording = false, isAnalyzing = true, errorMessage = null, result = null)
            }
            try {
                val eval = aiService.evaluatePronunciationAudio(phrase, audioBytes)
                _pronunciationState.update {
                    it.copy(isAnalyzing = false, result = eval, errorMessage = null)
                }

                val xpEarned = if (eval.score >= 80) 15 else 8
                val gemsEarned = if (eval.score >= 85) 5 else 2
                val profile = currentProfileOrDefault()
                repository.saveKaiwaLog(
                    scenarioId = phrase.id,
                    mode = "pronunciation",
                    score = eval.score,
                    xpEarned = xpEarned,
                    summary = "${phrase.japanese}: ${eval.praiseOrTipId}"
                )
                repository.awardXpAndGems(
                    currentProfile = profile,
                    xpDelta = xpEarned,
                    gemsDelta = gemsEarned
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Pronunciation analysis timed out", e)
                _pronunciationState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = "Waktu analisis habis. Pastikan internet lancar lalu coba rekam lagi."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Pronunciation analysis failed", e)
                _pronunciationState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = e.localizedMessage ?: "Gagal menganalisis audio. Coba lagi."
                    )
                }
            }
        }
    }

    // --- KAIWA AI SENSEI ROLEPLAY ---

    fun selectRoleplayScenario(scenario: KaiwaScenario) {
        _roleplayState.value = RoleplayUiState(
            selectedScenario = scenario,
            messages = listOf(initialSenseiMessage(scenario)),
            isRecording = false,
            isSending = false,
            errorMessage = null,
            turnsCompleted = 0
        )
    }

    fun setRoleplayRecording(recording: Boolean) {
        _roleplayState.update { it.copy(isRecording = recording, errorMessage = null) }
    }

    fun setRoleplayError(message: String) {
        _roleplayState.update { it.copy(isRecording = false, isSending = false, errorMessage = message) }
    }

    fun sendRoleplayText(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        executeRoleplayTurn(userText = clean, audioBytes = null)
    }

    fun sendRoleplayAudio(audioBytes: ByteArray) {
        executeRoleplayTurn(userText = null, audioBytes = audioBytes)
    }

    private fun executeRoleplayTurn(userText: String?, audioBytes: ByteArray?) {
        val current = _roleplayState.value
        if (current.isSending) return
        val scenario = current.selectedScenario

        val historySummary = current.messages.takeLast(6).joinToString("\n") { msg ->
            val speaker = if (msg.fromSensei) "Sensei" else "Siswa"
            "$speaker: ${msg.japanese}"
        }

        viewModelScope.launch {
            _roleplayState.update { it.copy(isRecording = false, isSending = true, errorMessage = null) }
            try {
                val reply = aiService.sendRoleplayTurn(
                    scenario = scenario,
                    conversationSummary = historySummary,
                    userText = userText,
                    audioBytes = audioBytes
                )
                val nowId = System.currentTimeMillis()
                val userMsg = RoleplayMessage(
                    id = "u_$nowId",
                    fromSensei = false,
                    japanese = reply.userTranscriptJp
                )
                val senseiMsg = RoleplayMessage(
                    id = "s_${nowId + 1}",
                    fromSensei = true,
                    japanese = reply.senseiJapanese,
                    furigana = reply.senseiFurigana,
                    romaji = reply.senseiRomaji,
                    indonesian = reply.senseiIndonesian,
                    feedbackId = reply.feedbackId,
                    score = reply.score
                )
                val nextTurns = current.turnsCompleted + 1
                _roleplayState.update { state ->
                    state.copy(
                        messages = state.messages + userMsg + senseiMsg,
                        isSending = false,
                        turnsCompleted = nextTurns,
                        errorMessage = null
                    )
                }

                val xpEarned = 10
                val profile = currentProfileOrDefault()
                repository.saveKaiwaLog(
                    scenarioId = scenario.id,
                    mode = "roleplay",
                    score = reply.score,
                    xpEarned = xpEarned,
                    summary = reply.feedbackId
                )
                repository.awardXpAndGems(
                    currentProfile = profile,
                    xpDelta = xpEarned,
                    gemsDelta = 3
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Roleplay timed out", e)
                _roleplayState.update {
                    it.copy(
                        isSending = false,
                        errorMessage = "Kitsune Sensei terlalu lama merespons. Coba kirim ulang."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Roleplay turn failed", e)
                _roleplayState.update {
                    it.copy(
                        isSending = false,
                        errorMessage = e.localizedMessage ?: "Gagal menghubungi Kitsune Sensei."
                    )
                }
            }
        }
    }

    // --- PROFILE & SETTINGS ---

    fun updatePreferences(showFurigana: Boolean, showRomaji: Boolean, dailyGoalXp: Int) {
        viewModelScope.launch {
            val res = repository.updatePreferences(showFurigana, showRomaji, dailyGoalXp)
            if (res.isFailure) {
                _snackbarMessage.value = "Gagal menyimpan pengaturan."
            }
        }
    }

    fun refillHearts() {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            if (profile.hearts >= 5) {
                _snackbarMessage.value = "Hati kamu sudah penuh (5/5)!"
                return@launch
            }
            val res = repository.refillHeartsWithGems(profile, cost = 20)
            _snackbarMessage.value = res.fold(
                onSuccess = { "Hati terisi penuh 5/5! Semangat belajar lagi!" },
                onFailure = { it.localizedMessage ?: "Koban tidak cukup (butuh 20 Koban)." }
            )
        }
    }

    // --- KOTOBA HARIAN, WRITING CANVAS, SHADOWING & REMINDER / AUDIO SETTINGS ---

    fun claimDailyKotobaBonus(kotobaLabel: String) {
        if (!assistPrefs.markKotobaClaimedToday()) {
            _snackbarMessage.value = "Kotoba hari ini sudah kamu klaim!"
            return
        }
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            repository.awardXpAndGems(
                currentProfile = profile,
                xpDelta = 5,
                gemsDelta = 2
            )
            _snackbarMessage.value = "Kotoba 「$kotobaLabel」 dipelajari! +5 XP & +2 Koban"
        }
    }

    fun recordWritingPracticeSuccess(charLabel: String, score: Int) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            repository.awardXpAndGems(
                currentProfile = profile,
                xpDelta = 10,
                gemsDelta = 2
            )
            _snackbarMessage.value = "Goresan 「$charLabel」 ($score%) mantap! +10 XP & +2 Koban"
        }
    }

    fun recordShadowingCompletion(trackTitle: String) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            repository.awardXpAndGems(
                currentProfile = profile,
                xpDelta = 15,
                gemsDelta = 5
            )
            _snackbarMessage.value = "Shadowing $trackTitle selesai! +15 XP & +5 Koban"
        }
    }

    fun updateReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        assistPrefs.saveReminderSettings(enabled, hour, minute)
    }

    fun updateNativeAudioBaseUrl(url: String) {
        assistPrefs.saveNativeAudioBaseUrl(url)
        _snackbarMessage.value = if (url.isBlank()) {
            "Sumber audio dikembalikan ke TTS Jepang bawaan."
        } else {
            "URL audio native Irodori disimpan! Audio otomatis di-cache saat diputar."
        }
    }
}
