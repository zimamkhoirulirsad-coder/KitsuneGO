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
import com.example.data.ai.SenseiLearnerContext
import com.example.data.anki.StudyTrack
import com.example.data.firebase.CardMastery
import com.example.data.firebase.CloudAnnouncement
import com.example.data.firebase.CloudCustomCard
import com.example.data.firebase.CloudCustomDeck
import com.example.data.firebase.CloudDailyActivity
import com.example.data.firebase.CloudGlobalCard
import com.example.data.firebase.CloudGlobalDeck
import com.example.data.firebase.KaiwaLog
import com.example.data.firebase.KitsuneProgressStore
import com.example.data.firebase.LeaderboardEntry
import com.example.data.firebase.SenseiMemoryProfile
import com.example.data.firebase.TryoutLog
import com.example.data.firebase.UserProfile
import com.example.data.firebase.WeeklyQuestClaim
import com.example.data.local.LearningAssistPreferences
import com.example.data.local.ReminderSettings
import com.example.data.local.UserOnboardingProfile
import com.example.ui.components.CelebrationEvent
import com.example.ui.components.CelebrationType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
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
data class WeeklyQuestStatus(
    val id: String,
    val title: String,
    val description: String,
    val progress: Int,
    val target: Int,
    val rewardXp: Int,
    val rewardGems: Int,
    val isClaimed: Boolean
) {
    val isCompleted: Boolean get() = progress >= target
    val canClaim: Boolean get() = isCompleted && !isClaimed
    val ratio: Float get() = (progress.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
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
    val cloudDailyDates: Set<String>,
    val announcements: List<CloudAnnouncement> = emptyList(),
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val tryoutLogs: List<TryoutLog> = emptyList(),
    val kaiwaLogs: List<KaiwaLog> = emptyList(),
    val senseiMemory: SenseiMemoryProfile? = null,
    val weeklyQuests: List<WeeklyQuestStatus> = emptyList(),
    val currentWeekKey: String = "",
    val claimableQuestCount: Int = 0,
    val myLeaderboardRank: Int? = null
) {
    fun toSenseiLearnerContext(activeTrack: StudyTrack = StudyTrack.ALL): SenseiLearnerContext =
        SenseiLearnerContext.build(
            learnerName = onboardingProfile.nickname.ifBlank { profile.displayName },
            japaneseLevel = onboardingProfile.level,
            learningGoal = onboardingProfile.goal,
            activeTrack = activeTrack,
            allCards = allCards,
            srsProgress = srsProgress,
            retentionPercent = retentionPercent,
            totalMasteredCards = statsMasteredCount,
            streakCount = profile.streakCount,
            tryoutLogs = tryoutLogs,
            kaiwaLogs = kaiwaLogs,
            memory = senseiMemory
        )
}

@Immutable
data class UndoReviewEntry(
    val card: FlashcardItem,
    val previousProgress: CardSrsProgress?,
    val previousQueue: List<FlashcardItem>,
    val previousEasyCardIds: Set<String> = emptySet(),
    val previousSeenCardIds: Set<String> = emptySet(),
    val wasRemembered: Boolean,
    val wasAgain: Boolean,
    val xpDelta: Int,
    val wasBuried: Boolean = false
)

@Immutable
data class ActiveStudySession(
    val deck: FlashcardDeck,
    val queue: List<FlashcardItem>,
    val easyCardIds: Set<String> = emptySet(),
    val seenCardIds: Set<String> = emptySet(),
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
    val easyCount: Int get() = easyCardIds.size
    val remainingCount: Int get() = queue.size
    val totalInSession: Int get() = (easyCardIds.size + queue.size).coerceAtLeast(1)
    val masteryRatio: Float get() = (easyCount.toFloat() / totalInSession.toFloat()).coerceIn(0f, 1f)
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

    private val _dismissedAnnouncementIds = MutableStateFlow<Set<String>>(emptySet())
    val dismissedAnnouncementIds: StateFlow<Set<String>> = _dismissedAnnouncementIds.asStateFlow()

    private val _celebrationEvent = MutableStateFlow<CelebrationEvent?>(null)
    val celebrationEvent: StateFlow<CelebrationEvent?> = _celebrationEvent.asStateFlow()

    val reminderSettings: StateFlow<ReminderSettings> = assistPrefs.reminderSettings
    val cardFlags: StateFlow<Map<String, Int>> = ankiStorage.cardFlags
    val selectedTrackId: StateFlow<String?> = ankiStorage.selectedTrackId

    fun selectStudyTrack(track: StudyTrack) {
        ankiStorage.setSelectedTrackId(track.id)
    }

    private var bootstrapJob: Job? = null
    private var initialLeaderboardSynced = false
    private var celebratedStreakDateKey: String? = null
    private var lastRangeStudySpec: PracticeRangeStudySpec? = null

    private data class PracticeRangeStudySpec(
        val title: String,
        val subtitle: String,
        val levelBadge: String,
        val category: DeckCategory,
        val accent: DeckAccent,
        val cards: List<FlashcardItem>
    )

    fun dismissAnnouncement(announcementId: String) {
        _dismissedAnnouncementIds.value = _dismissedAnnouncementIds.value + announcementId
    }

    fun triggerCelebration(event: CelebrationEvent) {
        _celebrationEvent.value = event
    }

    fun consumeCelebration() {
        _celebrationEvent.value = null
    }

    private fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun checkAndCelebrateStreak(
        data: AnkiDashboardData,
        todayKey: String,
        nextTodayReviews: Int,
        rewardSuffix: String = ""
    ): Boolean {
        val prevLastDate = data.profile.lastStudyDate
        val hitDailyGoal = data.todayReviewedCount < data.dailyCardGoal &&
            nextTodayReviews >= data.dailyCardGoal
        val securedNewDayStreak = prevLastDate != todayKey && celebratedStreakDateKey != todayKey

        if (!securedNewDayStreak && !hitDailyGoal) return false

        val projectedStreak = when (prevLastDate) {
            todayKey -> data.profile.streakCount.coerceAtLeast(1)
            yesterdayKey() -> (data.profile.streakCount + 1).coerceAtMost(10000)
            else -> 1
        }
        if (securedNewDayStreak) {
            celebratedStreakDateKey = todayKey
        }
        val title = if (hitDailyGoal && !securedNewDayStreak) {
            "Target Harian Tercapai!"
        } else {
            "Streak $projectedStreak Hari Terjaga!"
        }
        val subtitle = buildString {
            if (hitDailyGoal) {
                append("${data.dailyCardGoal} kartu tuntas hari ini")
            } else {
                append("Api streak harianmu menyala hari ini")
            }
            if (rewardSuffix.isNotBlank()) {
                append(" • ")
                append(rewardSuffix)
            }
        }
        _celebrationEvent.value = CelebrationEvent(
            type = CelebrationType.STREAK_MAINTAINED,
            title = title,
            subtitle = subtitle,
            streakDays = projectedStreak
        )
        return true
    }

    private fun currentWeekKey(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    private fun last7DateKeys(): Set<String> {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val keys = LinkedHashSet<String>(7)
        repeat(7) { idx ->
            if (idx > 0) cal.add(Calendar.DAY_OF_YEAR, -1)
            keys.add(formatter.format(cal.time))
        }
        return keys
    }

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

            val safeAnnouncementsFlow = repository.observeActiveAnnouncements()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val safeGlobalDecksFlow = repository.observeGlobalDecks()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val safeGlobalCardsFlow = repository.observeGlobalCards()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val safeLeaderboardFlow = repository.observeLeaderboard()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val safeTryoutLogsFlow = repository.observeTryoutLogs()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val safeWeeklyClaimsFlow = repository.observeWeeklyQuestClaims()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val safeKaiwaLogsFlow = repository.observeKaiwaLogs()
                .onStart { emit(emptyList()) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }

            val safeSenseiMemoryFlow = repository.observeSenseiMemory()
                .onStart { emit(null) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(null)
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

            val examsAndSenseiBundle = combine(
                safeTryoutLogsFlow,
                safeWeeklyClaimsFlow,
                safeKaiwaLogsFlow,
                safeSenseiMemoryFlow
            ) { tryouts, claims, kaiwas, memory ->
                ExamsAndSenseiBundle(tryouts, claims, kaiwas, memory)
            }

            val globalAndSocialBundle = combine(
                safeAnnouncementsFlow,
                safeGlobalDecksFlow,
                safeGlobalCardsFlow,
                safeLeaderboardFlow,
                examsAndSenseiBundle
            ) { announcements, globalDecks, globalCards, leaderboard, extra ->
                GlobalAndSocialBundle(
                    announcements = announcements,
                    globalDecks = globalDecks,
                    globalCards = globalCards,
                    leaderboard = leaderboard,
                    tryoutLogs = extra.tryoutLogs,
                    weeklyClaims = extra.weeklyClaims,
                    kaiwaLogs = extra.kaiwaLogs,
                    senseiMemory = extra.senseiMemory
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
                globalAndSocialBundle,
                localFlow,
                assistPrefs.reminderSettings
            ) { (profile, cloudReady, _), cloud, social, local, reminder ->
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

                // Official admin-published global decks & cards
                val officialGlobalDecks = social.globalDecks.map { it.toFlashcardDeck() }
                val officialGlobalCards = social.globalCards.map { it.toFlashcardItem() }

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

                val allDecks = mergedCustomDecksMap.values.toList() +
                    officialGlobalDecks +
                    AnkiDeckCatalog.builtInDecks
                val dynamicCards = mergedCustomCardsMap.values.toList() + officialGlobalCards
                val allCards = if (dynamicCards.isEmpty()) {
                    AnkiDeckCatalog.builtInCards
                } else {
                    dynamicCards + AnkiDeckCatalog.builtInCards
                }
                val cardsByDeck = if (dynamicCards.isEmpty()) {
                    AnkiDeckCatalog.builtInCardsByDeck
                } else {
                    HashMap<String, List<FlashcardItem>>(
                        AnkiDeckCatalog.builtInCardsByDeck.size + dynamicCards.size
                    ).apply {
                        putAll(AnkiDeckCatalog.builtInCardsByDeck)
                        dynamicCards.groupBy { it.deckId }.forEach { (deckId, list) ->
                            val existing = this[deckId]
                            this[deckId] = if (existing == null) list else list + existing
                        }
                    }
                }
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

                // Compute live Weekly Quests for current ISO week
                val weekKey = currentWeekKey()
                val claimedThisWeek = social.weeklyClaims
                    .filter { it.weekKey == weekKey }
                    .map { it.questId }
                    .toSet()
                val last7Keys = last7DateKeys()
                val weeklyReviews = last7Keys.sumOf { mergedHistory[it] ?: 0 }
                val activeDaysLast7 = last7Keys.count { (mergedHistory[it] ?: 0) > 0 }
                val sevenDaysAgoMillis = now - 7L * 24L * 60L * 60L * 1000L
                val weeklyTryouts = social.tryoutLogs.count { log ->
                    val ts = log.createdAt?.toDate()?.time ?: now
                    ts >= sevenDaysAgoMillis
                }
                val masteredAndReview = statsMastered + statsReview

                val weeklyQuests = listOf(
                    WeeklyQuestStatus(
                        id = "quest_reviews_40",
                        title = "Pejuang Hafalan Mingguan",
                        description = "Ulas 40 kartu flashcard dalam 7 hari terakhir",
                        progress = weeklyReviews.coerceAtMost(40),
                        target = 40,
                        rewardXp = 60,
                        rewardGems = 25,
                        isClaimed = "quest_reviews_40" in claimedThisWeek
                    ),
                    WeeklyQuestStatus(
                        id = "quest_tryout_1",
                        title = "Uji Nyali Tryout JLPT/JFT",
                        description = "Selesaikan minimal 1 simulasi tryout berwaktu minggu ini",
                        progress = weeklyTryouts.coerceAtMost(1),
                        target = 1,
                        rewardXp = 90,
                        rewardGems = 40,
                        isClaimed = "quest_tryout_1" in claimedThisWeek
                    ),
                    WeeklyQuestStatus(
                        id = "quest_streak_3",
                        title = "Konsistensi 3 Hari Beruntun",
                        description = "Pertahankan streak belajar minimal 3 hari",
                        progress = profile.streakCount.coerceAtMost(3),
                        target = 3,
                        rewardXp = 50,
                        rewardGems = 20,
                        isClaimed = "quest_streak_3" in claimedThisWeek
                    ),
                    WeeklyQuestStatus(
                        id = "quest_active_days_4",
                        title = "Disiplin 4 Hari Aktif",
                        description = "Aktif belajar di 4 hari berbeda dalam 7 hari terakhir",
                        progress = activeDaysLast7.coerceAtMost(4),
                        target = 4,
                        rewardXp = 80,
                        rewardGems = 35,
                        isClaimed = "quest_active_days_4" in claimedThisWeek
                    ),
                    WeeklyQuestStatus(
                        id = "quest_mastery_10",
                        title = "Penakluk Kartu Master",
                        description = "Capai 10 kartu berstatus Review atau Mastered",
                        progress = masteredAndReview.coerceAtMost(10),
                        target = 10,
                        rewardXp = 70,
                        rewardGems = 30,
                        isClaimed = "quest_mastery_10" in claimedThisWeek
                    )
                )

                val uid = profile.userId.ifBlank { profile.id }
                val sortedByXp = social.leaderboard.sortedByDescending { it.xp }
                val myRank = sortedByXp.indexOfFirst { (it.userId.ifBlank { it.id }) == uid }
                    .takeIf { it >= 0 }
                    ?.plus(1)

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
                    cloudDailyDates = cloudDailyDates,
                    announcements = social.announcements,
                    leaderboard = sortedByXp,
                    tryoutLogs = social.tryoutLogs,
                    kaiwaLogs = social.kaiwaLogs,
                    senseiMemory = social.senseiMemory,
                    weeklyQuests = weeklyQuests,
                    currentWeekKey = weekKey,
                    claimableQuestCount = weeklyQuests.count { it.canClaim },
                    myLeaderboardRank = myRank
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
                    if (dashboard.cloudProfileLoaded && !initialLeaderboardSynced && dashboard.profile.userId != "unauthenticated") {
                        initialLeaderboardSynced = true
                        syncLeaderboardInBackground(dashboard, xpDelta = 0)
                    }
                }
        }
    }

    private fun syncLeaderboardInBackground(
        dashboard: AnkiDashboardData,
        xpDelta: Int = 0,
        profileOverride: UserProfile? = null
    ) {
        val baseProfile = profileOverride ?: dashboard.profile
        val uid = baseProfile.userId.ifBlank { baseProfile.id }
        if (uid.isBlank() || uid == "unauthenticated") return
        val existingEntry = dashboard.leaderboard.firstOrNull { (it.userId.ifBlank { it.id }) == uid }
        val updatedProfile = baseProfile.copy(
            xp = (baseProfile.xp + xpDelta).coerceAtLeast(0),
            todayXp = (baseProfile.todayXp + xpDelta).coerceAtLeast(0)
        )
        viewModelScope.launch {
            repository.upsertLeaderboardEntry(
                profile = updatedProfile,
                masteredCount = dashboard.statsMasteredCount,
                weeklyXpDelta = xpDelta,
                weekKey = currentWeekKey(),
                existingEntry = existingEntry
            )
        }
    }

    private data class CloudCollectionsBundle(
        val masteryByCardId: Map<String, CardMastery>,
        val customDecks: List<CloudCustomDeck>,
        val customCards: List<CloudCustomCard>,
        val dailyActivity: List<CloudDailyActivity>
    )

    private data class ExamsAndSenseiBundle(
        val tryoutLogs: List<TryoutLog>,
        val weeklyClaims: List<WeeklyQuestClaim>,
        val kaiwaLogs: List<KaiwaLog>,
        val senseiMemory: SenseiMemoryProfile?
    )

    private data class GlobalAndSocialBundle(
        val announcements: List<CloudAnnouncement>,
        val globalDecks: List<CloudGlobalDeck>,
        val globalCards: List<CloudGlobalCard>,
        val leaderboard: List<LeaderboardEntry>,
        val tryoutLogs: List<TryoutLog>,
        val weeklyClaims: List<WeeklyQuestClaim>,
        val kaiwaLogs: List<KaiwaLog>,
        val senseiMemory: SenseiMemoryProfile?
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
                currentDashboard()?.let { dash ->
                    syncLeaderboardInBackground(
                        dashboard = dash,
                        xpDelta = 0,
                        profileOverride = dash.profile.copy(
                            displayName = profile.nickname,
                            japaneseLevel = profile.level.name
                        )
                    )
                }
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
        val buriedIds = ankiStorage.currentBuriedIds()
        val queue = AnkiSrsEngine.buildStudyQueue(
            cards = cards,
            progressMap = data.srsProgress,
            maxNewPerSession = 20,
            cramMode = cramMode,
            buriedCardIds = if (cramMode) emptySet() else buriedIds
        ).ifEmpty {
            AnkiSrsEngine.buildStudyQueue(cards, data.srsProgress, cramMode = true)
        }
        _activeSession.value = ActiveStudySession(
            deck = deck,
            queue = queue,
            cramMode = cramMode
        )
    }

    fun startDailyReviewAll(track: StudyTrack? = null) {
        val data = currentDashboard() ?: return
        val activeTrack = track ?: StudyTrack.fromId(selectedTrackId.value) ?: StudyTrack.ALL
        val scopedDeckIds = if (activeTrack == StudyTrack.ALL) {
            null
        } else {
            data.decks.filter { activeTrack.matches(it) }.map { it.id }.toSet()
        }
        val poolCards = if (scopedDeckIds == null) {
            data.allCards
        } else {
            data.allCards.filter { it.deckId in scopedDeckIds }
        }
        if (poolCards.isEmpty()) {
            _snackbarMessage.value = "Belum ada kartu di materi ${activeTrack.shortTitle}."
            return
        }
        val buriedIds = ankiStorage.currentBuriedIds()
        val queue = AnkiSrsEngine.buildStudyQueue(
            cards = poolCards,
            progressMap = data.srsProgress,
            maxNewPerSession = 15,
            cramMode = false,
            buriedCardIds = buriedIds,
            shuffleOrder = true
        ).ifEmpty {
            AnkiSrsEngine.shuffleQueue(poolCards).take(20)
        }
        val virtualDeck = FlashcardDeck(
            id = "daily_review_all",
            title = if (activeTrack == StudyTrack.ALL) {
                "Ulasan Harian Campuran"
            } else {
                "Ulasan • ${activeTrack.shortTitle}"
            },
            subtitle = if (activeTrack == StudyTrack.ALL) {
                "Kartu acak jatuh tempo dari seluruh deck"
            } else {
                "Kartu acak jatuh tempo dari ${activeTrack.title}"
            },
            category = DeckCategory.KOTOBA,
            levelBadge = activeTrack.badge,
            accent = activeTrack.accent
        )
        _activeSession.value = ActiveStudySession(
            deck = virtualDeck,
            queue = queue
        )
    }

    fun startPracticeRangeStudy(
        title: String,
        subtitle: String,
        levelBadge: String,
        category: DeckCategory,
        accent: DeckAccent,
        cards: List<FlashcardItem>,
        cramMode: Boolean = true
    ) {
        val data = currentDashboard() ?: return
        if (cards.isEmpty()) {
            _snackbarMessage.value = "Belum ada kartu di rentang bab yang dipilih."
            return
        }
        lastRangeStudySpec = PracticeRangeStudySpec(
            title = title,
            subtitle = subtitle,
            levelBadge = levelBadge,
            category = category,
            accent = accent,
            cards = cards
        )
        val buriedIds = ankiStorage.currentBuriedIds()
        val queue = if (cramMode) {
            AnkiSrsEngine.shuffleQueue(cards)
        } else {
            AnkiSrsEngine.buildStudyQueue(
                cards = cards,
                progressMap = data.srsProgress,
                maxNewPerSession = 50,
                cramMode = false,
                buriedCardIds = buriedIds,
                shuffleOrder = true
            ).ifEmpty {
                AnkiSrsEngine.shuffleQueue(cards)
            }
        }
        val virtualDeck = FlashcardDeck(
            id = "practice_range_${category.name.lowercase()}",
            title = title,
            subtitle = subtitle,
            category = category,
            levelBadge = levelBadge,
            accent = accent
        )
        _activeSession.value = ActiveStudySession(
            deck = virtualDeck,
            queue = queue,
            cramMode = cramMode
        )
    }

    fun restartCurrentSessionCram() {
        val session = _activeSession.value ?: return
        when {
            session.deck.id == "daily_review_all" -> startDailyReviewAll()
            session.deck.id.startsWith("practice_range_") -> {
                val spec = lastRangeStudySpec
                if (spec != null) {
                    startPracticeRangeStudy(
                        title = spec.title,
                        subtitle = spec.subtitle,
                        levelBadge = spec.levelBadge,
                        category = spec.category,
                        accent = spec.accent,
                        cards = spec.cards,
                        cramMode = true
                    )
                } else {
                    closeStudySession()
                }
            }
            else -> startDeckStudy(session.deck.id, cramMode = true)
        }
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
        val nextSeenCardIds = session.seenCardIds + card.id
        val unseenCount = remaining.count { it.id !in nextSeenCardIds }
        // Mastery loop: card ONLY leaves the queue once graded EASY ("Mudah").
        // During the first pass, unseen cards stay ahead so every card gets a turn
        // before any card repeats.
        val insertAt = AnkiSrsEngine.requeueIndexUntilEasy(
            grade = grade,
            remainingSize = remaining.size,
            unseenCount = unseenCount
        )
        if (insertAt != null) {
            remaining.add(insertAt, card)
        }
        val nextEasyCardIds = if (grade == AnkiGrade.EASY) {
            session.easyCardIds + card.id
        } else {
            session.easyCardIds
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
            previousEasyCardIds = session.easyCardIds,
            previousSeenCardIds = session.seenCardIds,
            wasRemembered = grade.remembered,
            wasAgain = grade == AnkiGrade.AGAIN,
            xpDelta = xpDelta
        )

        val updatedSession = session.copy(
            queue = remaining,
            easyCardIds = nextEasyCardIds,
            seenCardIds = nextSeenCardIds,
            isRevealed = false,
            reviewedCount = session.reviewedCount + 1,
            rememberedCount = session.rememberedCount + if (grade.remembered) 1 else 0,
            againCount = session.againCount + if (grade == AnkiGrade.AGAIN) 1 else 0,
            xpEarned = session.xpEarned + xpDelta,
            undoHistory = (session.undoHistory + undoEntry).takeLast(15)
        )
        _activeSession.value = updatedSession

        val rewardHint = "+${updatedSession.xpEarned} XP"
        val celebratedStreak = checkAndCelebrateStreak(
            data = data,
            todayKey = todayKey,
            nextTodayReviews = nextTodayReviews,
            rewardSuffix = if (updatedSession.isFinished) rewardHint else "+$xpDelta XP"
        )
        if (!celebratedStreak && updatedSession.isFinished) {
            _celebrationEvent.value = CelebrationEvent(
                type = CelebrationType.SESSION_COMPLETE,
                title = "Semua Kartu Mudah!",
                subtitle = "${updatedSession.easyCount} kartu tuntas • ${updatedSession.reviewedCount} ulasan • +${updatedSession.xpEarned} XP"
            )
        }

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
            syncLeaderboardInBackground(data, xpDelta = xpDelta)
        }
    }

    fun buryCurrentCard() {
        val session = _activeSession.value ?: return
        val card = session.currentCard ?: return
        val data = currentDashboard() ?: return

        ankiStorage.buryCardToday(card.id)
        val undoEntry = UndoReviewEntry(
            card = card,
            previousProgress = data.srsProgress[card.id],
            previousQueue = session.queue,
            previousEasyCardIds = session.easyCardIds,
            previousSeenCardIds = session.seenCardIds,
            wasRemembered = false,
            wasAgain = false,
            xpDelta = 0,
            wasBuried = true
        )
        _activeSession.value = session.copy(
            queue = session.queue.drop(1),
            seenCardIds = session.seenCardIds + card.id,
            isRevealed = false,
            undoHistory = (session.undoHistory + undoEntry).takeLast(15)
        )
        _snackbarMessage.value = "Kartu ditunda sampai besok (Bury)."
    }

    fun resetCurrentCardProgress() {
        val session = _activeSession.value ?: return
        val card = session.currentCard ?: return
        ankiStorage.resetCardProgress(card.id)
        _activeSession.value = session.copy(isRevealed = false)
        viewModelScope.launch {
            repository.deleteCardSrsProgress(sanitizeCardId(card.id))
        }
        _snackbarMessage.value = "Progres kartu direset menjadi Baru."
    }

    fun cycleCardFlag(cardId: String) {
        val nextFlag = ankiStorage.cycleCardFlag(cardId)
        val label = when (nextFlag) {
            1 -> "Bendera Merah dipasang"
            2 -> "Bendera Oranye dipasang"
            3 -> "Bendera Hijau dipasang"
            4 -> "Bendera Biru dipasang"
            else -> "Bendera kartu dihapus"
        }
        _snackbarMessage.value = label
    }

    fun undoLastGrade() {
        val session = _activeSession.value ?: return
        val last = session.undoHistory.lastOrNull() ?: return
        val data = currentDashboard()

        if (last.wasBuried) {
            ankiStorage.unburyCardToday(last.card.id)
            _activeSession.value = session.copy(
                queue = last.previousQueue,
                seenCardIds = last.previousSeenCardIds,
                isRevealed = false,
                undoHistory = session.undoHistory.dropLast(1)
            )
            return
        }

        ankiStorage.restoreCardProgress(last.card.id, last.previousProgress)
        ankiStorage.incrementTodayReviewCount(-1)

        _activeSession.value = session.copy(
            queue = last.previousQueue,
            easyCardIds = last.previousEasyCardIds,
            seenCardIds = last.previousSeenCardIds,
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

        val rewardLabel = "+$xp XP • +$gems Koban"
        val celebratedStreak = checkAndCelebrateStreak(
            data = data,
            todayKey = todayKey,
            nextTodayReviews = nextTodayReviews,
            rewardSuffix = rewardLabel
        )
        if (!celebratedStreak) {
            val cleanTitle = message.substringBefore("!").trim().ifBlank { "Kuis Selesai" } + "!"
            _celebrationEvent.value = CelebrationEvent(
                type = CelebrationType.QUIZ_SUCCESS,
                title = cleanTitle,
                subtitle = rewardLabel
            )
        }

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
            syncLeaderboardInBackground(data, xpDelta = xp)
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

    fun updateFrontReadingPreferences(showFurigana: Boolean, showRomaji: Boolean) {
        val dailyCardGoal = (currentDashboard()?.dailyCardGoal ?: ankiStorage.dailyCardGoal.value).coerceIn(5, 200)
        viewModelScope.launch {
            repository.updatePreferences(
                showFurigana = showFurigana,
                showRomaji = showRomaji,
                dailyGoalXp = (dailyCardGoal * 5).coerceIn(10, 500),
                dailyCardGoal = dailyCardGoal
            )
        }
    }

    fun recordKaiwaSession(
        scenarioId: String,
        scenarioTitle: String,
        score: Int,
        turns: Int,
        summary: String,
        transcriptJson: String = "",
        senseiTakeaway: String = "",
        focusTopics: List<String> = emptyList(),
        weakPoints: List<String> = emptyList(),
        updatedMemory: SenseiMemoryProfile? = null,
        showCelebration: Boolean = true
    ) {
        val data = currentDashboard() ?: return
        val xp = (15 + turns * 5).coerceIn(15, 60)
        val gems = if (score >= 80) 8 else 5
        ankiStorage.incrementTodayReviewCount(turns.coerceAtLeast(1))
        val todayKey = ankiStorage.todayKey()
        val nextTodayReviews = (data.todayReviewedCount + turns.coerceAtLeast(1)).coerceAtMost(10000)
        if (showCelebration) {
            val celebratedStreak = checkAndCelebrateStreak(
                data = data,
                todayKey = todayKey,
                nextTodayReviews = nextTodayReviews,
                rewardSuffix = "+$xp XP • +$gems Koban"
            )
            if (!celebratedStreak) {
                _celebrationEvent.value = CelebrationEvent(
                    type = CelebrationType.QUIZ_SUCCESS,
                    title = "Sesi Kaiwa Sensei Selesai!",
                    subtitle = "Skor $score/100 • Transkrip & catatan Sensei tersimpan"
                )
            }
        }
        viewModelScope.launch {
            repository.saveKaiwaLog(
                scenarioId = scenarioId,
                mode = "voice_tektok",
                score = score.coerceIn(0, 100),
                xpEarned = xp,
                summary = summary,
                scenarioTitle = scenarioTitle,
                transcriptJson = transcriptJson,
                senseiTakeaway = senseiTakeaway,
                focusTopics = focusTopics,
                weakPoints = weakPoints,
                turnsCount = turns.coerceAtLeast(0)
            )
            if (updatedMemory != null) {
                repository.saveSenseiMemory(
                    memory = updatedMemory,
                    existsInCloud = data.senseiMemory != null
                )
            }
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
            syncLeaderboardInBackground(data, xpDelta = xp)
            _snackbarMessage.value = "Transkrip & memori Sensei tersimpan! (+$xp XP, +$gems Koban)"
        }
    }

    fun recordTryoutResult(
        examType: String,
        scorePercent: Int,
        correctCount: Int,
        totalQuestions: Int,
        passed: Boolean,
        durationSeconds: Int,
        vocabPercent: Int,
        grammarPercent: Int,
        listeningPercent: Int,
        weakestSection: String
    ) {
        val data = currentDashboard() ?: return
        val xpEarned = if (passed) 95 else (40 + (scorePercent / 2)).coerceIn(40, 80)
        val gemsEarned = if (passed) 30 else 12
        ankiStorage.incrementTodayReviewCount(totalQuestions.coerceAtMost(15))
        val todayKey = ankiStorage.todayKey()
        val nextTodayReviews = (data.todayReviewedCount + totalQuestions.coerceAtMost(15)).coerceAtMost(10000)
        val label = when (examType) {
            "JFT_BASIC" -> "JFT-Basic A2"
            "JLPT_N4" -> "JLPT N4"
            "JLPT_N3" -> "JLPT N3"
            else -> "JLPT N5"
        }

        val celebratedStreak = checkAndCelebrateStreak(
            data = data,
            todayKey = todayKey,
            nextTodayReviews = nextTodayReviews,
            rewardSuffix = "Tryout $label $scorePercent% • +$xpEarned XP"
        )
        if (!celebratedStreak) {
            _celebrationEvent.value = CelebrationEvent(
                type = if (passed) CelebrationType.TRYOUT_VICTORY else CelebrationType.QUIZ_SUCCESS,
                title = if (passed) "Tryout $label Lulus!" else "Tryout $label Selesai!",
                subtitle = "Nilai $scorePercent% ($correctCount/$totalQuestions) • +$xpEarned XP • +$gemsEarned Koban"
            )
        }

        viewModelScope.launch {
            repository.saveTryoutLog(
                examType = examType,
                scorePercent = scorePercent,
                correctCount = correctCount,
                totalQuestions = totalQuestions,
                passed = passed,
                durationSeconds = durationSeconds,
                xpEarned = xpEarned,
                vocabPercent = vocabPercent,
                grammarPercent = grammarPercent,
                listeningPercent = listeningPercent,
                weakestSection = weakestSection
            )
            repository.syncDailyActivity(
                dateKey = todayKey,
                reviewCount = nextTodayReviews,
                existsInCloud = todayKey in data.cloudDailyDates
            )
            repository.awardXpAndGems(
                currentProfile = data.profile,
                xpDelta = xpEarned,
                gemsDelta = gemsEarned
            )
            syncLeaderboardInBackground(data, xpDelta = xpEarned)
            _snackbarMessage.value = "Hasil Tryout $label tersimpan! (+$xpEarned XP, +$gemsEarned Koban)"
        }
    }

    fun claimWeeklyQuest(quest: WeeklyQuestStatus) {
        val data = currentDashboard() ?: return
        if (!quest.canClaim) return
        viewModelScope.launch {
            val res = repository.claimWeeklyQuest(
                weekKey = data.currentWeekKey.ifBlank { currentWeekKey() },
                questId = quest.id,
                rewardXp = quest.rewardXp,
                rewardGems = quest.rewardGems
            )
            if (res.isSuccess) {
                repository.awardXpAndGems(
                    currentProfile = data.profile,
                    xpDelta = quest.rewardXp,
                    gemsDelta = quest.rewardGems
                )
                syncLeaderboardInBackground(data, xpDelta = quest.rewardXp)
                _celebrationEvent.value = CelebrationEvent(
                    type = CelebrationType.QUEST_CLAIMED,
                    title = "Misi Mingguan Tuntas!",
                    subtitle = "${quest.title} • +${quest.rewardXp} XP • +${quest.rewardGems} Koban"
                )
                _snackbarMessage.value = "Hadiah \"${quest.title}\" diklaim! (+${quest.rewardXp} XP, +${quest.rewardGems} Koban)"
            } else {
                _snackbarMessage.value = "Gagal mengklaim misi mingguan. Coba lagi sebentar."
            }
        }
    }

    fun isCurrentUserAdmin(): Boolean = repository.isCurrentUserAdmin()

    fun updateReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        assistPrefs.saveReminderSettings(enabled, hour, minute)
    }
}
