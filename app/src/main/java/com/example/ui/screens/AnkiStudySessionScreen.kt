package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.anki.AnkiGrade
import com.example.data.anki.CardSrsProgress
import com.example.data.anki.CardSrsState
import com.example.data.anki.DeckCategory
import com.example.data.anki.FlashcardItem
import com.example.data.audio.rememberJapaneseTtsPlayer
import com.example.ui.components.AnkiCardInfoDialog
import com.example.ui.components.AnkiTopQueueCounters
import com.example.ui.components.AnkiTypeAnswerBox
import com.example.ui.components.AnkiTypeAnswerDiff
import com.example.ui.components.AnkiWhiteboardCanvas
import com.example.ui.components.FuriganaText
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.ankiFlagColor
import com.example.ui.components.ankiFlagName
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SakuraCoralDark
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.ActiveStudySession
import kotlinx.coroutines.delay

@Composable
fun AnkiStudySessionScreen(
    session: ActiveStudySession,
    srsProgress: Map<String, CardSrsProgress>,
    cardFlags: Map<String, Int> = emptyMap(),
    defaultShowFurigana: Boolean,
    defaultShowRomaji: Boolean,
    onRevealAnswer: () -> Unit,
    onGrade: (AnkiGrade) -> Unit,
    onUndo: () -> Unit,
    onToggleReverseMode: () -> Unit,
    onUpdateFrontReadingPreferences: (showFurigana: Boolean, showRomaji: Boolean) -> Unit = { _, _ -> },
    onCycleFlag: (String) -> Unit = {},
    onBuryCard: () -> Unit = {},
    onResetCard: () -> Unit = {},
    onAskAiSensei: (FlashcardItem) -> Unit = {},
    onCramAgain: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val haptic = LocalHapticFeedback.current
    val tts = rememberJapaneseTtsPlayer()

    var showFrontFurigana by remember(defaultShowFurigana) {
        mutableStateOf(defaultShowFurigana)
    }
    var showFrontRomaji by remember(defaultShowRomaji) {
        mutableStateOf(defaultShowRomaji)
    }
    var autoPlayAudio by remember { mutableStateOf(true) }
    var typeAnswerMode by remember { mutableStateOf(false) }
    var whiteboardMode by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCardInfo by remember { mutableStateOf(false) }

    if (session.isFinished) {
        AnkiSessionCompleteScreen(
            session = session,
            onCramAgain = onCramAgain,
            onDone = onClose
        )
        return
    }

    val card = session.currentCard ?: return
    val currentSrs = srsProgress[card.id]
    val activeState = currentSrs?.state ?: CardSrsState.NEW
    val currentFlag = cardFlags[card.id] ?: 0

    var typedAnswer by remember(card.id) { mutableStateOf("") }
    var peekedReading by remember(card.id) { mutableStateOf(false) }
    var elapsedSec by remember(card.id) { mutableIntStateOf(0) }

    // Authentic Anki card timer (ticks while thinking, pauses once answer is revealed)
    LaunchedEffect(card.id, session.isRevealed) {
        if (session.isRevealed) return@LaunchedEffect
        while (true) {
            delay(1_000L)
            elapsedSec += 1
        }
    }

    val speakCardJapanese: (FlashcardItem) -> Unit = { target ->
        val textToSpeak = if (target.reading.isNotBlank() && target.front.length == 1) {
            target.reading
        } else {
            target.front
        }
        tts.speak(textToSpeak, rateOverride = 0.95f)
    }

    // Auto-play Japanese audio on question (JP->ID) or upon reveal (ID->JP)
    LaunchedEffect(card.id, session.isRevealed, session.reverseMode, autoPlayAudio, tts.isReady) {
        if (!autoPlayAudio || !tts.isReady) return@LaunchedEffect
        val shouldSpeak = (!session.reverseMode && !session.isRevealed) ||
            (session.reverseMode && session.isRevealed)
        if (shouldSpeak) speakCardJapanese(card)
    }

    // Live 3-color remaining queue counters (New / Learn / Review)
    val queueNew = session.queue.count { (srsProgress[it.id]?.state ?: CardSrsState.NEW) == CardSrsState.NEW }
    val queueLearning = session.queue.count { srsProgress[it.id]?.state == CardSrsState.LEARNING }
    val queueReview = (session.queue.size - queueNew - queueLearning).coerceAtLeast(0)

    if (showCardInfo) {
        AnkiCardInfoDialog(
            card = card,
            deck = session.deck,
            progress = currentSrs,
            flag = currentFlag,
            onDismiss = { showCardInfo = false }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = computeResponsiveMetrics(maxWidth, maxHeight)
        val useLandscapeSplit = maxWidth >= 640.dp && metrics.isShortHeight
        val isNarrow = maxWidth < 360.dp

        Column(
            modifier = Modifier
                .widthIn(max = metrics.contentMaxWidth)
                .fillMaxSize()
        ) {
            // 1. Clean AnkiDroid-style Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = if (metrics.isShortHeight) 2.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("anki_study_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Tutup sesi belajar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.deck.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnkiTopQueueCounters(
                            newCount = queueNew,
                            learningCount = queueLearning,
                            reviewCount = queueReview,
                            activeState = activeState
                        )
                        val mins = elapsedSec / 60
                        val secs = elapsedSec % 60
                        Text(
                            text = String.format("%d:%02d", mins, secs),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUndo()
                    },
                    enabled = session.canUndo,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("anki_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Urungkan aksi terakhir",
                        tint = if (session.canUndo) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        }
                    )
                }

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleFlag(card.id)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("anki_flag_button")
                ) {
                    Icon(
                        imageVector = if (currentFlag > 0) Icons.Filled.Flag else Icons.Outlined.Flag,
                        contentDescription = "Tandai bendera kartu (${ankiFlagName(currentFlag)})",
                        tint = if (currentFlag > 0) ankiFlagColor(currentFlag) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("anki_more_menu")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Menu opsi Anki",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (typeAnswerMode) "Matikan Mode Ketik" else "Mode Ketik Jawaban") },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Keyboard,
                                    contentDescription = null,
                                    tint = if (typeAnswerMode) SoraBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                typeAnswerMode = !typeAnswerMode
                                showOverflowMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (whiteboardMode) "Tutup Papan Coretan" else "Papan Coretan (Tulis)") },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Draw,
                                    contentDescription = null,
                                    tint = if (whiteboardMode) ToriiOrange else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                whiteboardMode = !whiteboardMode
                                showOverflowMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (session.reverseMode) "Arah: Jepang → Indonesia" else "Balik Arah (ID → JP)") },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.SwapHoriz,
                                    contentDescription = null,
                                    tint = if (session.reverseMode) ToriiOrange else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                onToggleReverseMode()
                                showOverflowMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Furigana") },
                            leadingIcon = {
                                Icon(
                                    if (showFrontFurigana) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = if (showFrontFurigana) ToriiOrange else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = {
                                Checkbox(
                                    checked = showFrontFurigana,
                                    onCheckedChange = null
                                )
                            },
                            onClick = {
                                val next = !showFrontFurigana
                                showFrontFurigana = next
                                onUpdateFrontReadingPreferences(next, showFrontRomaji)
                            },
                            modifier = Modifier.testTag("anki_toggle_furigana")
                        )
                        DropdownMenuItem(
                            text = { Text("Romaji") },
                            leadingIcon = {
                                Icon(
                                    if (showFrontRomaji) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = if (showFrontRomaji) SoraBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = {
                                Checkbox(
                                    checked = showFrontRomaji,
                                    onCheckedChange = null
                                )
                            },
                            onClick = {
                                val next = !showFrontRomaji
                                showFrontRomaji = next
                                onUpdateFrontReadingPreferences(showFrontFurigana, next)
                            },
                            modifier = Modifier.testTag("anki_toggle_romaji")
                        )
                        DropdownMenuItem(
                            text = { Text(if (autoPlayAudio) "Audio Otomatis: Aktif" else "Audio Otomatis: Mati") },
                            leadingIcon = {
                                Icon(
                                    if (autoPlayAudio) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                    contentDescription = null,
                                    tint = if (autoPlayAudio) SoraBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                autoPlayAudio = !autoPlayAudio
                                if (!autoPlayAudio) tts.stop()
                                showOverflowMenu = false
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Tunda Hari Ini (Bury)") },
                            leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null, tint = ToriiOrange) },
                            onClick = {
                                showOverflowMenu = false
                                onBuryCard()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Reset Progres Kartu") },
                            leadingIcon = { Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = SakuraCoral) },
                            onClick = {
                                showOverflowMenu = false
                                onResetCard()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Info Kartu Anki") },
                            leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null, tint = FujiIndigo) },
                            onClick = {
                                showOverflowMenu = false
                                showCardInfo = true
                            }
                        )
                    }
                }
            }

            val animatedMastery by animateFloatAsState(
                targetValue = session.masteryRatio,
                animationSpec = tween(durationMillis = 260),
                label = "anki_mudah_progress"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding, vertical = if (metrics.isShortHeight) 2.dp else 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedMastery },
                    color = SoraBlue,
                    trackColor = SoraBlue.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .testTag("anki_mudah_progress_bar")
                )
                if (!metrics.isShortHeight) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mudah: ${session.easyCount}/${session.totalInSession} • Sisa ${session.remainingCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SoraBlueDark
                        )
                        Text(
                            text = buildString {
                                append("Ulasan: ${session.reviewedCount}x")
                                if (session.reverseMode) append(" • ID→JP")
                                if (typeAnswerMode) append(" • Ketik")
                                if (whiteboardMode) append(" • Tulis")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }

            // 2. Authentic Anki Split Card (Question stays visible at top + <hr id=answer> + Answer below)
            val cardContent: @Composable (Modifier) -> Unit = { cardModifier ->
                Box(modifier = cardModifier) {
                    AnimatedContent(
                        targetState = card.id,
                        transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(90)) },
                        label = "anki_card_transition"
                    ) { _ ->
                        val frontReading = resolveFrontReadingState(
                            card = card,
                            showFrontFurigana = showFrontFurigana,
                            showFrontRomaji = showFrontRomaji,
                            peekedReading = peekedReading,
                            reverseMode = session.reverseMode
                        )
                        AnkiRevealCard(
                            card = card,
                            isRevealed = session.isRevealed,
                            reverseMode = session.reverseMode,
                            showFrontFurigana = frontReading.showFurigana,
                            showFrontRomaji = frontReading.showRomaji,
                            canPeekReading = frontReading.canPeekReading,
                            typeAnswerMode = typeAnswerMode,
                            typedAnswer = typedAnswer,
                            onTypedAnswerChange = { typedAnswer = it },
                            whiteboardMode = whiteboardMode,
                            isCompactHeight = metrics.isShortHeight,
                            srsState = activeState,
                            flag = currentFlag,
                            onPeekReading = { peekedReading = true },
                            onSpeakTerm = { speakCardJapanese(card) },
                            onSpeakExample = {
                                if (card.exampleJp.isNotBlank()) {
                                    tts.speak(card.exampleJp, rateOverride = 0.95f)
                                }
                            },
                            onAskAiSensei = { onAskAiSensei(card) },
                            onTapCard = {
                                if (!session.isRevealed) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRevealAnswer()
                                }
                            }
                        )
                    }
                }
            }

            if (useLandscapeSplit) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    cardContent(Modifier.weight(1.35f).fillMaxHeight())
                    Column(
                        modifier = Modifier.weight(0.75f).fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnkiBottomActionControls(
                            isRevealed = session.isRevealed,
                            currentSrs = currentSrs,
                            cardId = card.id,
                            compact = true,
                            twoByTwoGrid = true,
                            onReveal = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRevealAnswer()
                            },
                            onGrade = { grade ->
                                haptic.performHapticFeedback(
                                    if (grade == AnkiGrade.AGAIN) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                )
                                onGrade(grade)
                            }
                        )
                    }
                }
            } else {
                cardContent(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding)
                )

                Spacer(Modifier.height(if (metrics.isShortHeight) 8.dp else 12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = metrics.horizontalPadding,
                            vertical = if (metrics.isShortHeight) 6.dp else 10.dp
                        )
                ) {
                    AnkiBottomActionControls(
                        isRevealed = session.isRevealed,
                        currentSrs = currentSrs,
                        cardId = card.id,
                        compact = isNarrow,
                        twoByTwoGrid = false,
                        onReveal = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRevealAnswer()
                        },
                        onGrade = { grade ->
                            haptic.performHapticFeedback(
                                if (grade == AnkiGrade.AGAIN) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                            )
                            onGrade(grade)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AnkiBottomActionControls(
    isRevealed: Boolean,
    currentSrs: CardSrsProgress?,
    cardId: String,
    compact: Boolean,
    twoByTwoGrid: Boolean,
    onReveal: () -> Unit,
    onGrade: (AnkiGrade) -> Unit
) {
    if (!isRevealed) {
        Tactile3DButton(
            text = "Tampilkan Jawaban",
            onClick = onReveal,
            containerColor = SoraBlue,
            shadowColor = SoraBlueDark,
            modifier = Modifier.fillMaxWidth(),
            testTag = "anki_show_answer_button"
        )
    } else if (twoByTwoGrid) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnkiGradeButton(
                    grade = AnkiGrade.AGAIN,
                    intervalLabel = "Ulang cepat",
                    containerColor = SakuraCoral,
                    shadowColor = SakuraCoralDark,
                    compact = true,
                    onClick = { onGrade(AnkiGrade.AGAIN) },
                    modifier = Modifier.weight(1f).testTag("anki_grade_again")
                )
                AnkiGradeButton(
                    grade = AnkiGrade.HARD,
                    intervalLabel = "Ulang lagi",
                    containerColor = ToriiOrange,
                    shadowColor = ToriiOrangeDark,
                    compact = true,
                    onClick = { onGrade(AnkiGrade.HARD) },
                    modifier = Modifier.weight(1f).testTag("anki_grade_hard")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnkiGradeButton(
                    grade = AnkiGrade.GOOD,
                    intervalLabel = "Ulang nanti",
                    containerColor = MatchaGreen,
                    shadowColor = MatchaGreenDark,
                    compact = true,
                    onClick = { onGrade(AnkiGrade.GOOD) },
                    modifier = Modifier.weight(1f).testTag("anki_grade_good")
                )
                AnkiGradeButton(
                    grade = AnkiGrade.EASY,
                    intervalLabel = "Selesai ✓",
                    containerColor = SoraBlue,
                    shadowColor = SoraBlueDark,
                    compact = true,
                    onClick = { onGrade(AnkiGrade.EASY) },
                    modifier = Modifier.weight(1f).testTag("anki_grade_easy")
                )
            }
            Text(
                text = "Kartu berulang sampai dipilih Mudah",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
            ) {
                AnkiGradeButton(
                    grade = AnkiGrade.AGAIN,
                    intervalLabel = "Ulang cepat",
                    containerColor = SakuraCoral,
                    shadowColor = SakuraCoralDark,
                    compact = compact,
                    onClick = { onGrade(AnkiGrade.AGAIN) },
                    modifier = Modifier.weight(1f).testTag("anki_grade_again")
                )
                AnkiGradeButton(
                    grade = AnkiGrade.HARD,
                    intervalLabel = "Ulang lagi",
                    containerColor = ToriiOrange,
                    shadowColor = ToriiOrangeDark,
                    compact = compact,
                    onClick = { onGrade(AnkiGrade.HARD) },
                    modifier = Modifier.weight(1f).testTag("anki_grade_hard")
                )
                AnkiGradeButton(
                    grade = AnkiGrade.GOOD,
                    intervalLabel = "Ulang nanti",
                    containerColor = MatchaGreen,
                    shadowColor = MatchaGreenDark,
                    compact = compact,
                    onClick = { onGrade(AnkiGrade.GOOD) },
                    modifier = Modifier.weight(1f).testTag("anki_grade_good")
                )
                AnkiGradeButton(
                    grade = AnkiGrade.EASY,
                    intervalLabel = "Selesai ✓",
                    containerColor = SoraBlue,
                    shadowColor = SoraBlueDark,
                    compact = compact,
                    onClick = { onGrade(AnkiGrade.EASY) },
                    modifier = Modifier.weight(1f).testTag("anki_grade_easy")
                )
            }
            Text(
                text = "Sesi selesai setelah semua kartu dipilih Mudah",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Authentic AnkiDroid card layout: keeps the Question visible at the top and reveals
 * the Answer cleanly below a horizontal `<hr id=answer>` divider — no disorienting 3D flip.
 */
internal data class FrontReadingState(
    val showFurigana: Boolean,
    val showRomaji: Boolean,
    val canPeekReading: Boolean
)

internal fun resolveFrontReadingState(
    card: FlashcardItem,
    showFrontFurigana: Boolean,
    showFrontRomaji: Boolean,
    peekedReading: Boolean,
    reverseMode: Boolean
): FrontReadingState {
    val hasCardFurigana = card.reading.isNotBlank() &&
        card.reading != card.front &&
        card.category != DeckCategory.KANJI
    val hasCardRomaji = card.romaji.isNotBlank() &&
        card.category != DeckCategory.KANA
    return FrontReadingState(
        showFurigana = (showFrontFurigana || peekedReading) && hasCardFurigana,
        showRomaji = (showFrontRomaji || peekedReading) && hasCardRomaji,
        canPeekReading = !peekedReading && !reverseMode &&
            ((!showFrontFurigana && hasCardFurigana) || (!showFrontRomaji && hasCardRomaji))
    )
}

@Composable
private fun AnkiRevealCard(
    card: FlashcardItem,
    isRevealed: Boolean,
    reverseMode: Boolean,
    showFrontFurigana: Boolean,
    showFrontRomaji: Boolean,
    canPeekReading: Boolean,
    typeAnswerMode: Boolean,
    typedAnswer: String,
    onTypedAnswerChange: (String) -> Unit,
    whiteboardMode: Boolean,
    isCompactHeight: Boolean,
    srsState: CardSrsState,
    flag: Int,
    onPeekReading: () -> Unit,
    onSpeakTerm: () -> Unit,
    onSpeakExample: () -> Unit,
    onAskAiSensei: () -> Unit,
    onTapCard: () -> Unit
) {
    val scrollState = rememberScrollState()

    LaunchedEffect(card.id) {
        scrollState.scrollTo(0)
    }
    LaunchedEffect(card.id, isRevealed) {
        if (isRevealed) {
            delay(80L)
            scrollState.animateScrollTo(scrollState.maxValue.coerceAtMost(320))
        }
    }

    val borderColor = when {
        flag > 0 -> ankiFlagColor(flag).copy(alpha = 0.7f)
        isRevealed -> MatchaGreen.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.6.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .clickable(enabled = !isRevealed && !whiteboardMode && !typeAnswerMode, onClick = onTapCard)
            .testTag("anki_flashcard_surface")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = if (isCompactHeight) 16.dp else 22.dp, vertical = if (isCompactHeight) 14.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header Chips (Tag + Flag + SRS State)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ToriiOrange.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = card.tag.ifBlank { card.category.labelId },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ToriiOrange,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (flag > 0) {
                        val fc = ankiFlagColor(flag)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = fc.copy(alpha = 0.16f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = ankiFlagName(flag),
                                tint = fc,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .size(14.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                SrsStateChip(srsState)
            }

            // QUESTION SECTION (always stays visible, just like Anki!)
            Spacer(Modifier.height(if (isRevealed) 2.dp else 18.dp))

            if (!reverseMode) {
                val frontFontSize = when {
                    card.front.length <= 2 -> if (isRevealed || isCompactHeight) 56.sp else 80.sp
                    card.front.length <= 5 -> if (isRevealed || isCompactHeight) 34.sp else 44.sp
                    card.front.length <= 10 -> if (isRevealed || isCompactHeight) 24.sp else 30.sp
                    else -> if (isRevealed || isCompactHeight) 19.sp else 23.sp
                }
                FuriganaText(
                    text = card.front,
                    reading = card.reading,
                    showFurigana = showFrontFurigana,
                    textStyle = MaterialTheme.typography.displayLarge.copy(
                        fontSize = frontFontSize,
                        lineHeight = frontFontSize * 1.16f,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    textColor = MaterialTheme.colorScheme.onSurface,
                    furiganaColor = ToriiOrange,
                    modifier = Modifier.fillMaxWidth()
                )

                if (showFrontRomaji) {
                    Text(
                        text = card.romaji,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Audio & Peek Reading pills on Front
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SoraBlue.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onSpeakTerm)
                            .testTag("anki_front_audio_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = "Dengarkan suara", tint = SoraBlue, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Dengar",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = SoraBlue
                            )
                        }
                    }

                    if (!isRevealed && canPeekReading) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onPeekReading)
                                .testTag("anki_peek_reading_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Visibility,
                                    contentDescription = "Intip cara baca",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Intip Bacaan",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Apa bahasa Jepangnya?",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = card.meaningId,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }

            // Optional Anki Type-in Answer box before reveal
            if (typeAnswerMode && !isRevealed) {
                AnkiTypeAnswerBox(
                    value = typedAnswer,
                    onValueChange = onTypedAnswerChange,
                    placeholder = if (reverseMode) "Ketik hiragana/romaji/kanji..." else "Ketik arti bahasa Indonesia...",
                    onSubmit = onTapCard
                )
            }

            // Optional AnkiDroid Whiteboard for Kanji/Kana writing practice
            if (whiteboardMode) {
                AnkiWhiteboardCanvas(cardKey = card.id)
            }

            // Subtle tap hint while waiting to reveal
            if (!isRevealed) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (whiteboardMode || typeAnswerMode) {
                            "Tekan Tampilkan Jawaban di bawah"
                        } else {
                            "Ketuk kartu untuk melihat jawaban"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }

            // ANSWER SECTION (Anki <hr id=answer> + Full Reveal below question)
            AnimatedVisibility(
                visible = isRevealed,
                enter = expandVertically(tween(220)) + fadeIn(tween(180))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Iconic Anki <hr id=answer> divider
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = MatchaGreen.copy(alpha = 0.5f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MatchaGreen.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "JAWABAN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                ),
                                color = MatchaGreenDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = MatchaGreen.copy(alpha = 0.5f)
                        )
                    }

                    // Type-in Answer diff if user typed something
                    if (typeAnswerMode && typedAnswer.isNotBlank()) {
                        val expectedOptions = if (reverseMode) {
                            listOf(card.front, card.reading, card.romaji)
                        } else {
                            listOf(card.meaningId)
                        }
                        AnkiTypeAnswerDiff(typed = typedAnswer, expectedOptions = expectedOptions)
                    }

                    // Answer Core Content
                    if (reverseMode) {
                        val backJpSize = if (card.front.length <= 2) 56.sp else 30.sp
                        Text(
                            text = card.front,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = backJpSize,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = card.meaningId,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Full Reading + Romaji line
                    val readingLine = listOf(card.reading, card.romaji)
                        .filter { it.isNotBlank() && it != card.front }
                        .joinToString("  •  ")
                    if (readingLine.isNotBlank()) {
                        Text(
                            text = readingLine,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ToriiOrange,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Action Pills on Answer (Audio in Reverse Mode + AI Sensei + Strokes)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (reverseMode) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SoraBlue.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onSpeakTerm)
                                    .testTag("anki_back_audio_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Filled.VolumeUp, contentDescription = "Putar suara", tint = SoraBlue, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Putar Suara",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SoraBlue
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = FujiIndigo.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, FujiIndigo.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onAskAiSensei)
                                .testTag("anki_back_ai_sensei_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = "Tanya AI Sensei", tint = FujiIndigo, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Tanya AI Sensei",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = FujiIndigo
                                )
                            }
                        }

                        if (card.strokes > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "${card.strokes} goresan",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Kanji Onyomi & Kunyomi
                    if (card.onyomi.isNotBlank() || card.kunyomi.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (card.onyomi.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = FujiIndigo.copy(alpha = 0.11f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Onyomi (音読み)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FujiIndigo
                                        )
                                        Text(
                                            text = card.onyomi,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            if (card.kunyomi.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SoraBlue.copy(alpha = 0.11f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Kunyomi (訓読み)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SoraBlueDark
                                        )
                                        Text(
                                            text = card.kunyomi,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Example Sentence Box
                    if (card.exampleJp.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Contoh Pemakaian",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SoraBlue
                                    )
                                    IconButton(
                                        onClick = onSpeakExample,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VolumeUp,
                                            contentDescription = "Putar contoh kalimat",
                                            tint = SoraBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = card.exampleJp,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (card.exampleReading.isNotBlank()) {
                                    Text(
                                        text = card.exampleReading,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ToriiOrange
                                    )
                                }
                                if (card.exampleId.isNotBlank()) {
                                    Text(
                                        text = card.exampleId,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Mnemonic / Note Box
                    if (card.noteId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = KobanGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, KobanGold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lightbulb,
                                    contentDescription = null,
                                    tint = KobanGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = card.noteId,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SrsStateChip(state: CardSrsState) {
    val (label, color) = when (state) {
        CardSrsState.NEW -> "Baru" to SoraBlue
        CardSrsState.LEARNING -> "Belajar" to SakuraCoral
        CardSrsState.REVIEW -> "Ulasan" to MatchaGreen
        CardSrsState.MASTERED -> "Matang" to FujiIndigo
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AnkiGradeButton(
    grade: AnkiGrade,
    intervalLabel: String,
    containerColor: Color,
    shadowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Box(
        modifier = modifier
            .height(if (compact) 58.dp else 66.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(shadowColor)
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = intervalLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = grade.labelId,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = if (compact) 12.sp else 14.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AnkiSessionCompleteScreen(
    session: ActiveStudySession,
    onCramAgain: () -> Unit,
    onDone: () -> Unit
) {
    val accuracy = if (session.reviewedCount > 0) {
        ((session.rememberedCount * 100f) / session.reviewedCount).toInt()
    } else 100

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Sesi selesai",
            tint = MatchaGreen,
            modifier = Modifier.size(76.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Semua Kartu Mudah!",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${session.deck.title}\nSeluruh kartu sudah kamu kuasai dengan status Mudah.",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SessionStatBox("Mudah", "${session.easyCount}", SoraBlue, Modifier.weight(1f))
            SessionStatBox("Total Ulas", "${session.reviewedCount}x", MatchaGreen, Modifier.weight(1f))
            SessionStatBox("XP", "+${session.xpEarned}", ToriiOrange, Modifier.weight(1f))
        }

        Spacer(Modifier.height(28.dp))

        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Tactile3DButton(
                text = "Kembali ke Daftar Deck",
                onClick = onDone,
                containerColor = MatchaGreen,
                shadowColor = MatchaGreenDark,
                modifier = Modifier.fillMaxWidth(),
                testTag = "anki_session_done_button"
            )
            Tactile3DButton(
                text = "Ulas Lagi (Mode Acak)",
                onClick = onCramAgain,
                leadingIcon = Icons.Filled.Shuffle,
                containerColor = SoraBlue,
                shadowColor = SoraBlueDark,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SessionStatBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.2.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
