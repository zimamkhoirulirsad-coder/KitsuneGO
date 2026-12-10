package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.anki.AnkiDeckCatalog
import com.example.data.anki.AnkiGrade
import com.example.data.anki.AnkiSrsEngine
import com.example.data.anki.AnkiStorage
import com.example.data.anki.CardSrsProgress
import com.example.data.anki.DeckAccent
import com.example.data.anki.DeckCategory
import com.example.data.anki.DeckDueCounts
import com.example.data.anki.FlashcardDeck
import com.example.data.anki.FlashcardItem
import com.example.data.firebase.CardMastery
import com.example.data.firebase.KitsuneProgressStore
import com.example.data.firebase.UserProfile
import com.example.data.local.LearningAssistPreferences
import com.example.data.local.ReminderSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

sealed interface AnkiUiState {
    data object Loading : AnkiUiState
    data class Success(val data: AnkiDashboardData) : AnkiUiState
    data class Error(val message: String) : AnkiUiState
}

data class AnkiDashboardData(
    val profile: UserProfile,
    val decks: List<FlashcardDeck>,
    val allCards: List<FlashcardItem>,
    val cardsByDeck: Map<String, List<FlashcardItem>>,
    val srsProgress: Map<String, CardSrsProgress>,
    val deckCounts: Map<String, DeckDueCounts>,
    val dailyReviewHistory: Map<String, Int>,
    val todayReviewedCount: Int,
    val dailyCardGoal: Int,
    val totalDueToday: Int,
    val cloudMastery: Map<String, CardMastery>
)

data class UndoReviewEntry(
    val card: FlashcardItem,
    val previousProgress: CardSrsProgress?,
    val previousQueue: List<FlashcardItem>,
    val wasRemembered: Boolean,
    val wasAgain: Boolean,
    val xpDelta: Int
)

data class ActiveStudySession(
    val deck: FlashcardDeck,
    val queue: List<FlashcardItem>,
    val isRevealed: Boolean = false,
    val reverseMode: Boolean = false,
    val cramMode: Boolean = false,
    val reviewedCount: Int = 0,
    val rememberedCount: Int = 0,
    val againCount: Int = 0,
    val xpEarned: Int = 0,
    val undoHistory: List<UndoReviewEntry> = emptyList()
) {
    val currentCard: FlashcardItem? get() = queue.firstOrNull()
    val isFinished: Boolean get() = queue.isEmpty()
    val canUndo: Boolean get() = undoHistory.isNotEmpty()
}

