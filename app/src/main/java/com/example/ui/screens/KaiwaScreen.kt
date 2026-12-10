package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.computeResponsiveMetrics
import com.example.R
import com.example.data.audio.VoiceAudioRecorder
import com.example.data.curriculum.IrodoriCatalog
import com.example.data.curriculum.IrodoriPhrase
import com.example.data.curriculum.KaiwaScenario
import com.example.data.firebase.UserProfile
import com.example.ui.components.JapaneseAudioRow
import com.example.ui.components.LiquidGlassBarContentClearance
import com.example.ui.components.ScoreBadge
import com.example.ui.components.TactileCard
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.MatchaGreenSoft
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SakuraCoralSoft
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.SoraBlueSoft
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.ToriiOrangeSoft
import com.example.ui.viewmodel.PronunciationUiState
import com.example.ui.viewmodel.RoleplayMessage
import com.example.ui.viewmodel.RoleplayUiState

@Composable
fun KaiwaScreen(
    profile: UserProfile,
    pronunciationState: PronunciationUiState,
    roleplayState: RoleplayUiState,
    onSelectPhrase: (IrodoriPhrase) -> Unit,
    onPronunciationRecordingChange: (Boolean) -> Unit,
    onPronunciationAudioReady: (ByteArray) -> Unit,
    onPronunciationError: (String) -> Unit,
    onSelectScenario: (KaiwaScenario) -> Unit,
    onRoleplayRecordingChange: (Boolean) -> Unit,
    onSendRoleplayText: (String) -> Unit,
    onSendRoleplayAudio: (ByteArray) -> Unit,
    onRoleplayError: (String) -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    hasNativeAudioSource: Boolean = false,
    onPlayShadowingLine: (trackKey: String, japaneseText: String, speed: Float) -> Unit = { _, jp, spd -> onPlayAudio(jp, spd < 0.85f) },
    onStopAudio: () -> Unit = {},
    onCompleteShadowingTrack: (trackTitle: String) -> Unit = {},
    scrollToTopTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val recorder = remember(context) { VoiceAudioRecorder(context) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Pengucapan, 1 = Roleplay, 2 = Shadowing
    var pendingRecordAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    DisposableEffect(Unit) {
        onDispose { recorder.stopAndDiscard() }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingRecordAction?.invoke()
        } else {
            val msg = "Izin mikrofon diperlukan untuk merekam suara Kaiwa. Kamu masih bisa membalas dengan teks di mode Roleplay."
            if (selectedTab == 0) onPronunciationError(msg) else onRoleplayError(msg)
        }
        pendingRecordAction = null
    }

    fun requestMicAndRun(action: () -> Unit) {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            action()
        } else {
            pendingRecordAction = action
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val catalogVersion by IrodoriCatalog.catalogVersion.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val metrics = computeResponsiveMetrics(maxWidth, maxHeight)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header & Mode Switcher
            Column(
                modifier = Modifier
                    .widthIn(max = metrics.contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kitsune_sensei_1796776861607),
                        contentDescription = "Kitsune Sensei Kaiwa",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(2.dp, SoraBlue, CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Latihan Kaiwa (会話)",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Transkripsi suara & Roleplay cepat bersama Kitsune Sensei",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = {
                            recorder.stopAndDiscard()
                            onStopAudio()
                            onRoleplayRecordingChange(false)
                            selectedTab = 0
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        icon = { Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("kaiwa_tab_pronunciation")
                    ) {
                        Text("Ucap", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = {
                            recorder.stopAndDiscard()
                            onStopAudio()
                            onPronunciationRecordingChange(false)
                            selectedTab = 1
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        icon = { Icon(Icons.Filled.ChatBubble, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("kaiwa_tab_roleplay")
                    ) {
                        Text("Roleplay", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = {
                            recorder.stopAndDiscard()
                            onPronunciationRecordingChange(false)
                            onRoleplayRecordingChange(false)
                            selectedTab = 2
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                        icon = { Icon(Icons.Filled.Headphones, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("kaiwa_tab_shadowing")
                    ) {
                        Text("Shadow", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        when (selectedTab) {
            0 -> PronunciationDrillSection(
                profile = profile,
                state = pronunciationState,
                onSelectPhrase = {
                    recorder.stopAndDiscard()
                    onPronunciationRecordingChange(false)
                    onSelectPhrase(it)
                },
                onToggleRecord = {
                    if (pronunciationState.isRecording) {
                        val res = recorder.stopAndReadBytes()
                        res.fold(
                            onSuccess = { bytes -> onPronunciationAudioReady(bytes) },
                            onFailure = { err -> onPronunciationError(err.localizedMessage ?: "Gagal membaca rekaman.") }
                        )
                    } else {
                        requestMicAndRun {
                            val startRes = recorder.startRecording()
                            startRes.fold(
                                onSuccess = { onPronunciationRecordingChange(true) },
                                onFailure = { err -> onPronunciationError(err.localizedMessage ?: "Mikrofon tidak tersedia.") }
                            )
                        }
                    }
                },
                onPlayAudio = onPlayAudio,
                scrollToTopTrigger = scrollToTopTrigger,
                modifier = Modifier.weight(1f)
            )

            1 -> RoleplaySenseiSection(
                profile = profile,
                state = roleplayState,
                onSelectScenario = {
                    recorder.stopAndDiscard()
                    onRoleplayRecordingChange(false)
                    onSelectScenario(it)
                },
                onSendText = onSendRoleplayText,
                onToggleRecord = {
                    if (roleplayState.isRecording) {
                        val res = recorder.stopAndReadBytes()
                        res.fold(
                            onSuccess = { bytes -> onSendRoleplayAudio(bytes) },
                            onFailure = { err -> onRoleplayError(err.localizedMessage ?: "Gagal membaca rekaman.") }
                        )
                    } else {
                        requestMicAndRun {
                            val startRes = recorder.startRecording()
                            startRes.fold(
                                onSuccess = { onRoleplayRecordingChange(true) },
                                onFailure = { err -> onRoleplayError(err.localizedMessage ?: "Mikrofon tidak tersedia.") }
                            )
                        }
                    }
                },
                onPlayAudio = onPlayAudio,
                scrollToTopTrigger = scrollToTopTrigger,
                modifier = Modifier.weight(1f)
            )

            else -> ShadowingSection(
                profile = profile,
                hasNativeAudioSource = hasNativeAudioSource,
                onPlayTrackLine = onPlayShadowingLine,
                onStopAudio = onStopAudio,
                onCompleteShadowingTrack = onCompleteShadowingTrack,
                scrollToTopTrigger = scrollToTopTrigger,
                modifier = Modifier.weight(1f)
            )
        }
    }
    }
}

@Composable
private fun PronunciationDrillSection(
    profile: UserProfile,
    state: PronunciationUiState,
    onSelectPhrase: (IrodoriPhrase) -> Unit,
    onToggleRecord: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    scrollToTopTrigger: Int,
    modifier: Modifier = Modifier
) {
    val phrase = state.selectedPhrase
    val scrollState = rememberScrollState()
    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (state.isRecording) 1.14f else 1.0f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "mic_pulse_scale"
    )

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            scrollState.animateScrollTo(0)
        }
    }

    Column(
        modifier = modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Pilih Frasa Irodori (Starter, A1, A2):",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val phrases = remember { IrodoriCatalog.allPhrases() }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            items(phrases, key = { it.id }) { item ->
                FilterChip(
                    selected = item.id == phrase.id,
                    onClick = { onSelectPhrase(item) },
                    label = { Text(item.japanese, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ToriiOrangeSoft,
                        selectedLabelColor = ToriiOrangeDark
                    )
                )
            }
        }

        // Target Phrase Card
        TactileCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SoraBlueSoft
                ) {
                    Text(
                        text = "Peran: ${phrase.speakerRole}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SoraBlueDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "+15 XP",
                    style = MaterialTheme.typography.labelMedium,
                    color = MatchaGreenDark
                )
            }

            Spacer(Modifier.height(12.dp))

            JapaneseAudioRow(
                japanese = phrase.japanese,
                furigana = phrase.furigana,
                romaji = phrase.romaji,
                showFurigana = profile.showFurigana,
                showRomaji = profile.showRomaji,
                onPlayNormal = { onPlayAudio(phrase.furigana.ifBlank { phrase.japanese }, false) },
                onPlaySlow = { onPlayAudio(phrase.furigana.ifBlank { phrase.japanese }, true) }
            )

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Spacer(Modifier.height(10.dp))

            Text(
                text = "Arti: ${phrase.indonesian}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = phrase.usageNoteId,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Microphone Action Zone
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .scale(pulseScale)
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            state.isAnalyzing -> MaterialTheme.colorScheme.surfaceVariant
                            state.isRecording -> SakuraCoral
                            else -> ToriiOrange
                        }
                    )
                    .border(
                        width = 4.dp,
                        color = if (state.isRecording) SakuraCoral.copy(alpha = 0.35f) else ToriiOrange.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
                    .clickable(enabled = !state.isAnalyzing, onClick = onToggleRecord)
                    .testTag("pronunciation_mic_button")
            ) {
                when {
                    state.isAnalyzing -> CircularProgressIndicator(
                        color = ToriiOrange,
                        modifier = Modifier.size(36.dp)
                    )
                    state.isRecording -> Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = "Hentikan rekaman",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Mulai rekam suara",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = when {
                    state.isAnalyzing -> "Kitsune Sensei sedang mentranskripsi & menilai suaramu..."
                    state.isRecording -> "Sedang merekam... Ketuk lagi jika sudah selesai bicara"
                    else -> "Ketuk mikrofon lalu ucapkan frasa di atas"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isRecording) SakuraCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        // Error Banner
        if (state.errorMessage != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SakuraCoralSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SakuraCoral,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Pronunciation Evaluation Result Card
        val eval = state.result
        if (eval != null) {
            TactileCard(
                containerColor = if (eval.score >= 80) MatchaGreenSoft else ToriiOrangeSoft,
                borderColor = if (eval.score >= 80) MatchaGreen else ToriiOrange
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (eval.score >= 80) MatchaGreenDark else ToriiOrangeDark,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Hasil Transkripsi AI",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    ScoreBadge(score = eval.score)
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Terdeteksi: ${eval.transcribedJapanese}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Romaji: ${eval.transcribedRomaji}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(8.dp))
                Text(
                    text = eval.praiseOrTipId,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tips Kitsune: ${eval.improvementFocusId}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ToriiOrangeDark
                )
            }
        }

        Spacer(
            Modifier
                .navigationBarsPadding()
                .height(LiquidGlassBarContentClearance)
        )
    }
}

@Composable
private fun RoleplaySenseiSection(
    profile: UserProfile,
    state: RoleplayUiState,
    onSelectScenario: (KaiwaScenario) -> Unit,
    onSendText: (String) -> Unit,
    onToggleRecord: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    scrollToTopTrigger: Int,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.animateScrollToItem(0)
        }
    }

    Column(
        modifier = modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
    ) {
        // Scenario Selector Bar
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(IrodoriCatalog.kaiwaScenarios, key = { it.id }) { sc ->
                FilterChip(
                    selected = sc.id == state.selectedScenario.id,
                    onClick = { onSelectScenario(sc) },
                    label = { Text(sc.titleId, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SoraBlueSoft,
                        selectedLabelColor = SoraBlueDark
                    )
                )
            }
        }

        // Chat feed runs full height behind both the floating input dock and Liquid Glass navbar
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 224.dp + navBarBottom
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item(key = "scenario_context") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Skenario: ${state.selectedScenario.subtitleId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            items(state.messages, key = { it.id }) { msg ->
                RoleplayBubble(
                    msg = msg,
                    showFurigana = profile.showFurigana,
                    showRomaji = profile.showRomaji,
                    onPlayAudio = { onPlayAudio(msg.furigana.ifBlank { msg.japanese }, false) }
                )
            }

            if (state.isSending) {
                item(key = "loading_reply") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = SoraBlue
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Kitsune Sensei sedang mengetik balasan...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (state.errorMessage != null) {
                item(key = "roleplay_error") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SakuraCoralSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = SakuraCoral,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

            // Floating Quick Reply Chips + Input Dock positioned cleanly above the Liquid Glass bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 78.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.selectedScenario.quickReplies.forEach { chip ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ToriiOrangeSoft,
                            border = BorderStroke(1.dp, ToriiOrange.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable(enabled = !state.isSending) {
                                onSendText(chip.japanese)
                            }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Text(
                                    text = chip.japanese,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ToriiOrangeDark
                                )
                                Text(
                                    text = chip.indonesian,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    tonalElevation = 2.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onToggleRecord,
                            enabled = !state.isSending,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (state.isRecording) SakuraCoral else SoraBlue)
                                .testTag("roleplay_mic_button")
                        ) {
                            Icon(
                                imageVector = if (state.isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = if (state.isRecording) "Kirim rekaman suara" else "Bicara ke AI Sensei",
                                tint = Color.White
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    if (state.isRecording) "Merekam suara... ketuk Stop untuk kirim"
                                    else "Ketik bahasa Jepang atau rekam suara..."
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("roleplay_text_input")
                        )

                        IconButton(
                            onClick = {
                                if (inputText.isNotBlank()) {
                                    onSendText(inputText)
                                    inputText = ""
                                }
                            },
                            enabled = inputText.isNotBlank() && !state.isSending,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (inputText.isNotBlank()) ToriiOrange else MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("roleplay_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Kirim pesan",
                                tint = if (inputText.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleplayBubble(
    msg: RoleplayMessage,
    showFurigana: Boolean,
    showRomaji: Boolean,
    onPlayAudio: () -> Unit
) {
    val alignment = if (msg.fromSensei) Alignment.Start else Alignment.End
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (msg.fromSensei) 4.dp else 18.dp,
                bottomEnd = if (msg.fromSensei) 18.dp else 4.dp
            ),
            color = if (msg.fromSensei) MaterialTheme.colorScheme.surface else ToriiOrange,
            border = if (msg.fromSensei) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null,
            modifier = Modifier.widthIn(max = 440.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (msg.fromSensei) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Kitsune Sensei",
                            style = MaterialTheme.typography.labelMedium,
                            color = SoraBlueDark
                        )
                        IconButton(
                            onClick = onPlayAudio,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Putar suara Kitsune Sensei",
                                tint = SoraBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (showFurigana && msg.furigana.isNotBlank() && msg.furigana != msg.japanese) {
                        Text(
                            text = msg.furigana,
                            style = MaterialTheme.typography.labelSmall,
                            color = ToriiOrange
                        )
                    }
                }

                Text(
                    text = msg.japanese,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (msg.fromSensei) MaterialTheme.colorScheme.onSurface else Color.White
                )

                if (msg.fromSensei) {
                    if (showRomaji && msg.romaji.isNotBlank()) {
                        Text(
                            text = msg.romaji,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (msg.indonesian.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = msg.indonesian,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (msg.feedbackId.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MatchaGreenSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tips: ${msg.feedbackId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MatchaGreenDark,
                                    modifier = Modifier.weight(1f)
                                )
                                if (msg.score != null) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${msg.score}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MatchaGreenDark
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
