package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.anki.AnkiStorage
import com.example.data.anki.FlashcardItem
import com.example.data.anki.StudyTrack
import com.example.data.audio.CelebrationSoundPlayer
import com.example.data.audio.LocalCelebrationSoundPlayer
import com.example.data.auth.signOutUser
import com.example.data.firebase.KitsuneRepository
import com.example.data.firebase.configureAppCheck
import com.example.data.local.AppThemeMode
import com.example.data.local.JapaneseLevel
import com.example.data.local.LearningAssistPreferences
import com.example.data.local.LocalGuestProgressStore
import com.example.data.local.UserOnboardingProfile
import com.example.data.notifications.StreakReminderScheduler
import com.example.data.yomitan.YomitanDictionaryRepository
import com.example.ui.components.AiSenseiBottomSheet
import com.example.ui.components.CelebrationEvent
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.CelebrationType
import com.example.ui.components.GlassNavItem
import com.example.ui.components.LiquidGlassBackdropSource
import com.example.ui.components.LiquidGlassBarContentClearance
import com.example.ui.components.LiquidGlassFloatingBottomBar
import com.example.ui.components.LocalAppBackdrop
import com.example.ui.components.LocalBottomBarClearance
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.example.ui.components.shouldUseRealtimeGlass
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiKaiwaScreen
import com.example.ui.screens.AnkiPracticeScreen
import com.example.ui.screens.AnkiStatsProfileScreen
import com.example.ui.screens.AnkiStudySessionScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CardBrowserScreen
import com.example.ui.screens.DeckHomeScreen
import com.example.ui.screens.KitsuneOnboardingScreen
import com.example.ui.screens.KitsuneSplashScreen
import com.example.ui.screens.LeaderboardQuestsScreen
import com.example.ui.screens.TryoutExamScreen
import com.example.ui.theme.KitsuneGoTheme
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AnkiUiState
import com.example.ui.viewmodel.AnkiViewModel
import com.example.ui.viewmodel.KitsuneAiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val assistPrefs = remember { LearningAssistPreferences(applicationContext) }
            val themeMode by assistPrefs.themeMode.collectAsStateWithLifecycle()
            val soundEffectsEnabled by assistPrefs.soundEffectsEnabled.collectAsStateWithLifecycle()
            val soundPlayer = remember { CelebrationSoundPlayer() }
            LaunchedEffect(soundEffectsEnabled) {
                soundPlayer.enabled = soundEffectsEnabled
            }
            DisposableEffect(soundPlayer) {
                onDispose { soundPlayer.release() }
            }
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            KitsuneGoTheme(darkTheme = isDarkTheme) {
                CompositionLocalProvider(LocalCelebrationSoundPlayer provides soundPlayer) {
                    KitsuneAppRoot(
                        assistPrefs = assistPrefs,
                        themeMode = themeMode,
                        isDarkTheme = isDarkTheme,
                        soundEffectsEnabled = soundEffectsEnabled,
                        onSelectThemeMode = { mode -> assistPrefs.saveThemeMode(mode) },
                        onToggleQuickTheme = {
                            assistPrefs.saveThemeMode(if (isDarkTheme) AppThemeMode.LIGHT else AppThemeMode.DARK)
                        },
                        onToggleSoundEffects = { enabled -> assistPrefs.saveSoundEffectsEnabled(enabled) }
                    )
                }
            }
        }
    }
}