class AnkiViewModel(
    private val repository: KitsuneProgressStore,
    private val ankiStorage: AnkiStorage,
    private val assistPrefs: LearningAssistPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow<AnkiUiState>(AnkiUiState.Loading)
    val uiState: StateFlow<AnkiUiState> = _uiState.asStateFlow()

    private val _activeSession = MutableStateFlow<ActiveStudySession?>(null)
    val activeSession: StateFlow<ActiveStudySession?> = _activeSession.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val reminderSettings: StateFlow<ReminderSettings> = assistPrefs.reminderSettings

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            _uiState.value = AnkiUiState.Loading
            val initResult = repository.ensureUserProfileInitialized()
            if (initResult.isFailure) {
                _uiState.value = AnkiUiState.Error(
                    initResult.exceptionOrNull()?.localizedMessage
                        ?: "Gagal menyiapkan profil KitsuneGo."
                )
                return@launch
            }

            val cloudFlow = combine(
                repository.observeUserProfile(),
                repository.observeCardMastery()
            ) { profile, mastery ->
                Pair(profile ?: initResult.getOrThrow(), mastery.associateBy { it.cardId })
            }

            val localFlow = combine(
                ankiStorage.customDecks,
                ankiStorage.customCards,
                ankiStorage.srsProgress,
                ankiStorage.dailyReviewHistory,
                ankiStorage.dailyCardGoal
            ) { customDecks, customCards, srs, history, dailyGoal ->
                LocalAnkiBundle(customDecks, customCards, srs, history, dailyGoal)
            }

            combine(cloudFlow, localFlow) { (profile, cloudMastery), local ->
                val allDecks = local.customDecks + AnkiDeckCatalog.builtInDecks
                val allCards = local.customCards + AnkiDeckCatalog.builtInCards
                val cardsByDeck = allCards.groupBy { it.deckId }
                val now = System.currentTimeMillis()
                val deckCounts = allDecks.associate { deck ->
                    val cards = cardsByDeck[deck.id].orEmpty()
                    deck.id to AnkiSrsEngine.computeDeckCounts(cards, local.srs, now)
                }
                val todayCount = local.history[ankiStorage.todayKey()] ?: 0
                val totalDue = deckCounts.values.sumOf { it.learningCount + it.reviewCount } +
                    deckCounts.values.sumOf { it.newCount.coerceAtMost(10) }

                AnkiDashboardData(
                    profile = profile,
                    decks = allDecks,
                    allCards = allCards,
                    cardsByDeck = cardsByDeck,
                    srsProgress = local.srs,
                    deckCounts = deckCounts,
                    dailyReviewHistory = local.history,
                    todayReviewedCount = todayCount,
                    dailyCardGoal = local.dailyGoal,
                    totalDueToday = totalDue.coerceAtMost(allCards.size),
                    cloudMastery = cloudMastery
                )
            }
                .catch { e ->
                    _uiState.value = AnkiUiState.Error(
                        e.localizedMessage ?: "Gagal menyinkronkan data flashcard."
                    )
                }
                .collect { dashboard ->
                    _uiState.value = AnkiUiState.Success(dashboard)
                }
        }
    }

    private data class LocalAnkiBundle(
        val customDecks: List<FlashcardDeck>,
        val customCards: List<FlashcardItem>,
        val srs: Map<String, CardSrsProgress>,
        val history: Map<String, Int>,
        val dailyGoal: Int
    )

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    private fun currentDashboard(): AnkiDashboardData? =
        (_uiState.value as? AnkiUiState.Success)?.data

    // --- Study Session Controls ---

    fun startDeckStudy(deckId: String, cramMode: Boolean = false) {
        val data = currentDashboard() ?: return
        val deck = data.decks.firstOrNull { it.id == deckId } ?: return
        val cards = data.cardsByDeck[deckId].orEmpty()
        if (cards.isEmpty()) {
            _snackbarMessage.value = "Deck \"${deck.title}\" masih kosong. Tambahkan kartu dulu ya!"
            return
        }
        val queue = AnkiSrsEngine.buildStudyQueue(
            cards = cards,
            progressMap = data.srsProgress,
            maxNewPerSession = 20,
            cramMode = cramMode
        ).ifEmpty {
            AnkiSrsEngine.buildStudyQueue(cards, data.srsProgress, cramMode = true)
        }
        _activeSession.value = ActiveStudySession(
            deck = deck,
            queue = queue,
            cramMode = cramMode
        )
    }

    fun startDailyReviewAll() {
        val data = currentDashboard() ?: return
        val queue = AnkiSrsEngine.buildStudyQueue(
            cards = data.allCards,
            progressMap = data.srsProgress,
            maxNewPerSession = 15,
            cramMode = false
        ).ifEmpty {
            data.allCards.shuffled().take(20)
        }
        val virtualDeck = FlashcardDeck(
            id = "daily_review_all",
            title = "Ulasan Harian Campuran",
            subtitle = "Semua kartu jatuh tempo dari seluruh deck",
            category = DeckCategory.KOTOBA,
            levelBadge = "SRS",
            accent = DeckAccent.TORII
        )
        _activeSession.value = ActiveStudySession(
            deck = virtualDeck,
            queue = queue
        )
    }

    fun revealCurrentCard() {
        _activeSession.value = _activeSession.value?.copy(isRevealed = true)
    }

    fun toggleSessionReverseMode() {
        _activeSession.value = _activeSession.value?.let {
            it.copy(reverseMode = !it.reverseMode, isRevealed = false)
        }
    }

    fun gradeCurrentCard(grade: AnkiGrade) {
        val session = _activeSession.value ?: return
        val card = session.currentCard ?: return
        val data = currentDashboard() ?: return

        val prevProgress = ankiStorage.srsProgress.value[card.id]
        val nextProgress = AnkiSrsEngine.scheduleNext(prevProgress, card.id, grade)
        ankiStorage.saveCardProgress(nextProgress)
        ankiStorage.incrementTodayReviewCount(1)

        val remaining = session.queue.drop(1).toMutableList()
        if (grade == AnkiGrade.AGAIN) {
            // Re-queue card shortly ahead (2-3 cards later) just like Anki's 1-minute learning step
            val insertAt = remaining.size.coerceAtMost(2)
            remaining.add(insertAt, card)
        }

        val xpDelta = when (grade) {
            AnkiGrade.AGAIN -> 2
            AnkiGrade.HARD -> 4
            AnkiGrade.GOOD -> 6
            AnkiGrade.EASY -> 8
        }

        val undoEntry = UndoReviewEntry(
            card = card,
            previousProgress = prevProgress,
            previousQueue = session.queue,
            wasRemembered = grade.remembered,
            wasAgain = grade == AnkiGrade.AGAIN,
            xpDelta = xpDelta
        )

        _activeSession.value = session.copy(
            queue = remaining,
            isRevealed = false,
            reviewedCount = session.reviewedCount + 1,
            rememberedCount = session.rememberedCount + if (grade.remembered) 1 else 0,
            againCount = session.againCount + if (grade == AnkiGrade.AGAIN) 1 else 0,
            xpEarned = session.xpEarned + xpDelta,
            undoHistory = (session.undoHistory + undoEntry).takeLast(15)
        )

        // Sync mastery + XP to Firestore / GuestLocalRepository
        viewModelScope.launch {
            val cloudType = if (card.category == DeckCategory.KANJI) "kanji" else "kotoba"
            val sanitizedId = card.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
            repository.recordCardReview(
                cardId = sanitizedId,
                cardType = cloudType,
                remembered = grade.remembered,
                confidenceStep = grade.firestoreConfidenceStep,
                existing = data.cloudMastery[sanitizedId]
            )
            repository.awardXpAndGems(
                currentProfile = data.profile,
                xpDelta = xpDelta,
                gemsDelta = if (grade.remembered) 1 else 0
            )
        }
    }

    fun undoLastGrade() {
        val session = _activeSession.value ?: return
        val last = session.undoHistory.lastOrNull() ?: return

        ankiStorage.restoreCardProgress(last.card.id, last.previousProgress)
        ankiStorage.incrementTodayReviewCount(-1)

        _activeSession.value = session.copy(
            queue = last.previousQueue,
            isRevealed = false,
            reviewedCount = (session.reviewedCount - 1).coerceAtLeast(0),
            rememberedCount = (session.rememberedCount - if (last.wasRemembered) 1 else 0).coerceAtLeast(0),
            againCount = (session.againCount - if (last.wasAgain) 1 else 0).coerceAtLeast(0),
            xpEarned = (session.xpEarned - last.xpDelta).coerceAtLeast(0),
            undoHistory = session.undoHistory.dropLast(1)
        )
    }

    fun closeStudySession() {
        _activeSession.value = null
    }

    // --- Custom Decks & Cards CRUD ---

    fun createCustomDeck(
        title: String,
        subtitle: String,
        category: DeckCategory,
        accent: DeckAccent
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val deck = FlashcardDeck(
            id = "custom_deck_${System.currentTimeMillis()}",
            title = cleanTitle,
            subtitle = subtitle.trim().ifEmpty { "Deck hafalan pribadi" },
            category = category,
            levelBadge = "Custom",
            accent = accent,
            isCustom = true
        )
        ankiStorage.addOrUpdateCustomDeck(deck)
        _snackbarMessage.value = "Deck \"$cleanTitle\" berhasil dibuat!"
    }

    fun deleteCustomDeck(deckId: String) {
        ankiStorage.deleteCustomDeck(deckId)
        _snackbarMessage.value = "Deck berhasil dihapus."
    }

    fun saveCustomCard(
        existingId: String?,
        deckId: String,
        category: DeckCategory,
        front: String,
        reading: String,
        romaji: String,
        meaningId: String,
        onyomi: String = "",
        kunyomi: String = "",
        exampleJp: String = "",
        exampleId: String = "",
        noteId: String = ""
    ) {
        val cleanFront = front.trim()
        val cleanMeaning = meaningId.trim()
        if (cleanFront.isEmpty() || cleanMeaning.isEmpty()) return

        val card = FlashcardItem(
            id = existingId ?: "custom_card_${System.currentTimeMillis()}",
            deckId = deckId,
            category = category,
            front = cleanFront,
            reading = reading.trim(),
            romaji = romaji.trim(),
            meaningId = cleanMeaning,
            onyomi = onyomi.trim(),
            kunyomi = kunyomi.trim(),
            exampleJp = exampleJp.trim(),
            exampleId = exampleId.trim(),
            noteId = noteId.trim(),
            tag = "Custom",
            isCustom = true
        )
        ankiStorage.addOrUpdateCustomCard(card)
        _snackbarMessage.value = if (existingId == null) {
            "Kartu \"$cleanFront\" ditambahkan!"
        } else {
            "Kartu \"$cleanFront\" diperbarui!"
        }
    }

    fun deleteCustomCard(cardId: String) {
        ankiStorage.deleteCustomCard(cardId)
        _snackbarMessage.value = "Kartu dihapus."
    }

    fun resetCardSrs(cardId: String) {
        ankiStorage.resetCardProgress(cardId)
        _snackbarMessage.value = "Progres SRS kartu direset ke Baru."
    }

    fun resetDeckSrs(deckId: String) {
        val data = currentDashboard() ?: return
        val ids = data.cardsByDeck[deckId].orEmpty().map { it.id }
        ankiStorage.resetDeckProgress(ids)
        _snackbarMessage.value = "Progres SRS seluruh deck berhasil direset."
    }

    // --- Practice Rewards & Preferences ---

    fun recordPracticeXp(xp: Int, gems: Int, message: String) {
        val data = currentDashboard() ?: return
        ankiStorage.incrementTodayReviewCount(3)
        viewModelScope.launch {
            repository.awardXpAndGems(
                currentProfile = data.profile,
                xpDelta = xp,
                gemsDelta = gems
            )
            _snackbarMessage.value = message
        }
    }

    fun updatePreferences(showFurigana: Boolean, showRomaji: Boolean, dailyCardGoal: Int) {
        ankiStorage.setDailyCardGoal(dailyCardGoal)
        viewModelScope.launch {
            repository.updatePreferences(
                showFurigana = showFurigana,
                showRomaji = showRomaji,
                dailyGoalXp = (dailyCardGoal * 5).coerceIn(20, 500)
            )
            _snackbarMessage.value = "Pengaturan hafalan disimpan."
        }
    }

    fun updateReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        assistPrefs.saveReminderSettings(enabled, hour, minute)
    }
}
