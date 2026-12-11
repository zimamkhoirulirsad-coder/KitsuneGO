package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.anki.AnkiDeckCatalog
import com.example.data.anki.AnkiGrade
import com.example.data.anki.AnkiSrsEngine
import com.example.data.anki.AnkiStorage
import com.example.data.anki.CardSrsProgress
import com.example.data.anki.CardSrsState
import com.example.data.anki.DeckAccent
import com.example.data.anki.DeckCategory
import com.example.data.anki.DeckDueCounts
import com.example.data.anki.FlashcardDeck
import com.example.data.anki.FlashcardItem
import com.example.data.firebase.CardMastery
import com.example.data.firebase.CloudCustomCard
import com.example.data.firebase.CloudCustomDeck
import com.example.data.firebase.CloudDailyActivity
import com.example.data.firebase.KitsuneProgressStore
import com.example.data.firebase.UserProfile
import com.example.data.local.LearningAssistPreferences
import com.example.data.local.ReminderSettings
import com.example.data.local.UserOnboardingProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Immutable
sealed interface AnkiUiState {
    data object Loading : AnkiUiState
    data class Success(val data: AnkiDashboardData) : AnkiUiState
    data class Error(val message: String) : AnkiUiState
}

@Immutable
data class AnkiDashboardData(
    val profile: UserProfile,
    val onboardingProfile: UserOnboardingProfile,
    val cloudProfileLoaded: Boolean,
    val decks: List<FlashcardDeck>,
    val allCards: List<FlashcardItem>,
    val cardsByDeck: Map<String, List<FlashcardItem>>,
    val srsProgress: Map<String, CardSrsProgress>,
    val deckCounts: Map<String, DeckDueCounts>,
    val categoryDeckCounts: Map<DeckCategory, Int>,
    val dailyReviewHistory: Map<String, Int>,
    val todayReviewedCount: Int,
    val dailyCardGoal: Int,
    val totalDueToday: Int,
    val totalNewDue: Int,
    val totalLearningDue: Int,
    val totalReviewDue: Int,
    val totalMasteredCards: Int,
    val statsNewCount: Int,
    val statsLearningCount: Int,
    val statsReviewCount: Int,
    val statsMasteredCount: Int,
    val totalLifetimeReviews: Int,
    val retentionPercent: Int,
    val cloudMastery: Map<String, CardMastery>,
    val cloudDailyDates: Set<String>
)

@Immutable
data class UndoReviewEntry(
    val card: FlashcardItem,
    val previousProgress: CardSrsProgress?,
    val previousQueue: List<FlashcardItem>,
    val wasRemembered: Boolean,
    val wasAgain: Boolean,
    val xpDelta: Int
)

