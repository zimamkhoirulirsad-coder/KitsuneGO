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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.audio.IrodoriAudioPlayer
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.auth.signOutUser
import com.example.data.curriculum.IrodoriCatalog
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
import com.example.ui.components.Tactile3DButton
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FlashcardScreen
import com.example.ui.screens.IrodoriLessonStudyScreen
import com.example.ui.screens.KaiwaScreen
import com.example.ui.screens.LearningPathScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizSessionScreen
import com.example.ui.theme.KitsuneGoTheme
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.KitsuneViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

private val mainTabs = listOf(
    GlassNavItem("Peta", Icons.Filled.Map, Icons.Outlined.Map, "nav_tab_path"),
    GlassNavItem("Kaiwa", Icons.Filled.Mic, Icons.Outlined.Mic, "nav_tab_kaiwa"),
    GlassNavItem("Kartu", Icons.Filled.Style, Icons.Outlined.Style, "nav_tab_flashcards"),
    GlassNavItem("Profil", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle, "nav_tab_profile")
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
    val appContext = LocalContext.current.applicationContext

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            IrodoriCatalog.ensureLoaded(appContext)
        }
    }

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
                KitsuneAuthenticatedShell(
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
                KitsuneAuthenticatedShell(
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
private fun KitsuneAuthenticatedShell(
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
    val audioPlayer = remember(context, assistPrefs) {
        IrodoriAudioPlayer(context) { assistPrefs.nativeAudioBaseUrl.value }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val backdropLayer = rememberGraphicsLayer()

    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.release() }
    }

    val factory = remember(sessionKey, isGuest, context, assistPrefs) {
        viewModelFactory {
            initializer {
                val store = if (isGuest) {
                    GuestLocalRepository(context.applicationContext)
                } else {
                    KitsuneRepository(context.applicationContext)
                }
                KitsuneViewModel(
                    repository = store,
                    assistPrefs = assistPrefs
                )
            }
        }
    }

    val viewModel: KitsuneViewModel = viewModel(
        key = sessionKey,
        factory = factory
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val pronunciationState by viewModel.pronunciationState.collectAsStateWithLifecycle()
    val roleplayState by viewModel.roleplayState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val missedExerciseIds by viewModel.missedExerciseIds.collectAsStateWithLifecycle()
    val kotobaClaimedToday by viewModel.kotobaClaimedToday.collectAsStateWithLifecycle()
    val reminderSettings by viewModel.reminderSettings.collectAsStateWithLifecycle()
    val nativeAudioBaseUrl by viewModel.nativeAudioBaseUrl.collectAsStateWithLifecycle()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var activeStudyUnitId by remember { mutableStateOf<String?>(null) }
    var audioCacheVersion by remember { mutableIntStateOf(0) }
    val scrollToTopTicks = remember { mutableStateListOf(0, 0, 0, 0) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val quiz = activeQuiz
    if (quiz != null) {
        val profile = (dashboardState as? DataUiState.Success)?.data?.profile
        QuizSessionScreen(
            quizState = quiz,
            showFurigana = profile?.showFurigana ?: true,
            showRomaji = profile?.showRomaji ?: true,
            onSelectOption = viewModel::selectQuizOption,
            onToggleWordToken = viewModel::toggleWordBankToken,
            onSelectMatchPair = viewModel::selectMatchPairSide,
            onSubmitAnswer = viewModel::submitCurrentExercise,
            onContinue = viewModel::advanceQuizStep,
            onPlayAudio = { text, slow -> audioPlayer.speak(text, slow) },
            onClose = viewModel::closeQuiz
        )
        return
    }

    val studyUnitId = activeStudyUnitId
    if (studyUnitId != null) {
        val dashboardData = (dashboardState as? DataUiState.Success)?.data
        IrodoriLessonStudyScreen(
            initialUnitId = studyUnitId,
            unitProgress = dashboardData?.unitProgress ?: emptyMap(),
            defaultShowFurigana = dashboardData?.profile?.showFurigana ?: true,
            defaultShowRomaji = dashboardData?.profile?.showRomaji ?: true,
            onPlayTrackOrPhrase = { trackKey, jp, speed ->
                audioPlayer.playTrackOrSpeak(trackKey, jp, speed)
            },
            onStopAudio = { audioPlayer.stop() },
            onStartQuiz = { unit ->
                activeStudyUnitId = null
                viewModel.startUnitQuiz(unit)
            },
            onClose = { activeStudyUnitId = null }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Main scrollable content fills edge-to-edge behind the Liquid Glass capsule
        // so the real-time backdrop blur samples live content and illustrations.
        LiquidGlassBackdropSource(
            backdropLayer = backdropLayer,
            modifier = Modifier.fillMaxSize()
        ) {
            when (val state = dashboardState) {
                is DataUiState.Loading -> {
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
                                text = "Menyiapkan kelas KitsuneGo...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is DataUiState.Error -> {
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
                                text = "Gagal memuat progres belajar",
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
                                    signOutUser(credentialManager, scope, onSignedOut)
                                },
                                containerColor = ToriiOrange,
                                shadowColor = ToriiOrangeDark
                            )
                        }
                    }
                }

                is DataUiState.Success -> {
                    val data = state.data
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()

                    val weakItemCount = missedExerciseIds.size +
                        data.cardMastery.values.count { it.reviewCount > 0 && it.masteryLevel < 2 }

                    val cachedAudioSummary = remember(audioCacheVersion, selectedTabIndex) {
                        val count = audioPlayer.getCachedTrackCount()
                        val kb = audioPlayer.getCacheSizeBytes() / 1024L
                        if (kb >= 1024L) {
                            String.format("%d track (%.1f MB)", count, kb / 1024.0)
                        } else {
                            "$count track ($kb KB)"
                        }
                    }

                    Crossfade(
                        targetState = selectedTabIndex,
                        animationSpec = tween(durationMillis = 180),
                        label = "kitsune_tab_crossfade"
                    ) { tabIndex ->
                        when (tabIndex) {
                            0 -> LearningPathScreen(
                                profile = data.profile,
                                unitProgress = data.unitProgress,
                                onOpenLessonStudy = { unitId -> activeStudyUnitId = unitId },
                                onPlayAudio = { jp -> audioPlayer.speak(jp, slow = false) },
                                onPlayAudioSlow = { jp -> audioPlayer.speak(jp, slow = true) },
                                onHeartsClick = {
                                    if (data.profile.hearts < 5) {
                                        selectedTabIndex = 3
                                    } else {
                                        viewModel.showMessage("Hati kamu penuh (5/5)! Ayo lanjut belajar!")
                                    }
                                },
                                weakItemCount = weakItemCount,
                                kotobaClaimedToday = kotobaClaimedToday,
                                onStartSmartReview = viewModel::startSmartReviewSession,
                                onClaimDailyKotoba = viewModel::claimDailyKotobaBonus,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleQuickTheme,
                                scrollToTopTrigger = scrollToTopTicks[0],
                                modifier = contentModifier
                            )

                            1 -> KaiwaScreen(
                                profile = data.profile,
                                pronunciationState = pronunciationState,
                                roleplayState = roleplayState,
                                onSelectPhrase = viewModel::selectPronunciationPhrase,
                                onPronunciationRecordingChange = viewModel::setPronunciationRecording,
                                onPronunciationAudioReady = viewModel::analyzePronunciationAudio,
                                onPronunciationError = viewModel::setPronunciationError,
                                onSelectScenario = viewModel::selectRoleplayScenario,
                                onRoleplayRecordingChange = viewModel::setRoleplayRecording,
                                onSendRoleplayText = viewModel::sendRoleplayText,
                                onSendRoleplayAudio = viewModel::sendRoleplayAudio,
                                onRoleplayError = viewModel::setRoleplayError,
                                onPlayAudio = { jp, slow -> audioPlayer.speak(jp, slow) },
                                hasNativeAudioSource = nativeAudioBaseUrl.startsWith("https://"),
                                onPlayShadowingLine = { trackKey, jp, speed ->
                                    audioPlayer.playTrackOrSpeak(trackKey, jp, speed)
                                },
                                onStopAudio = { audioPlayer.stop() },
                                onCompleteShadowingTrack = viewModel::recordShadowingCompletion,
                                scrollToTopTrigger = scrollToTopTicks[1],
                                modifier = contentModifier
                            )

                            2 -> FlashcardScreen(
                                profile = data.profile,
                                cardMastery = data.cardMastery,
                                onRateCard = viewModel::rateFlashcard,
                                onSpeedMatchWin = viewModel::recordSpeedMatchVictory,
                                onWritingPracticeComplete = viewModel::recordWritingPracticeSuccess,
                                onPlayAudio = { jp, slow -> audioPlayer.speak(jp, slow) },
                                scrollToTopTrigger = scrollToTopTicks[2],
                                modifier = contentModifier
                            )

                            else -> ProfileScreen(
                                profile = data.profile,
                                userEmail = userEmail,
                                unitProgress = data.unitProgress,
                                cardMastery = data.cardMastery,
                                kaiwaLogs = data.kaiwaLogs,
                                onUpdatePreferences = viewModel::updatePreferences,
                                onRefillHearts = viewModel::refillHearts,
                                onSignOut = {
                                    if (isGuest) {
                                        onSignedOut()
                                    } else {
                                        signOutUser(credentialManager, scope, onSignedOut)
                                    }
                                },
                                isGuest = isGuest,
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
                                reminderSettings = reminderSettings,
                                onUpdateReminder = { enabled, hour, minute ->
                                    viewModel.updateReminderSettings(enabled, hour, minute)
                                    if (enabled) {
                                        StreakReminderScheduler.scheduleDailyReminder(context, hour, minute)
                                        val timeLabel = String.format("%02d:%02d", hour, minute)
                                        viewModel.showMessage("Pengingat streak harian aktif setiap pukul $timeLabel!")
                                    } else {
                                        StreakReminderScheduler.cancelDailyReminder(context)
                                        viewModel.showMessage("Pengingat streak harian dimatikan.")
                                    }
                                },
                                onSendTestReminder = {
                                    val sent = StreakReminderScheduler.showReminderNow(context)
                                    viewModel.showMessage(
                                        if (sent) "Notifikasi pengingat Kitsune dikirim!"
                                        else "Aktifkan izin notifikasi dulu di pengaturan HP."
                                    )
                                },
                                nativeAudioBaseUrl = nativeAudioBaseUrl,
                                cachedAudioSummary = cachedAudioSummary,
                                onSaveNativeAudioUrl = viewModel::updateNativeAudioBaseUrl,
                                onClearAudioCache = {
                                    audioPlayer.clearCache()
                                    audioCacheVersion += 1
                                    viewModel.showMessage("Cache audio lokal dibersihkan.")
                                },
                                themeMode = themeMode,
                                onSelectThemeMode = onSelectThemeMode,
                                scrollToTopTrigger = scrollToTopTicks[3],
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }

        // Snackbar positioned cleanly above the floating Liquid Glass bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = LiquidGlassBarContentClearance)
        )

        // Floating iOS 26 Liquid Glass navigation capsule overlaid on top of live content
        LiquidGlassFloatingBottomBar(
            items = mainTabs,
            selectedIndex = selectedTabIndex,
            backdropLayer = backdropLayer,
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
