package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.GeminiLiveKaiwaClient
import com.example.data.ai.KaiwaScenarioPreset
import com.example.data.ai.KaiwaScenarios
import com.example.data.ai.KaiwaTranscriptCodec
import com.example.data.ai.LiveKaiwaStatus
import com.example.data.ai.LiveSenseiRole
import com.example.data.ai.LiveTranscriptLine
import com.example.data.ai.SenseiLearnerContext
import com.example.data.anki.DeckCategory
import com.example.data.anki.FlashcardDeck
import com.example.data.anki.FlashcardItem
import com.example.data.audio.JapaneseTtsPlayer
import com.example.data.audio.SpeechInputLanguage
import com.example.data.audio.SpeechSegment
import com.example.data.audio.rememberJapaneseSpeechRecognizer
import com.example.data.audio.rememberJapaneseTtsPlayer
import com.example.data.firebase.KaiwaLog
import com.example.data.firebase.SenseiMemoryProfile
import com.example.data.local.JapaneseLevel
import com.example.data.local.LearningAssistPreferences
import com.example.ui.components.KaiwaTranscriptHistorySheet
import com.example.ui.components.SaveTranscriptFlashcardDialog
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun AiKaiwaScreen(
    kaiwaState: com.example.ui.viewmodel.KaiwaUiState,
    learnerContext: SenseiLearnerContext,
    kaiwaLogs: List<KaiwaLog>,
    senseiMemory: SenseiMemoryProfile?,
    decks: List<FlashcardDeck>,
    cardsByDeck: Map<String, List<FlashcardItem>>,
    defaultDeckId: String,
    initialScenarioId: String? = null,
    assistPrefs: LearningAssistPreferences? = null,
    onStartScenario: (KaiwaScenarioPreset, String, List<FlashcardItem>) -> Unit,
    onSendVoiceTurn: (transcript: String, language: SpeechInputLanguage) -> Unit,
    onFinalizeAndSave: (closeAfter: Boolean) -> Unit,
    onSaveLiveSession: ((
        scenarioId: String,
        scenarioTitle: String,
        turns: Int,
        summary: String,
        transcriptJson: String,
        senseiTakeaway: String
    ) -> Unit)? = null,
    onSaveWordAsFlashcard: ((
        deckId: String,
        category: DeckCategory,
        front: String,
        reading: String,
        meaningId: String,
        exampleJp: String
    ) -> Unit)? = null,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tts = rememberJapaneseTtsPlayer()
    val listState = rememberLazyListState()
    val prefs = remember(context, assistPrefs) {
        assistPrefs ?: LearningAssistPreferences(context.applicationContext)
    }
    val liveSettings by prefs.liveKaiwaSettings.collectAsStateWithLifecycle()
    val liveClient = remember { GeminiLiveKaiwaClient() }
    val liveState by liveClient.state.collectAsStateWithLifecycle()

    var isLiveMode by rememberSaveable { mutableStateOf(false) }
    var showLiveSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var liveSessionSaved by rememberSaveable { mutableStateOf(false) }
    var liveDraftLine by remember { mutableStateOf<LiveTranscriptLine?>(null) }
    var liveAutoStarted by rememberSaveable { mutableStateOf(false) }

    // Simplified locked default context for Live phone-call mode: Bebas, Pemula, Tutor Ramah
    val liveChapter = "Bebas"
    val liveSelectedLevel = JapaneseLevel.ABSOLUTE_BEGINNER
    val liveSelectedRole = LiveSenseiRole.FRIENDLY_TUTOR

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    var autoTektokEnabled by rememberSaveable { mutableStateOf(true) }
    var showHints by rememberSaveable { mutableStateOf(true) }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var selectedLanguage by rememberSaveable { mutableStateOf(SpeechInputLanguage.JAPANESE) }
    var activeScenarioId by rememberSaveable {
        mutableStateOf(
            initialScenarioId?.takeIf { id -> KaiwaScenarios.presets.any { it.id == id } }
                ?: senseiMemory?.recommendedScenarioId?.takeIf { id -> KaiwaScenarios.presets.any { it.id == id } }
                ?: KaiwaScenarios.presets.first().id
        )
    }
    var lastSpokenMsgId by remember { mutableStateOf<String?>(null) }

    val activeScenario = remember(activeScenarioId) { KaiwaScenarios.findById(activeScenarioId) }
    val activeDeck = remember(defaultDeckId, decks) {
        decks.firstOrNull { it.id == defaultDeckId } ?: decks.firstOrNull()
    }
    val activeVocab = remember(activeDeck, cardsByDeck) {
        cardsByDeck[activeDeck?.id].orEmpty()
    }

    val speechRecognizer = rememberJapaneseSpeechRecognizer { transcript, lang ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSendVoiceTurn(transcript, lang)
    }

    var pendingStartLiveAfterPerm by remember { mutableStateOf(false) }

    fun startLiveSessionInternal() {
        liveSessionSaved = false
        val instruction = GeminiLiveKaiwaClient.buildSystemInstruction(
            chapter = liveChapter,
            scenario = activeScenario,
            level = liveSelectedLevel,
            role = liveSelectedRole,
            learnerName = learnerContext.learnerName,
            targetVocab = activeVocab
        )
        val kickoff = GeminiLiveKaiwaClient.buildKickoffGreeting(
            chapter = liveChapter,
            scenario = activeScenario,
            role = liveSelectedRole,
            learnerName = learnerContext.learnerName
        )
        liveClient.startSession(
            apiKey = liveSettings.apiKey,
            model = liveSettings.model,
            voiceName = liveSettings.voice,
            systemInstruction = instruction,
            kickoffGreeting = kickoff
        )
    }

    val requestMicLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            permissionDeniedOnce = false
            if (pendingStartLiveAfterPerm) {
                pendingStartLiveAfterPerm = false
                startLiveSessionInternal()
            } else {
                tts.stop()
                speechRecognizer.startListening(selectedLanguage)
            }
        } else {
            pendingStartLiveAfterPerm = false
            permissionDeniedOnce = true
        }
    }

    fun triggerVoiceCapture(lang: SpeechInputLanguage = selectedLanguage) {
        tts.stop()
        if (!hasMicPermission) {
            pendingStartLiveAfterPerm = false
            requestMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        speechRecognizer.startListening(lang)
    }

    fun saveLiveTranscriptIfNeeded() {
        val lines = liveState.messages
        if (lines.isEmpty() || liveSessionSaved || onSaveLiveSession == null) return
        val turns = lines.map { it.toTranscriptTurn() }
        val json = KaiwaTranscriptCodec.encode(turns)
        val userCount = lines.count { it.isFromUser }.coerceAtLeast(1)
        val title = "Live: ${activeScenario.title} ($liveChapter)"
        val summary = "Sesi Gemini Live ($liveChapter, ${liveSelectedRole.label}, ${liveSelectedLevel.shortLabel}) • $userCount giliran bicara"
        val takeaway = "Latihan suara real-time bersama ${liveSelectedRole.label}. Ketuk baris transkrip untuk dijadikan flashcard!"
        onSaveLiveSession(
            activeScenario.id,
            title,
            userCount,
            summary,
            json,
            takeaway
        )
        liveSessionSaved = true
    }

    fun requestStartLiveSession() {
        if (!liveSettings.hasApiKey) return
        if (!hasMicPermission) {
            pendingStartLiveAfterPerm = true
            requestMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            startLiveSessionInternal()
        }
    }

    fun handleBackOrClose() {
        tts.stop()
        speechRecognizer.cancel()
        if (isLiveMode) {
            saveLiveTranscriptIfNeeded()
        }
        liveClient.release()
        if (!isLiveMode && kaiwaState.userTurns > 0 && !kaiwaState.sessionSaved && !kaiwaState.isSavingSession) {
            onFinalizeAndSave(true)
        } else {
            onClose()
        }
    }

    BackHandler(onBack = ::handleBackOrClose)

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            speechRecognizer.cancel()
            liveClient.release()
        }
    }

    // Auto-start Live phone-call session immediately when entering Live mode (if API key is set)
    LaunchedEffect(isLiveMode, liveSettings.hasApiKey) {
        if (isLiveMode && liveSettings.hasApiKey && !liveAutoStarted && liveState.status == LiveKaiwaStatus.IDLE) {
            liveAutoStarted = true
            requestStartLiveSession()
        }
    }

    LaunchedEffect(activeScenario.id, activeDeck?.id, isLiveMode) {
        if (!isLiveMode) {
            tts.stop()
            speechRecognizer.cancel()
            lastSpokenMsgId = null
            onStartScenario(activeScenario, activeDeck?.title ?: learnerContext.activeTrackTitle, activeVocab)
        }
    }

    // Automatically speak Sensei's Indonesian coaching + Japanese dialogue, then open mic in Tektok mode
    LaunchedEffect(kaiwaState.messages.size, kaiwaState.isLoading, isLiveMode) {
        if (!isLiveMode && kaiwaState.messages.isNotEmpty()) {
            listState.animateScrollToItem(kaiwaState.messages.lastIndex)
            val last = kaiwaState.messages.last()
            if (!last.isFromUser && last.id != lastSpokenMsgId && !kaiwaState.isLoading) {
                lastSpokenMsgId = last.id
                val segments = buildList {
                    if (last.spokenCoachingId.isNotBlank()) {
                        add(SpeechSegment(JapaneseTtsPlayer.LOCALE_INDONESIAN, last.spokenCoachingId, 1.04f))
                    }
                    if (last.japanese.isNotBlank()) {
                        add(SpeechSegment(Locale.JAPANESE, last.japanese, 0.94f))
                    }
                }
                if (segments.isNotEmpty()) {
                    tts.speakSequence(segments) {
                        if (!isLiveMode && autoTektokEnabled && hasMicPermission && !showHistorySheet && speechRecognizer.isAvailable) {
                            scope.launch {
                                delay(420L)
                                if (!isLiveMode && !tts.isSpeaking && !kaiwaState.isLoading && !showHistorySheet) {
                                    speechRecognizer.startListening(selectedLanguage)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. Clean Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = ::handleBackOrClose,
                modifier = Modifier.testTag("kaiwa_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = FujiIndigo,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Kitsune Sensei Live",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${activeScenario.title} • ${learnerContext.activeTrackTitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isLiveMode) {
                // Per-user Transcript History button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FujiIndigo.copy(alpha = 0.12f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            tts.stop()
                            speechRecognizer.cancel()
                            showHistorySheet = true
                        }
                        .testTag("kaiwa_open_transcripts_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.History, contentDescription = "Transkrip", tint = FujiIndigo, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Transkrip (${kaiwaLogs.size})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = FujiIndigo
                        )
                    }
                }

                IconButton(
                    onClick = { showHints = !showHints },
                    modifier = Modifier.testTag("kaiwa_toggle_hints")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Translate,
                        contentDescription = "Tampilkan atau sembunyikan terjemahan",
                        tint = if (showHints) ToriiOrange else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Mode Switcher: Tektok (STT -> teks -> TTS) vs Live (Telepon)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !isLiveMode,
                onClick = {
                    if (isLiveMode) {
                        saveLiveTranscriptIfNeeded()
                        liveClient.stopSession(resetMessages = false)
                        liveAutoStarted = false
                        isLiveMode = false
                    }
                },
                label = { Text("Tektok (STT)") },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ToriiOrange.copy(alpha = 0.16f),
                    selectedLabelColor = ToriiOrange
                )
            )
            FilterChip(
                selected = isLiveMode,
                onClick = {
                    if (!isLiveMode) {
                        tts.stop()
                        speechRecognizer.cancel()
                        liveAutoStarted = false
                        isLiveMode = true
                    }
                },
                label = { Text("Live (Telepon)") },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = FujiIndigo.copy(alpha = 0.18f),
                    selectedLabelColor = FujiIndigo
                )
            )
        }

        if (isLiveMode) {
            AiKaiwaLivePanel(
                liveState = liveState,
                settings = liveSettings,
                hasMicPermission = hasMicPermission,
                permissionDeniedOnce = permissionDeniedOnce,
                sessionSaved = liveSessionSaved,
                historyCount = kaiwaLogs.size,
                onToggleMute = { liveClient.toggleMute() },
                onOpenSettings = { showLiveSettingsDialog = true },
                onOpenHistory = { showHistorySheet = true },
                onStartLiveSession = {
                    liveAutoStarted = true
                    requestStartLiveSession()
                },
                onEndLiveSession = {
                    liveClient.stopSession(resetMessages = false)
                    saveLiveTranscriptIfNeeded()
                },
                onSaveTranscript = { saveLiveTranscriptIfNeeded() },
                onAddLineToFlashcard = { line -> liveDraftLine = line },
                modifier = Modifier.weight(1f)
            )
        } else {

        // 2. Compact Scenario Strip
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(KaiwaScenarios.presets, key = { it.id }) { preset ->
                val selected = preset.id == activeScenarioId
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (!selected && !kaiwaState.isLoading) {
                            activeScenarioId = preset.id
                        }
                    },
                    label = { Text(preset.title, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FujiIndigo.copy(alpha = 0.16f),
                        selectedLabelColor = FujiIndigo
                    )
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // 3. Live Scrolling Conversation Transcript
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sensei personalization banner when memory exists
            val memorySummary = senseiMemory?.recommendedNextTopic?.takeIf { it.isNotBlank() }
                ?: learnerContext.weakCards.firstOrNull()?.let { "Sensei juga siap melatih kosakata lemahmu seperti $it" }
            if (memorySummary != null && kaiwaState.userTurns == 0) {
                item(key = "sensei_context_hint") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MatchaGreen.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, MatchaGreen.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MatchaGreenDark, modifier = Modifier.size(16.dp))
                            Text(
                                text = memorySummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MatchaGreenDark
                            )
                        }
                    }
                }
            }

            items(kaiwaState.messages, key = { it.id }) { msg ->
                VoiceTranscriptBubble(
                    message = msg,
                    roleLabel = activeScenario.roleLabel,
                    showHints = showHints,
                    onReplayFull = {
                        speechRecognizer.cancel()
                        val segments = buildList {
                            if (msg.spokenCoachingId.isNotBlank()) {
                                add(SpeechSegment(JapaneseTtsPlayer.LOCALE_INDONESIAN, msg.spokenCoachingId, 1.04f))
                            }
                            if (msg.japanese.isNotBlank()) {
                                add(SpeechSegment(Locale.JAPANESE, msg.japanese, 0.94f))
                            }
                        }
                        tts.speakSequence(segments)
                    },
                    onReplayJapanese = {
                        speechRecognizer.cancel()
                        tts.speak(msg.japanese)
                    }
                )
            }

            if (kaiwaState.isLoading) {
                item(key = "sensei_thinking") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, FujiIndigo.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = FujiIndigo,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Kitsune Sensei sedang mendengarkan & menyiapkan penjelasan...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            val err = kaiwaState.errorMessage ?: speechRecognizer.errorMessage
            if (!err.isNullOrBlank()) {
                item(key = "voice_error_card") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SakuraCoral.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, SakuraCoral.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (kaiwaState.messages.isEmpty()) {
                                TextButton(
                                    onClick = {
                                        speechRecognizer.clearError()
                                        onStartScenario(
                                            activeScenario,
                                            activeDeck?.title ?: learnerContext.activeTrackTitle,
                                            activeVocab
                                        )
                                    }
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Ulang")
                                }
                            }
                        }
                    }
                }
            }

            if (kaiwaState.sessionSaved && !kaiwaState.lastTakeaway.isNullOrBlank()) {
                item(key = "session_saved_takeaway") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MatchaGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, MatchaGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MatchaGreenDark, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Transkrip & Memori Sensei Tersimpan!",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MatchaGreenDark
                                )
                            }
                            Text(
                                text = kaiwaState.lastTakeaway,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 4. Voice-First Live "Tektok" Console (NO text input bar, NO answer hints)
        LiveVoiceConsole(
            isListening = speechRecognizer.isListening,
            isSenseiSpeaking = tts.isSpeaking,
            speakingLocale = tts.currentSpeakingLocale,
            isAiThinking = kaiwaState.isLoading,
            isSavingSession = kaiwaState.isSavingSession,
            rmsLevel = speechRecognizer.rmsLevel,
            partialTranscript = speechRecognizer.partialTranscript,
            selectedLanguage = selectedLanguage,
            autoTektokEnabled = autoTektokEnabled,
            hasMicPermission = hasMicPermission,
            permissionDeniedOnce = permissionDeniedOnce,
            userTurns = kaiwaState.userTurns,
            sessionSaved = kaiwaState.sessionSaved,
            onSelectLanguage = { lang ->
                selectedLanguage = lang
                if (speechRecognizer.isListening) {
                    speechRecognizer.cancel()
                    triggerVoiceCapture(lang)
                }
            },
            onToggleAutoTektok = { autoTektokEnabled = !autoTektokEnabled },
            onToggleMic = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                when {
                    speechRecognizer.isListening -> speechRecognizer.stopListening()
                    tts.isSpeaking -> {
                        tts.stop()
                        triggerVoiceCapture(selectedLanguage)
                    }
                    else -> triggerVoiceCapture(selectedLanguage)
                }
            },
            onStopSenseiSpeech = { tts.stop() },
            onSaveAndFinish = {
                tts.stop()
                speechRecognizer.cancel()
                onFinalizeAndSave(false)
            }
        )
        }
    }

    if (showHistorySheet) {
        KaiwaTranscriptHistorySheet(
            kaiwaLogs = kaiwaLogs,
            senseiMemory = senseiMemory,
            onSpeakJapanese = { jp -> tts.speak(jp) },
            onSaveWordAsFlashcard = if (onSaveWordAsFlashcard != null) {
                { front, reading, meaningId, exampleJp ->
                    val targetDeckId = activeDeck?.id ?: defaultDeckId
                    onSaveWordAsFlashcard(targetDeckId, DeckCategory.CUSTOM, front, reading, meaningId, exampleJp)
                }
            } else {
                null
            },
            onDismiss = { showHistorySheet = false }
        )
    }

    if (showLiveSettingsDialog) {
        LiveKaiwaSettingsDialog(
            initialSettings = liveSettings,
            onSave = { key, model, voice ->
                prefs.saveLiveKaiwaSettings(key, model, voice)
                showLiveSettingsDialog = false
                if (isLiveMode && key.isNotBlank() && liveState.status == LiveKaiwaStatus.IDLE) {
                    liveAutoStarted = true
                    if (!hasMicPermission) {
                        pendingStartLiveAfterPerm = true
                        requestMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        startLiveSessionInternal()
                    }
                }
            },
            onDismiss = { showLiveSettingsDialog = false }
        )
    }

    val draftLine = liveDraftLine
    if (draftLine != null && onSaveWordAsFlashcard != null) {
        SaveTranscriptFlashcardDialog(
            initialFront = draftLine.text,
            initialExample = draftLine.text,
            onConfirm = { front, reading, meaning, example ->
                val targetDeckId = activeDeck?.id ?: defaultDeckId
                onSaveWordAsFlashcard(targetDeckId, DeckCategory.CUSTOM, front, reading, meaning, example)
                liveDraftLine = null
            },
            onDismiss = { liveDraftLine = null }
        )
    }
}