@Immutable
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

    private var bootstrapJob: Job? = null

    init {
        bootstrap()
    }

    fun retryBootstrap() {
        bootstrap()
    }

    private fun sanitizeCardId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "card_0" }

    private fun cardTypeFor(category: DeckCategory): String = when (category) {
        DeckCategory.KANJI -> "kanji"
        DeckCategory.KANA -> "kana"
        DeckCategory.BUNPOU -> "bunpou"
        DeckCategory.IRODORI -> "irodori"
        DeckCategory.CUSTOM -> "custom"
        DeckCategory.KOTOBA -> "kotoba"
    }

    private fun buildFallbackProfile(): UserProfile {
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val uid = currentUser?.uid ?: "unauthenticated"
        val displayName = currentUser?.displayName?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: "Pelajar Kitsune"
        val email = currentUser?.email?.trim().orEmpty()
        return UserProfile(
            id = uid,
            userId = uid,
            displayName = displayName.take(80),
            email = email.take(128),
            xp = 0,
            gems = 50,
            hearts = 5,
            streakCount = 1,
            todayXp = 0,
            dailyGoalXp = 100,
            lastStudyDate = ankiStorage.todayKey(),
            showFurigana = true,
            showRomaji = true,
            onboardingCompleted = false,
            dailyCardGoal = 20
        )
    }

    private fun bootstrap() {
        bootstrapJob?.cancel()
        bootstrapJob = viewModelScope.launch {
            _uiState.value = AnkiUiState.Loading

            val fallbackProfile = buildFallbackProfile()
            val initResult = withTimeoutOrNull(8_000L) {
                repository.ensureUserProfileInitialized()
            }
            val loadedProfile = initResult?.getOrNull()
            val initializedProfileFlow = MutableStateFlow(loadedProfile ?: fallbackProfile)
            val cloudReadyFlow = MutableStateFlow(loadedProfile != null)

            if (loadedProfile != null) {
                ankiStorage.setDailyCardGoal(loadedProfile.dailyCardGoal)
                if (loadedProfile.onboardingCompleted) {
                    val reminder = assistPrefs.reminderSettings.value
                    assistPrefs.saveOnboardingProfile(
                        loadedProfile.toOnboardingProfile(
                            wantsReminder = reminder.enabled,
                            reminderHour = reminder.hour,
                            reminderMinute = reminder.minute
                        )
                    )
                }
            } else {
                // Keep retrying cloud profile initialization gently if network was slow
                launch {
                    val retry = withTimeoutOrNull(12_000L) {
                        repository.ensureUserProfileInitialized()
                    }?.getOrNull()
                    if (retry != null) {
                        initializedProfileFlow.value = retry
                        cloudReadyFlow.value = true
                    } else {
                        cloudReadyFlow.value = true
                        _snackbarMessage.value =
                            "Sinkronisasi cloud tertunda — progres tetap otomatis dikirim saat online."
                    }
                }
            }

            val safeProfileFlow = repository.observeUserProfile()
                .onStart { emit(null) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(null)
                }

            val safeMasteryFlow = repository.observeCardMastery()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val safeCustomDecksFlow = repository.observeCustomDecks()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val safeCustomCardsFlow = repository.observeCustomCards()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val safeDailyActivityFlow = repository.observeDailyActivity()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val cloudProfileBundle = combine(
                initializedProfileFlow,
                safeProfileFlow,
                cloudReadyFlow
            ) { seedProfile, liveProfile, ready ->
                Triple(liveProfile ?: seedProfile, ready || liveProfile != null, liveProfile != null)
            }

            val cloudCollectionsBundle = combine(
                safeMasteryFlow,
                safeCustomDecksFlow,
                safeCustomCardsFlow,
                safeDailyActivityFlow
            ) { mastery, decks, cards, daily ->
                CloudCollectionsBundle(
                    masteryByCardId = mastery.associateBy { it.cardId.ifBlank { it.id } },
                    customDecks = decks,
                    customCards = cards,
                    dailyActivity = daily
                )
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

            combine(
                cloudProfileBundle,
                cloudCollectionsBundle,
                localFlow,
                assistPrefs.reminderSettings
            ) { (profile, cloudReady, _), cloud, local, reminder ->
                // Merge cloud + local custom decks (cloud is authoritative when present)
                val mergedCustomDecksMap = LinkedHashMap<String, FlashcardDeck>()
                cloud.customDecks.forEach { d ->
                    val converted = d.toFlashcardDeck()
                    mergedCustomDecksMap[converted.id] = converted
                }
                local.customDecks.forEach { d ->
                    if (d.id !in mergedCustomDecksMap) mergedCustomDecksMap[d.id] = d
                }

                // Merge cloud + local custom cards
                val mergedCustomCardsMap = LinkedHashMap<String, FlashcardItem>()
                cloud.customCards.forEach { c ->
                    val converted = c.toFlashcardItem()
                    mergedCustomCardsMap[converted.id] = converted
                }
                local.customCards.forEach { c ->
                    if (c.id !in mergedCustomCardsMap) mergedCustomCardsMap[c.id] = c
                }

                // Merge cloud + local SM-2 SRS progress (pick fresher timestamp or higher review count)
                val mergedSrs = HashMap<String, CardSrsProgress>(
                    local.srs.size + cloud.masteryByCardId.size
                )
                mergedSrs.putAll(local.srs)
                cloud.masteryByCardId.forEach { (cardId, cm) ->
                    val cloudProg = cm.toCardSrsProgress()
                    val localProg = mergedSrs[cardId]
                    if (localProg == null ||
                        cloudProg.lastReviewedAtMillis >= localProg.lastReviewedAtMillis ||
                        cloudProg.totalReviews > localProg.totalReviews
                    ) {
                        mergedSrs[cardId] = cloudProg
                    }
                }

                // Merge cloud + local daily review heatmap counts
                val mergedHistory = LinkedHashMap<String, Int>(local.history)
                val cloudDailyDates = HashSet<String>(cloud.dailyActivity.size)
                cloud.dailyActivity.forEach { act ->
                    val key = act.dateKey.ifBlank { act.id }
                    if (key.isNotBlank()) {
                        cloudDailyDates.add(key)
                        val existingCount = mergedHistory[key] ?: 0
                        mergedHistory[key] = maxOf(existingCount, act.reviewCount)
                    }
                }

                val allDecks = mergedCustomDecksMap.values.toList() + AnkiDeckCatalog.builtInDecks
                val allCards = mergedCustomCardsMap.values.toList() + AnkiDeckCatalog.builtInCards
                val cardsByDeck = allCards.groupBy { it.deckId }
                val now = System.currentTimeMillis()
                val deckCounts = HashMap<String, DeckDueCounts>(allDecks.size)
                var totalNewDue = 0
                var totalLearningDue = 0
                var totalReviewDue = 0
                var totalMasteredCards = 0
                var cappedNewForDaily = 0

                allDecks.forEach { deck ->
                    val cards = cardsByDeck[deck.id].orEmpty()
                    val c = AnkiSrsEngine.computeDeckCounts(cards, mergedSrs, now)
                    deckCounts[deck.id] = c
                    totalNewDue += c.newCount
                    totalLearningDue += c.learningCount
                    totalReviewDue += c.reviewCount
                    totalMasteredCards += c.masteredCount
                    cappedNewForDaily += c.newCount.coerceAtMost(10)
                }

                val categoryDeckCounts = HashMap<DeckCategory, Int>(DeckCategory.entries.size)
                DeckCategory.entries.forEach { cat ->
                    categoryDeckCounts[cat] = if (cat == DeckCategory.CUSTOM) {
                        allDecks.count { it.isCustom }
                    } else {
                        allDecks.count { it.category == cat }
                    }
                }

                var statsNew = 0
                var statsLearning = 0
                var statsReview = 0
                var statsMastered = 0
                allCards.forEach { card ->
                    when (mergedSrs[card.id]?.state ?: CardSrsState.NEW) {
                        CardSrsState.NEW -> statsNew++
                        CardSrsState.LEARNING -> statsLearning++
                        CardSrsState.REVIEW -> statsReview++
                        CardSrsState.MASTERED -> statsMastered++
                    }
                }

                var totalLifetimeReviews = 0
                var totalCorrect = 0
                mergedSrs.values.forEach { p ->
                    totalLifetimeReviews += p.totalReviews
                    totalCorrect += p.correctReviews
                }
                val retentionPercent = if (totalLifetimeReviews > 0) {
                    (totalCorrect * 100) / totalLifetimeReviews
                } else 0

                val todayCount = mergedHistory[ankiStorage.todayKey()] ?: 0
                val totalDue = totalLearningDue + totalReviewDue + cappedNewForDaily
                val effectiveDailyGoal = profile.dailyCardGoal.coerceIn(5, 200)
                val onboarding = profile.toOnboardingProfile(
                    wantsReminder = reminder.enabled,
                    reminderHour = reminder.hour,
                    reminderMinute = reminder.minute
                )

                AnkiDashboardData(
                    profile = profile,
                    onboardingProfile = onboarding,
                    cloudProfileLoaded = cloudReady,
                    decks = allDecks,
                    allCards = allCards,
                    cardsByDeck = cardsByDeck,
                    srsProgress = mergedSrs,
                    deckCounts = deckCounts,
                    categoryDeckCounts = categoryDeckCounts,
                    dailyReviewHistory = mergedHistory,
                    todayReviewedCount = todayCount,
                    dailyCardGoal = effectiveDailyGoal,
                    totalDueToday = totalDue.coerceAtMost(allCards.size),
                    totalNewDue = totalNewDue,
                    totalLearningDue = totalLearningDue,
                    totalReviewDue = totalReviewDue,
                    totalMasteredCards = totalMasteredCards,
                    statsNewCount = statsNew,
                    statsLearningCount = statsLearning,
                    statsReviewCount = statsReview,
                    statsMasteredCount = statsMastered,
                    totalLifetimeReviews = totalLifetimeReviews,
                    retentionPercent = retentionPercent,
                    cloudMastery = cloud.masteryByCardId,
                    cloudDailyDates = cloudDailyDates
                )
            }
                .flowOn(Dispatchers.Default)
                .catch { e ->
                    if (e is CancellationException) throw e
                    _uiState.value = AnkiUiState.Error(
                        e.localizedMessage ?: "Gagal memuat data flashcard."
                    )
                }
                .collect { dashboard ->
                    _uiState.value = AnkiUiState.Success(dashboard)
                }
        }
    }

    private data class CloudCollectionsBundle(
        val masteryByCardId: Map<String, CardMastery>,
        val customDecks: List<CloudCustomDeck>,
        val customCards: List<CloudCustomCard>,
        val dailyActivity: List<CloudDailyActivity>
    )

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

    // --- Onboarding & Profile Persistence (100% Cloud Firestore) ---

    fun completeOnboardingProfile(profile: UserOnboardingProfile) {
        assistPrefs.saveOnboardingProfile(profile)
        ankiStorage.setDailyCardGoal(profile.dailyCardGoal)
        viewModelScope.launch {
            val result = repository.saveOnboardingProfile(
                displayName = profile.nickname,
                learningGoal = profile.goal.name,
                japaneseLevel = profile.level.name,
                focusCategories = profile.focusCategories.map { it.name },
                dailyCardGoal = profile.dailyCardGoal,
                recommendedDeckId = profile.recommendedDeckId,
                showFurigana = profile.preferFurigana,
                showRomaji = profile.preferRomaji
            )
            if (result.isSuccess) {
                _snackbarMessage.value = "Profil & rencana belajarmu tersimpan ke cloud!"
            } else {
                _snackbarMessage.value = "Profil disimpan lokal & akan tersinkron otomatis saat online."
            }
        }
    }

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

        val prevProgress = data.srsProgress[card.id]
        val nextProgress = AnkiSrsEngine.scheduleNext(prevProgress, card.id, grade)
        ankiStorage.saveCardProgress(nextProgress)
        ankiStorage.incrementTodayReviewCount(1)

        val todayKey = ankiStorage.todayKey()
        val nextTodayReviews = (data.todayReviewedCount + 1).coerceAtMost(10000)

        val remaining = session.queue.drop(1).toMutableList()
        if (grade == AnkiGrade.AGAIN) {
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

        // Sync full SM-2 SRS state, daily activity heatmap, and XP/streak to Firestore
        viewModelScope.launch {
            val sanitizedId = sanitizeCardId(card.id)
            repository.syncCardSrsProgress(
                cardId = sanitizedId,
                cardType = cardTypeFor(card.category),
                progress = nextProgress,
                existing = data.cloudMastery[sanitizedId]
            )
            repository.syncDailyActivity(
                dateKey = todayKey,
                reviewCount = nextTodayReviews,
                existsInCloud = todayKey in data.cloudDailyDates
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
        val data = currentDashboard()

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

        if (data != null) {
            viewModelScope.launch {
                val sanitizedId = sanitizeCardId(last.card.id)
                val prev = last.previousProgress
                if (prev == null) {
                    repository.deleteCardSrsProgress(sanitizedId)
                } else {
                    repository.syncCardSrsProgress(
                        cardId = sanitizedId,
                        cardType = cardTypeFor(last.card.category),
                        progress = prev,
                        existing = data.cloudMastery[sanitizedId]
                    )
                }
                val todayKey = ankiStorage.todayKey()
                val nextTodayReviews = (data.todayReviewedCount - 1).coerceAtLeast(0)
                repository.syncDailyActivity(
                    dateKey = todayKey,
                    reviewCount = nextTodayReviews,
                    existsInCloud = todayKey in data.cloudDailyDates
                )
            }
        }
    }

    fun closeStudySession() {
        _activeSession.value = null
    }

    // --- Custom Decks & Cards CRUD (Synced to Firestore) ---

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
            title = cleanTitle.take(80),
            subtitle = subtitle.trim().ifEmpty { "Deck hafalan pribadi" }.take(160),
            category = category,
            levelBadge = "Custom",
            accent = accent,
            isCustom = true
        )
        ankiStorage.addOrUpdateCustomDeck(deck)
        viewModelScope.launch {
            repository.saveCustomDeck(deck, isExisting = false)
        }
        _snackbarMessage.value = "Deck \"$cleanTitle\" berhasil dibuat & disinkronkan!"
    }

    fun deleteCustomDeck(deckId: String) {
        val data = currentDashboard()
        val childCards = data?.cardsByDeck?.get(deckId).orEmpty().filter { it.isCustom }
        ankiStorage.deleteCustomDeck(deckId)
        viewModelScope.launch {
            repository.deleteCustomDeck(deckId)
            childCards.forEach { card ->
                repository.deleteCustomCard(card.id)
                repository.deleteCardSrsProgress(sanitizeCardId(card.id))
            }
        }
        _snackbarMessage.value = "Deck berhasil dihapus dari cloud."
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

        val isExisting = existingId != null
        val card = FlashcardItem(
            id = existingId ?: "custom_card_${System.currentTimeMillis()}",
            deckId = deckId,
            category = category,
            front = cleanFront.take(160),
            reading = reading.trim().take(160),
            romaji = romaji.trim().take(160),
            meaningId = cleanMeaning.take(240),
            onyomi = onyomi.trim().take(120),
            kunyomi = kunyomi.trim().take(120),
            exampleJp = exampleJp.trim().take(300),
            exampleId = exampleId.trim().take(300),
            noteId = noteId.trim().take(400),
            tag = "Custom",
            isCustom = true
        )
        ankiStorage.addOrUpdateCustomCard(card)
        viewModelScope.launch {
            repository.saveCustomCard(card, isExisting = isExisting)
        }
        _snackbarMessage.value = if (!isExisting) {
            "Kartu \"$cleanFront\" ditambahkan ke cloud!"
        } else {
            "Kartu \"$cleanFront\" diperbarui di cloud!"
        }
    }

    fun deleteCustomCard(cardId: String) {
        ankiStorage.deleteCustomCard(cardId)
        viewModelScope.launch {
            repository.deleteCustomCard(cardId)
            repository.deleteCardSrsProgress(sanitizeCardId(cardId))
        }
        _snackbarMessage.value = "Kartu dihapus dari cloud."
    }

    fun resetCardSrs(cardId: String) {
        ankiStorage.resetCardProgress(cardId)
        viewModelScope.launch {
            repository.deleteCardSrsProgress(sanitizeCardId(cardId))
        }
        _snackbarMessage.value = "Progres SRS kartu direset ke Baru."
    }

    fun resetDeckSrs(deckId: String) {
        val data = currentDashboard() ?: return
        val ids = data.cardsByDeck[deckId].orEmpty().map { it.id }
        ankiStorage.resetDeckProgress(ids)
        viewModelScope.launch {
            ids.forEach { id ->
                val sanitized = sanitizeCardId(id)
                if (sanitized in data.cloudMastery) {
                    repository.deleteCardSrsProgress(sanitized)
                }
            }
        }
        _snackbarMessage.value = "Progres SRS seluruh deck berhasil direset."
    }

    // --- Practice Rewards & Preferences ---

    fun recordPracticeXp(xp: Int, gems: Int, message: String) {
        val data = currentDashboard() ?: return
        ankiStorage.incrementTodayReviewCount(3)
        val todayKey = ankiStorage.todayKey()
        val nextTodayReviews = (data.todayReviewedCount + 3).coerceAtMost(10000)
        viewModelScope.launch {
            repository.syncDailyActivity(
                dateKey = todayKey,
                reviewCount = nextTodayReviews,
                existsInCloud = todayKey in data.cloudDailyDates
            )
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
                dailyGoalXp = (dailyCardGoal * 5).coerceIn(10, 500),
                dailyCardGoal = dailyCardGoal
            )
            _snackbarMessage.value = "Pengaturan hafalan disimpan ke cloud."
        }
    }

    fun updateReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        assistPrefs.saveReminderSettings(enabled, hour, minute)
    }
}