private val ankiTabs = listOf(
    GlassNavItem("Deck", Icons.Filled.Style, Icons.Outlined.Style, "nav_tab_decks"),
    GlassNavItem("Latihan", Icons.Filled.Quiz, Icons.Outlined.Quiz, "nav_tab_practice"),
    GlassNavItem("Jelajah", Icons.Filled.Search, Icons.Outlined.Search, "nav_tab_browser"),
    GlassNavItem("Statistik", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_tab_stats")
)

/**
 * Root flow:
 * 1. Animated Splash Screen (brief launch reveal, tappable to advance immediately)
 * 2. Mandatory Google Sign-In (AuthScreen) so 100% of users & progress live in Cloud Firestore
 * 3. Authenticated KitsuneAnkiShell (interactive onboarding if new user, then personalized Flashcard Lobby)
 */
@Composable
fun KitsuneAppRoot(
    assistPrefs: LearningAssistPreferences,
    themeMode: AppThemeMode,
    isDarkTheme: Boolean,
    soundEffectsEnabled: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleQuickTheme: () -> Unit,
    onToggleSoundEffects: (Boolean) -> Unit
) {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    val isGuestMode by assistPrefs.isGuestMode.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        val auth = runCatching { Firebase.auth }.getOrNull()
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    LaunchedEffect(currentUser, isGuestMode) {
        if (currentUser != null && isGuestMode) {
            assistPrefs.setGuestMode(false)
        }
    }

    val rootStage = when {
        showSplash -> "splash"
        currentUser == null && !isGuestMode -> "auth"
        else -> "authenticated"
    }

    Crossfade(
        targetState = rootStage,
        animationSpec = tween(durationMillis = 220),
        label = "kitsune_root_stage"
    ) { stage ->
        when (stage) {
            "splash" -> {
                KitsuneSplashScreen(
                    isReturningUser = currentUser != null || isGuestMode,
                    onFinished = { showSplash = false }
                )
            }

            "auth" -> {
                AuthScreen(
                    onAuthSuccess = {
                        assistPrefs.setGuestMode(false)
                        currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                    },
                    onContinueAsGuest = {
                        assistPrefs.setGuestMode(true)
                    }
                )
            }

            else -> {
                val user = currentUser
                val isGuest = user == null && isGuestMode
                if (user != null || isGuest) {
                    val uid = user?.uid ?: "guest_local"
                    key(uid) {
                        KitsuneAnkiShell(
                            uid = uid,
                            userEmail = user?.email,
                            isGuest = isGuest,
                            assistPrefs = assistPrefs,
                            themeMode = themeMode,
                            isDarkTheme = isDarkTheme,
                            soundEffectsEnabled = soundEffectsEnabled,
                            onSelectThemeMode = onSelectThemeMode,
                            onToggleQuickTheme = onToggleQuickTheme,
                            onToggleSoundEffects = onToggleSoundEffects,
                            onSignedOut = {
                                assistPrefs.setGuestMode(false)
                                currentUser = null
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KitsuneAnkiShell(
    uid: String,
    userEmail: String?,
    isGuest: Boolean,
    assistPrefs: LearningAssistPreferences,
    themeMode: AppThemeMode,
    isDarkTheme: Boolean,
    soundEffectsEnabled: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleQuickTheme: () -> Unit,
    onToggleSoundEffects: (Boolean) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val windowBackground = MaterialTheme.colorScheme.background
    val paintBackdrop: ContentDrawScope.() -> Unit = remember(windowBackground) {
        {
            drawRect(windowBackground)
            drawContent()
        }
    }
    val appBackdrop = rememberLayerBackdrop(onDraw = paintBackdrop)

    val factory = remember(uid, isGuest, context, assistPrefs) {
        viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val store = if (isGuest) {
                    LocalGuestProgressStore(appContext)
                } else {
                    KitsuneRepository(appContext)
                }
                val storage = AnkiStorage(appContext, userId = uid)
                AnkiViewModel(
                    repository = store,
                    ankiStorage = storage,
                    assistPrefs = assistPrefs
                )
            }
        }
    }

    val viewModel: AnkiViewModel = viewModel(
        key = "anki_$uid",
        factory = factory
    )
    val aiViewModel: KitsuneAiViewModel = viewModel(key = "ai_$uid")
    val yomitanRepo = remember(uid, context) {
        YomitanDictionaryRepository(context.applicationContext)
    }
    val isAdmin = remember(uid, userEmail) { viewModel.isCurrentUserAdmin() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val reminderSettings by viewModel.reminderSettings.collectAsStateWithLifecycle()
    val dismissedAnnouncementIds by viewModel.dismissedAnnouncementIds.collectAsStateWithLifecycle()
    val celebrationEvent by viewModel.celebrationEvent.collectAsStateWithLifecycle()
    val cardFlags by viewModel.cardFlags.collectAsStateWithLifecycle()
    val selectedTrackId by viewModel.selectedTrackId.collectAsStateWithLifecycle()
    val yomitanDictionaries by yomitanRepo.dictionaries.collectAsStateWithLifecycle()
    val yomitanImportState by yomitanRepo.importState.collectAsStateWithLifecycle()
    val senseiState by aiViewModel.senseiState.collectAsStateWithLifecycle()
    val kaiwaState by aiViewModel.kaiwaState.collectAsStateWithLifecycle()

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var isEditingOnboarding by rememberSaveable { mutableStateOf(false) }
    var showAdminDashboard by rememberSaveable { mutableStateOf(false) }
    var showTryoutExam by rememberSaveable { mutableStateOf(false) }
    var leaderboardInitialTab by rememberSaveable { mutableStateOf<Int?>(null) }
    var kaiwaDeckId by rememberSaveable { mutableStateOf<String?>(null) }
    var kaiwaScenarioId by rememberSaveable { mutableStateOf<String?>(null) }
    var senseiCard by remember { mutableStateOf<FlashcardItem?>(null) }
    val scrollToTopTicks = remember { mutableStateListOf(0, 0, 0, 0) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val saveOnboarding: (UserOnboardingProfile) -> Unit = { profile ->
        viewModel.completeOnboardingProfile(profile)
        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (profile.wantsReminder && canNotify) {
            viewModel.updateReminderSettings(true, profile.reminderHour, profile.reminderMinute)
            StreakReminderScheduler.scheduleDailyReminder(context, profile.reminderHour, profile.reminderMinute)
        } else {
            viewModel.updateReminderSettings(false, profile.reminderHour, profile.reminderMinute)
            StreakReminderScheduler.cancelDailyReminder(context)
        }
        isEditingOnboarding = false
    }

    val successData = (uiState as? AnkiUiState.Success)?.data
    val activeTrack = remember(selectedTrackId) { StudyTrack.fromId(selectedTrackId) ?: StudyTrack.IRODORI_A1 }
    val learnerContext = remember(successData, activeTrack) {
        successData?.toSenseiLearnerContext(activeTrack)
    }
    val currentJapaneseLevel = successData?.onboardingProfile?.level ?: JapaneseLevel.BASIC_KANA
    val activeSocialTab = leaderboardInitialTab
    val activeKaiwaDeckId = kaiwaDeckId
    val session = activeSession
    val realtimeGlassSupported = remember(context) { shouldUseRealtimeGlass(context) }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            // 1. Admin Dashboard overlay (verified admin account only)
            showAdminDashboard && isAdmin -> {
                val adminFactory = remember(uid, context) {
                    viewModelFactory {
                        initializer { AdminViewModel(KitsuneRepository(context.applicationContext)) }
                    }
                }
                val adminViewModel: AdminViewModel = viewModel(key = "admin_$uid", factory = adminFactory)
                val adminUsersState by adminViewModel.usersState.collectAsStateWithLifecycle()
                val adminDetailState by adminViewModel.detailState.collectAsStateWithLifecycle()
                val adminAnnouncements by adminViewModel.announcements.collectAsStateWithLifecycle()
                val adminGlobalDecks by adminViewModel.globalDecks.collectAsStateWithLifecycle()
                val adminGlobalCards by adminViewModel.globalCards.collectAsStateWithLifecycle()
                val adminStatusMessage by adminViewModel.statusMessage.collectAsStateWithLifecycle()

                AdminDashboardScreen(
                    usersState = adminUsersState,
                    detailState = adminDetailState,
                    announcements = adminAnnouncements,
                    globalDecks = adminGlobalDecks,
                    globalCards = adminGlobalCards,
                    statusMessage = adminStatusMessage,
                    onConsumeStatusMessage = adminViewModel::consumeStatusMessage,
                    onRefresh = adminViewModel::startObserving,
                    onInspectUser = adminViewModel::inspectUser,
                    onCloseInspector = adminViewModel::closeUserInspector,
                    onPublishAnnouncement = adminViewModel::publishAnnouncement,
                    onToggleAnnouncementActive = adminViewModel::toggleAnnouncementActive,
                    onDeleteAnnouncement = adminViewModel::deleteAnnouncement,
                    onCreateGlobalDeck = adminViewModel::createGlobalDeck,
                    onDeleteGlobalDeck = adminViewModel::deleteGlobalDeck,
                    onAddGlobalCard = adminViewModel::addGlobalCard,
                    onDeleteGlobalCard = adminViewModel::deleteGlobalCard,
                    onBack = { showAdminDashboard = false }
                )
            }

            // 1b. Timed JLPT N5 & JFT-Basic Tryout Simulator overlay
            showTryoutExam && successData != null -> {
                TryoutExamScreen(
                    tryoutLogs = successData.tryoutLogs,
                    onRecordTryoutResult = viewModel::recordTryoutResult,
                    onClose = { showTryoutExam = false }
                )
            }

            // 1c. Weekly Quests & Public Leaderboard overlay
            activeSocialTab != null && successData != null -> {
                LeaderboardQuestsScreen(
                    data = successData,
                    initialTab = activeSocialTab,
                    onClaimQuest = viewModel::claimWeeklyQuest,
                    onClose = { leaderboardInitialTab = null }
                )
            }

            // 2. Live Voice-First AI Kaiwa Sensei overlay
            activeKaiwaDeckId != null && successData != null && learnerContext != null -> {
                AiKaiwaScreen(
                    kaiwaState = kaiwaState,
                    learnerContext = learnerContext,
                    kaiwaLogs = successData.kaiwaLogs,
                    senseiMemory = successData.senseiMemory,
                    decks = successData.decks,
                    cardsByDeck = successData.cardsByDeck,
                    defaultDeckId = activeKaiwaDeckId,
                    initialScenarioId = kaiwaScenarioId,
                    assistPrefs = assistPrefs,
                    onStartScenario = { preset, deckTitle, vocab ->
                        aiViewModel.startKaiwaSession(preset, learnerContext, deckTitle, vocab)
                    },
                    onSendVoiceTurn = { transcript, lang ->
                        aiViewModel.sendVoiceTurn(transcript, lang, learnerContext)
                    },
                    onFinalizeAndSave = { closeAfter ->
                        aiViewModel.finalizeAndSaveSession(learnerContext) { payload ->
                            viewModel.recordKaiwaSession(
                                scenarioId = payload.scenarioId,
                                scenarioTitle = payload.scenarioTitle,
                                score = payload.score,
                                turns = payload.turns,
                                summary = payload.summary,
                                transcriptJson = payload.transcriptJson,
                                senseiTakeaway = payload.senseiTakeaway,
                                focusTopics = payload.focusTopics,
                                weakPoints = payload.weakPoints,
                                updatedMemory = payload.updatedMemory,
                                showCelebration = !closeAfter
                            )
                            if (closeAfter) {
                                kaiwaDeckId = null
                                kaiwaScenarioId = null
                            }
                        }
                    },
                    onSaveLiveSession = { scenarioId, scenarioTitle, turns, summary, transcriptJson, senseiTakeaway ->
                        viewModel.recordKaiwaSession(
                            scenarioId = scenarioId,
                            scenarioTitle = scenarioTitle,
                            score = 85,
                            turns = turns,
                            summary = summary,
                            transcriptJson = transcriptJson,
                            senseiTakeaway = senseiTakeaway,
                            showCelebration = true
                        )
                    },
                    onSaveWordAsFlashcard = { deckId, category, front, reading, meaningId, exampleJp ->
                        viewModel.saveCustomCard(
                            existingId = null,
                            deckId = deckId,
                            category = category,
                            front = front,
                            reading = reading,
                            romaji = "",
                            meaningId = meaningId,
                            exampleJp = exampleJp
                        )
                    },
                    onClose = {
                        kaiwaDeckId = null
                        kaiwaScenarioId = null
                    }
                )
            }

            // 3. Active flashcard study session takes full screen
            session != null -> {
                AnkiStudySessionScreen(
                    session = session,
                    srsProgress = successData?.srsProgress ?: emptyMap(),
                    cardFlags = cardFlags,
                    defaultShowFurigana = successData?.profile?.showFurigana ?: true,
                    defaultShowRomaji = successData?.profile?.showRomaji ?: true,
                    onRevealAnswer = viewModel::revealCurrentCard,
                    onGrade = viewModel::gradeCurrentCard,
                    onUndo = viewModel::undoLastGrade,
                    onToggleReverseMode = viewModel::toggleSessionReverseMode,
                    onUpdateFrontReadingPreferences = viewModel::updateFrontReadingPreferences,
                    onCycleFlag = viewModel::cycleCardFlag,
                    onBuryCard = viewModel::buryCurrentCard,
                    onResetCard = viewModel::resetCurrentCardProgress,
                    onAskAiSensei = { card -> senseiCard = card },
                    onCramAgain = viewModel::restartCurrentSessionCram,
                    onClose = viewModel::closeStudySession
                )
                val activeSenseiCard = senseiCard
                if (activeSenseiCard != null) {
                    AiSenseiBottomSheet(
                        card = activeSenseiCard,
                        userLevel = currentJapaneseLevel,
                        senseiState = senseiState,
                        onRequestInsight = { customQuestion, force ->
                            aiViewModel.loadCardInsight(
                                card = activeSenseiCard,
                                userLevel = currentJapaneseLevel,
                                learnerContext = learnerContext,
                                customQuestion = customQuestion,
                                forceRefresh = force
                            )
                        },
                        onDismiss = {
                            senseiCard = null
                            aiViewModel.clearSenseiState()
                        }
                    )
                }
            }

            // 4. Post-login interactive onboarding (runs automatically for first-time authenticated users
            // or whenever the user taps "Atur Ulang Kebutuhan Belajar" in Lobby / Statistik)
            successData != null && (!successData.onboardingProfile.completed || isEditingOnboarding) -> {
                KitsuneOnboardingScreen(
                    initialProfile = successData.onboardingProfile,
                    isEditingExisting = successData.onboardingProfile.completed,
                    onComplete = saveOnboarding,
                    onCancelEdit = if (successData.onboardingProfile.completed) {
                        { isEditingOnboarding = false }
                    } else null
                )
            }

            else -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
        val shellMetrics = computeResponsiveMetrics(maxWidth, maxHeight)
        val useRail = shellMetrics.useNavigationRail
        val activeBottomClearance = if (useRail) 12.dp else LiquidGlassBarContentClearance

        CompositionLocalProvider(
            LocalAppBackdrop provides appBackdrop,
            LocalBottomBarClearance provides activeBottomClearance
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        ankiTabs.forEachIndexed { index, tab ->
                            val selected = index == selectedTabIndex
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (index == selectedTabIndex) {
                                        scrollToTopTicks[index] = scrollToTopTicks[index] + 1
                                    } else {
                                        selectedTabIndex = index
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ToriiOrange,
                                    selectedTextColor = ToriiOrange,
                                    indicatorColor = ToriiOrange.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    LiquidGlassBackdropSource(
                        backdrop = appBackdrop,
                        enabled = !useRail && realtimeGlassSupported,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (val state = uiState) {
                            is AnkiUiState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                        .padding(bottom = activeBottomClearance),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(
                                            color = ToriiOrange,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = "Menyinkronkan progres akunmu...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            is AnkiUiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                        .padding(24.dp)
                                        .padding(bottom = activeBottomClearance),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Gagal memuat data hafalan",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Tactile3DButton(
                                            text = "Coba Lagi",
                                            onClick = { viewModel.retryBootstrap() },
                                            containerColor = ToriiOrange,
                                            shadowColor = ToriiOrangeDark
                                        )
                                        Tactile3DButton(
                                            text = if (isGuest) "Kembali ke Halaman Masuk" else "Keluar & Masuk Ulang",
                                            onClick = {
                                                if (isGuest) {
                                                    onSignedOut()
                                                } else {
                                                    signOutUser(credentialManager, scope, onSignedOut)
                                                }
                                            },
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            shadowColor = MaterialTheme.colorScheme.outline,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            is AnkiUiState.Success -> {
                                val data = state.data
                                val contentModifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()

                                val deckListState = rememberLazyListState()
                                val practiceScrollState = rememberScrollState()
                                val browserListState = rememberLazyListState()
                                val statsScrollState = rememberScrollState()

                                Crossfade(
                                    targetState = selectedTabIndex,
                                    animationSpec = tween(durationMillis = 140),
                                    label = "kitsune_anki_tab_crossfade"
                                ) { tabIndex ->
                                    when (tabIndex) {
                                        0 -> DeckHomeScreen(
                                            data = data,
                                            isDarkTheme = isDarkTheme,
                                            onToggleTheme = onToggleQuickTheme,
                                            onStartDailyReview = { track -> viewModel.startDailyReviewAll(track) },
                                            onStartDeckStudy = viewModel::startDeckStudy,
                                            onCreateDeck = viewModel::createCustomDeck,
                                            onDeleteDeck = viewModel::deleteCustomDeck,
                                            onResetDeck = viewModel::resetDeckSrs,
                                            onAddCardToDeck = { deckId, category, front, reading, romaji, meaningId, onyomi, kunyomi, exampleJp, exampleId, noteId ->
                                                viewModel.saveCustomCard(
                                                    existingId = null,
                                                    deckId = deckId,
                                                    category = category,
                                                    front = front,
                                                    reading = reading,
                                                    romaji = romaji,
                                                    meaningId = meaningId,
                                                    onyomi = onyomi,
                                                    kunyomi = kunyomi,
                                                    exampleJp = exampleJp,
                                                    exampleId = exampleId,
                                                    noteId = noteId
                                                )
                                            },
                                            scrollToTopTrigger = scrollToTopTicks[0],
                                            selectedTrackId = selectedTrackId,
                                            onSelectStudyTrack = viewModel::selectStudyTrack,
                                            onboardingProfile = data.onboardingProfile,
                                            onEditLearningProfile = { isEditingOnboarding = true },
                                            dismissedAnnouncementIds = dismissedAnnouncementIds,
                                            onDismissAnnouncement = viewModel::dismissAnnouncement,
                                            onOpenLeaderboardQuests = { tab -> leaderboardInitialTab = tab },
                                            listState = deckListState,
                                            modifier = contentModifier
                                        )

                                        1 -> AnkiPracticeScreen(
                                            data = data,
                                            selectedTrackId = selectedTrackId,
                                            onSelectStudyTrack = viewModel::selectStudyTrack,
                                            onStartRangeFlashcards = viewModel::startPracticeRangeStudy,
                                            onOpenAiKaiwa = { deckId, scenarioId ->
                                                kaiwaDeckId = deckId
                                                kaiwaScenarioId = scenarioId
                                            },
                                            onOpenTryoutExam = { showTryoutExam = true },
                                            scrollToTopTrigger = scrollToTopTicks[1],
                                            scrollState = practiceScrollState,
                                            modifier = contentModifier
                                        )

                                        2 -> CardBrowserScreen(
                                            data = data,
                                            onSaveCard = viewModel::saveCustomCard,
                                            onDeleteCustomCard = viewModel::deleteCustomCard,
                                            onResetCardSrs = viewModel::resetCardSrs,
                                            onAskAiSensei = { card -> senseiCard = card },
                                            yomitanRepository = yomitanRepo,
                                            yomitanDictionaries = yomitanDictionaries,
                                            yomitanImportState = yomitanImportState,
                                            scrollToTopTrigger = scrollToTopTicks[2],
                                            listState = browserListState,
                                            modifier = contentModifier
                                        )

                                        else -> AnkiStatsProfileScreen(
                                            data = data,
                                            userEmail = userEmail,
                                            isAdmin = isAdmin,
                                            isGuest = isGuest,
                                            themeMode = themeMode,
                                            reminderSettings = reminderSettings,
                                            onboardingProfile = data.onboardingProfile,
                                            onSelectThemeMode = onSelectThemeMode,
                                            onUpdatePreferences = viewModel::updatePreferences,
                                            onUpdateReminder = { enabled, hour, minute ->
                                                viewModel.updateReminderSettings(enabled, hour, minute)
                                                if (enabled) {
                                                    StreakReminderScheduler.scheduleDailyReminder(context, hour, minute)
                                                    val timeLabel = String.format("%02d:%02d", hour, minute)
                                                    viewModel.showMessage("Pengingat ulasan harian aktif pukul $timeLabel!")
                                                } else {
                                                    StreakReminderScheduler.cancelDailyReminder(context)
                                                    viewModel.showMessage("Pengingat ulasan harian dimatikan.")
                                                }
                                            },
                                            onSendTestReminder = {
                                                val sent = StreakReminderScheduler.showReminderNow(context)
                                                viewModel.showMessage(
                                                    if (sent) "Notifikasi pengingat KitsuneGo dikirim!"
                                                    else "Aktifkan izin notifikasi dulu di pengaturan HP."
                                                )
                                            },
                                            onEditLearningProfile = { isEditingOnboarding = true },
                                            onOpenAdminDashboard = { showAdminDashboard = true },
                                            onOpenLeaderboardQuests = { tab -> leaderboardInitialTab = tab },
                                            soundEffectsEnabled = soundEffectsEnabled,
                                            onToggleSoundEffects = onToggleSoundEffects,
                                            onPreviewCelebration = { type ->
                                                val previewEvent = if (type == CelebrationType.STREAK_MAINTAINED) {
                                                    val days = data.profile.streakCount.coerceAtLeast(1)
                                                    CelebrationEvent(
                                                        type = CelebrationType.STREAK_MAINTAINED,
                                                        title = "Streak $days Hari Terjaga!",
                                                        subtitle = "Api streak harianmu terus menyala!",
                                                        streakDays = days
                                                    )
                                                } else {
                                                    CelebrationEvent(
                                                        type = CelebrationType.QUIZ_SUCCESS,
                                                        title = "Kuis Selesai Sempurna!",
                                                        subtitle = "Skor 10/10 • +35 XP • +5 Koban"
                                                    )
                                                }
                                                viewModel.triggerCelebration(previewEvent)
                                            },
                                            onSignOut = {
                                                if (isGuest) {
                                                    onSignedOut()
                                                } else {
                                                    signOutUser(credentialManager, scope, onSignedOut)
                                                }
                                            },
                                            scrollToTopTrigger = scrollToTopTicks[3],
                                            scrollState = statsScrollState,
                                            modifier = contentModifier
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = activeBottomClearance)
                    )

                    if (!useRail) {
                        LiquidGlassFloatingBottomBar(
                            items = ankiTabs,
                            selectedIndex = selectedTabIndex,
                            onSelectTab = { index -> selectedTabIndex = index },
                            onReselectTab = { index ->
                                if (index in scrollToTopTicks.indices) {
                                    scrollToTopTicks[index] = scrollToTopTicks[index] + 1
                                }
                            },
                            darkTheme = isDarkTheme,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

                val activeSenseiCard = senseiCard
                if (activeSenseiCard != null) {
                    AiSenseiBottomSheet(
                        card = activeSenseiCard,
                        userLevel = currentJapaneseLevel,
                        senseiState = senseiState,
                        onRequestInsight = { customQuestion, force ->
                            aiViewModel.loadCardInsight(
                                card = activeSenseiCard,
                                userLevel = currentJapaneseLevel,
                                learnerContext = learnerContext,
                                customQuestion = customQuestion,
                                forceRefresh = force
                            )
                        },
                        onDismiss = {
                            senseiCard = null
                            aiViewModel.clearSenseiState()
                        }
                    )
                }
            }
            }
        }

        // Top-most global particle & sound celebration overlay across all tabs and sub-screens
        CelebrationOverlay(
            event = celebrationEvent,
            onFinished = viewModel::consumeCelebration
        )
    }
}