@Composable
private fun VoiceTranscriptBubble(
    message: com.example.ui.viewmodel.KaiwaChatMessage,
    roleLabel: String,
    showHints: Boolean,
    onReplayFull: () -> Unit,
    onReplayJapanese: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isFromUser) Alignment.End else Alignment.Start
    ) {
        if (message.isFromUser) {
            Surface(
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                color = ToriiOrange,
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = if (message.spokenLanguage == SpeechInputLanguage.INDONESIAN) {
                            "Kamu bertanya (ID)"
                        } else {
                            "Ucapanmu (Jepang)"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = message.japanese,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, FujiIndigo.copy(alpha = 0.28f)),
                modifier = Modifier.widthIn(max = 340.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = roleLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = FujiIndigo
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = FujiIndigo.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onReplayFull)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Dengar penuh", tint = FujiIndigo, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Dengar",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = FujiIndigo
                                    )
                                }
                            }
                        }
                    }

                    // Spoken Indonesian Sensei Coaching / Explanation
                    if (message.spokenCoachingId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = KobanGold.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = message.spokenCoachingId,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // More natural Japanese suggestion if provided
                    if (message.naturalSuggestionJp.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MatchaGreen.copy(alpha = 0.13f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onReplayJapanese() }
                        ) {
                            Text(
                                text = "Lebih natural: ${message.naturalSuggestionJp}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MatchaGreenDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Main Japanese Conversation Line
                    if (message.japanese.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onReplayJapanese)
                                .padding(vertical = 2.dp)
                        ) {
                            if (showHints && message.furigana.isNotBlank() && message.furigana != message.japanese) {
                                Text(
                                    text = message.furigana,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ToriiOrange
                                )
                            }
                            Text(
                                text = message.japanese,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (showHints) {
                                if (message.romaji.isNotBlank()) {
                                    Text(
                                        text = message.romaji,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (message.indonesian.isNotBlank()) {
                                    Text(
                                        text = message.indonesian,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = FujiIndigo
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveVoiceConsole(
    isListening: Boolean,
    isSenseiSpeaking: Boolean,
    speakingLocale: Locale?,
    isAiThinking: Boolean,
    isSavingSession: Boolean,
    rmsLevel: Float,
    partialTranscript: String,
    selectedLanguage: SpeechInputLanguage,
    autoTektokEnabled: Boolean,
    hasMicPermission: Boolean,
    permissionDeniedOnce: Boolean,
    userTurns: Int,
    sessionSaved: Boolean,
    onSelectLanguage: (SpeechInputLanguage) -> Unit,
    onToggleAutoTektok: () -> Unit,
    onToggleMic: () -> Unit,
    onStopSenseiSpeech: () -> Unit,
    onSaveAndFinish: () -> Unit
) {
    val animatedRmsScale by animateFloatAsState(
        targetValue = if (isListening) 1.06f + (rmsLevel * 0.34f) else 1f,
        animationSpec = tween(110),
        label = "rms_scale"
    )

    Surface(
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live partial speech preview or current voice status
            val statusText = when {
                isSavingSession -> "Sensei sedang merangkum transkrip & menyimpan memorimu..."
                isListening && partialTranscript.isNotBlank() -> "“$partialTranscript”"
                isListening -> "Mendengarkan (${selectedLanguage.shortLabel})... silakan bicara"
                isAiThinking -> "Kitsune Sensei sedang berpikir..."
                isSenseiSpeaking && speakingLocale?.language == "id" -> "Sensei sedang menjelaskan..."
                isSenseiSpeaking -> "Sensei berbicara bahasa Jepang..."
                permissionDeniedOnce -> "Izin mikrofon dibutuhkan agar bisa ngobrol suara langsung"
                else -> "Ketuk mikrofon lalu langsung ngobrol tektok dengan Sensei"
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isListening || isSenseiSpeaking) FontWeight.Bold else FontWeight.Medium
                ),
                color = when {
                    isListening -> ToriiOrange
                    isSenseiSpeaking -> FujiIndigo
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            // Language Mode Switcher (Speak Japanese vs Ask Sensei in Indonesian)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpeechInputLanguage.entries.forEach { lang ->
                    val selected = lang == selectedLanguage
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) {
                            if (lang == SpeechInputLanguage.JAPANESE) ToriiOrange.copy(alpha = 0.16f)
                            else FujiIndigo.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) {
                                if (lang == SpeechInputLanguage.JAPANESE) ToriiOrange else FujiIndigo
                            } else {
                                Color.Transparent
                            }
                        ),
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectLanguage(lang) }
                            .testTag("kaiwa_lang_${lang.name.lowercase()}")
                    ) {
                        Text(
                            text = lang.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) {
                                if (lang == SpeechInputLanguage.JAPANESE) ToriiOrange else FujiIndigo
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Main Row: Auto-Tektok Toggle | Big Central Voice Orb | Save & Finish
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Tektok Auto-Listen toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (autoTektokEnabled) MatchaGreen.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(
                        1.dp,
                        if (autoTektokEnabled) MatchaGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleAutoTektok)
                        .testTag("kaiwa_toggle_tektok")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Tektok",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (autoTektokEnabled) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (autoTektokEnabled) "Otomatis" else "Manual",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (autoTektokEnabled) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Center: Animated Pulsing Voice Orb
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(92.dp)
                ) {
                    if (isListening || isSenseiSpeaking) {
                        val infiniteTransition = rememberInfiniteTransition(label = "voice_orb_pulse")
                        val idlePulse by infiniteTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.14f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(900, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulse_scale"
                        )
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .scale(if (isListening) animatedRmsScale else idlePulse)
                                .clip(CircleShape)
                                .background(
                                    (if (isListening) ToriiOrange else FujiIndigo).copy(alpha = 0.22f)
                                )
                        )
                    }
                    val orbBrush = when {
                        isListening -> Brush.linearGradient(listOf(ToriiOrange, SakuraCoral))
                        isSenseiSpeaking -> Brush.linearGradient(listOf(FujiIndigo, SoraBlue))
                        !hasMicPermission -> Brush.linearGradient(listOf(KobanGoldDark, ToriiOrange))
                        else -> Brush.linearGradient(listOf(ToriiOrange, FujiIndigo))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(orbBrush)
                            .clickable(enabled = !isAiThinking && !isSavingSession, onClick = onToggleMic)
                            .testTag("kaiwa_voice_orb_button")
                    ) {
                        when {
                            isAiThinking || isSavingSession -> CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            isListening -> Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = "Berhenti mendengarkan",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                            isSenseiSpeaking -> Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = "Potong dan bicara sekarang",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                            !hasMicPermission -> Icon(
                                imageVector = Icons.Filled.MicOff,
                                contentDescription = "Izinkan mikrofon",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Mulai bicara ke Kitsune Sensei",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                // Right: Stop Sensei OR Save Transcript & Memory
                if (isSenseiSpeaking) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = FujiIndigo.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, FujiIndigo.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onStopSenseiSpeech)
                            .testTag("kaiwa_stop_tts_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Jeda",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = FujiIndigo
                            )
                            Text(
                                text = "Suara",
                                style = MaterialTheme.typography.labelSmall,
                                color = FujiIndigo
                            )
                        }
                    }
                } else {
                    val canSave = userTurns > 0 && !sessionSaved && !isSavingSession && !isAiThinking
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            sessionSaved -> MatchaGreen.copy(alpha = 0.16f)
                            canSave -> MatchaGreen
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = canSave, onClick = onSaveAndFinish)
                            .testTag("kaiwa_save_session_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (sessionSaved) "Tersimpan" else "Simpan",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = when {
                                    sessionSaved -> MatchaGreenDark
                                    canSave -> Color.White
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = if (userTurns > 0) "${userTurns}x bicara" else "Transkrip",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    sessionSaved -> MatchaGreenDark
                                    canSave -> Color.White.copy(alpha = 0.9f)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
