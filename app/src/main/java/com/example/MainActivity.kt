package com.example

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.anki.AnkiStorage
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.auth.signOutUser
import com.example.data.firebase.KitsuneRepository
import com.example.data.firebase.configureAppCheck
import com.example.data.local.AppThemeMode
import com.example.data.local.GuestLocalRepository
import com.example.data.local.LearningAssistPreferences
import com.example.data.notifications.StreakReminderScheduler
import com.example.ui.components.GlassNavItem
import com.example.ui.components.LiquidGlassBackdropSource
import com.example.ui.components.LiquidGlassBarContentClearance
import com.example.ui.components.LiquidGlassFloatingBottomBar
import com.example.ui.components.LocalAppBackdrop
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.example.ui.screens.AnkiPracticeScreen
import com.example.ui.screens.AnkiStatsProfileScreen
import com.example.ui.screens.AnkiStudySessionScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CardBrowserScreen
import com.example.ui.screens.DeckHomeScreen
import com.example.ui.theme.KitsuneGoTheme
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.viewmodel.AnkiUiState
import com.example.ui.viewmodel.AnkiViewModel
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
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            KitsuneGoTheme(darkTheme = isDarkTheme) {
                KitsuneAppRoot(
                    assistPrefs = assistPrefs,
                    themeMode = themeMode,
                    isDarkTheme = isDarkTheme,
                    onSelectThemeMode = { mode -> assistPrefs.saveThemeMode(mode) },
                    onToggleQuickTheme = {
                        assistPrefs.saveThemeMode(if (isDarkTheme) AppThemeMode.LIGHT else AppThemeMode.DARK)
                    }
                )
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

@Composable
fun KitsuneAppRoot(
    assistPrefs: LearningAssistPreferences,
    themeMode: AppThemeMode,
    isDarkTheme: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleQuickTheme: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            key(uid) {
                KitsuneAnkiShell(
                    sessionKey = uid,
                    isGuest = false,
                    userEmail = user.email,
                    assistPrefs = assistPrefs,
                    themeMode = themeMode,
                    isDarkTheme = isDarkTheme,
                    onSelectThemeMode = onSelectThemeMode,
                    onToggleQuickTheme = onToggleQuickTheme,
                    onSignedOut = { currentUser = null },
                    onGoogleSignedIn = { currentUser = Firebase.auth.currentUser }
                )
            }
        }

        isGuestMode -> {
            key("guest_local") {
                KitsuneAnkiShell(
                    sessionKey = "guest_local",
                    isGuest = true,
                    userEmail = null,
                    assistPrefs = assistPrefs,
                    themeMode = themeMode,
                    isDarkTheme = isDarkTheme,
                    onSelectThemeMode = onSelectThemeMode,
                    onToggleQuickTheme = onToggleQuickTheme,
                    onSignedOut = { isGuestMode = false },
                    onGoogleSignedIn = {
                        isGuestMode = false
                        currentUser = Firebase.auth.currentUser
                    }
                )
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = {
                    isGuestMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onContinueAsGuest = {
                    isGuestMode = true
                }
            )
        }
    }
}

@Composable
private fun KitsuneAnkiShell(
    sessionKey: String,
    isGuest: Boolean,
    userEmail: String?,
    assistPrefs: LearningAssistPreferences,
    themeMode: AppThemeMode,
    isDarkTheme: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleQuickTheme: () -> Unit,
    onSignedOut: () -> Unit,
    onGoogleSignedIn: () -> Unit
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

    val factory = remember(sessionKey, isGuest, context, assistPrefs) {
        viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val store = if (isGuest) {
                    GuestLocalRepository(appContext)
                } else {
                    KitsuneRepository(appContext)
                }
                val storage = AnkiStorage(appContext)
                AnkiViewModel(
                    repository = store,
                    ankiStorage = storage,
                    assistPrefs = assistPrefs
                )
            }
        }
    }

    val viewModel: AnkiViewModel = viewModel(
        key = "anki_$sessionKey",
        factory = factory
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val reminderSettings by viewModel.reminderSettings.collectAsStateWithLifecycle()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val scrollToTopTicks = remember { mutableStateListOf(0, 0, 0, 0) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val session = activeSession
    if (session != null) {
        val dashboard = (uiState as? AnkiUiState.Success)?.data
        AnkiStudySessionScreen(
            session = session,
            srsProgress = dashboard?.srsProgress ?: emptyMap(),
            defaultShowFurigana = dashboard?.profile?.showFurigana ?: true,
            defaultShowRomaji = dashboard?.profile?.showRomaji ?: true,
            onRevealAnswer = viewModel::revealCurrentCard,
            onGrade = viewModel::gradeCurrentCard,
            onUndo = viewModel::undoLastGrade,
            onToggleReverseMode = viewModel::toggleSessionReverseMode,
            onCramAgain = {
                if (session.deck.id == "daily_review_all") {
                    viewModel.startDailyReviewAll()
                } else {
                    viewModel.startDeckStudy(session.deck.id, cramMode = true)
                }
            },
            onClose = viewModel::closeStudySession
        )
        return
    }

    CompositionLocalProvider(LocalAppBackdrop provides appBackdrop) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LiquidGlassBackdropSource(
            backdrop = appBackdrop,
            modifier = Modifier.fillMaxSize()
        ) {
            when (val state = uiState) {
                is AnkiUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(bottom = LiquidGlassBarContentClearance),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = ToriiOrange,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Menyiapkan deck flashcard...",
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
                            .padding(bottom = LiquidGlassBarContentClearance),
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
                                text = "Keluar & Masuk Ulang",
                                onClick = {
                                    if (isGuest) onSignedOut()
                                    else signOutUser(credentialManager, scope, onSignedOut)
                                },
                                containerColor = ToriiOrange,
                                shadowColor = ToriiOrangeDark
                            )
                        }
                    }
                }

                is AnkiUiState.Success -> {
                    val data = state.data
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()

                    Crossfade(
                        targetState = selectedTabIndex,
                        animationSpec = tween(durationMillis = 180),
                        label = "kitsune_anki_tab_crossfade"
                    ) { tabIndex ->
                        when (tabIndex) {
                            0 -> DeckHomeScreen(
                                data = data,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleQuickTheme,
                                onStartDailyReview = viewModel::startDailyReviewAll,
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
                                modifier = contentModifier
                            )

                            1 -> AnkiPracticeScreen(
                                data = data,
                                onPracticeReward = viewModel::recordPracticeXp,
                                scrollToTopTrigger = scrollToTopTicks[1],
                                modifier = contentModifier
                            )

                            2 -> CardBrowserScreen(
                                data = data,
                                onSaveCard = viewModel::saveCustomCard,
                                onDeleteCustomCard = viewModel::deleteCustomCard,
                                onResetCardSrs = viewModel::resetCardSrs,
                                scrollToTopTrigger = scrollToTopTicks[2],
                                modifier = contentModifier
                            )

                            else -> AnkiStatsProfileScreen(
                                data = data,
                                userEmail = userEmail,
                                isGuest = isGuest,
                                themeMode = themeMode,
                                reminderSettings = reminderSettings,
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
                                onConnectGoogle = if (isGuest) {
                                    {
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = onGoogleSignedIn,
                                            onAuthError = { msg -> viewModel.showMessage(msg) },
                                            scope = scope
                                        )
                                    }
                                } else null,
                                onSignOut = {
                                    if (isGuest) {
                                        onSignedOut()
                                    } else {
                                        signOutUser(credentialManager, scope, onSignedOut)
                                    }
                                },
                                scrollToTopTrigger = scrollToTopTicks[3],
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
                .padding(bottom = LiquidGlassBarContentClearance)
        )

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
