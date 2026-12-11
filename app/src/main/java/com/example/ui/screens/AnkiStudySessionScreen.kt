package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.anki.AnkiGrade
import com.example.data.anki.AnkiSrsEngine
import com.example.data.anki.CardSrsProgress
import com.example.data.anki.CardSrsState
import com.example.data.anki.DeckCategory
import com.example.data.anki.FlashcardItem
import com.example.ui.components.Tactile3DButton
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

@Composable
fun AnkiStudySessionScreen(
    session: ActiveStudySession,
    srsProgress: Map<String, CardSrsProgress>,
    defaultShowFurigana: Boolean,
    defaultShowRomaji: Boolean,
    onRevealAnswer: () -> Unit,
    onGrade: (AnkiGrade) -> Unit,
    onUndo: () -> Unit,
    onToggleReverseMode: () -> Unit,
    onCramAgain: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val haptic = LocalHapticFeedback.current
    var showFurigana by remember(defaultShowFurigana) { mutableStateOf(defaultShowFurigana) }
    var showRomaji by remember(defaultShowRomaji) { mutableStateOf(defaultShowRomaji) }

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

    // Live 3-color remaining queue counters (just like Anki's top bar)
    val queueNew = session.queue.count { (srsProgress[it.id]?.state ?: CardSrsState.NEW) == CardSrsState.NEW }
    val queueLearning = session.queue.count { srsProgress[it.id]?.state == CardSrsState.LEARNING }
    val queueReview = (session.queue.size - queueNew - queueLearning).coerceAtLeast(0)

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
            // 1. Anki Study Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = if (metrics.isShortHeight) 2.dp else 6.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 6.dp else 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$queueNew baru",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = SoraBlue
                        )
                        Text(
                            text = "$queueLearning belajar",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ToriiOrange
                        )
                        Text(
                            text = "$queueReview ulas",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MatchaGreen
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
                        contentDescription = "Urungkan penilaian terakhir",
                        tint = if (session.canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    )
                }

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleReverseMode()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("anki_reverse_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = "Balik arah JP/ID",
                        tint = if (session.reverseMode) ToriiOrange else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        showFurigana = !showFurigana
                        showRomaji = showFurigana
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (showFurigana) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = "Tampilkan/sembunyikan petunjuk baca",
                        tint = if (showFurigana) SoraBlue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!metrics.isShortHeight) {
                // Mode indicator pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (session.reverseMode) "Mode: Indonesia → Jepang" else "Mode: Jepang → Indonesia",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Diulas: ${session.reviewedCount} • Sisa: ${session.queue.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            val cardContent: @Composable (Modifier) -> Unit = { cardModifier ->
                Box(modifier = cardModifier) {
                    AnimatedContent(
                        targetState = card.id,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                        label = "anki_card_transition"
                    ) { _ ->
                        AnkiFlipCard(
                            card = card,
                            isRevealed = session.isRevealed,
                            reverseMode = session.reverseMode,
                            showFurigana = showFurigana,
                            showRomaji = showRomaji,
                            isCompactHeight = metrics.isShortHeight,
                            srsState = currentSrs?.state ?: CardSrsState.NEW,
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
                // Ergonomic split view for landscape phones: card on left, actions on right
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    cardContent(
                        Modifier
                            .weight(1.3f)
                            .fillMaxHeight()
                    )

                    Column(
                        modifier = Modifier
                            .weight(0.75f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (!session.isRevealed) {
                            Tactile3DButton(
                                text = "Tampilkan Jawaban",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRevealAnswer()
                                },
                                containerColor = SoraBlue,
                                shadowColor = SoraBlueDark,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "anki_show_answer_button"
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AnkiGradeButton(
                                        grade = AnkiGrade.AGAIN,
                                        intervalLabel = AnkiSrsEngine.previewIntervalLabel(currentSrs, card.id, AnkiGrade.AGAIN),
                                        containerColor = SakuraCoral,
                                        shadowColor = SakuraCoralDark,
                                        compact = true,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onGrade(AnkiGrade.AGAIN)
                                        },
                                        modifier = Modifier.weight(1f).testTag("anki_grade_again")
                                    )
                                    AnkiGradeButton(
                                        grade = AnkiGrade.HARD,
                                        intervalLabel = AnkiSrsEngine.previewIntervalLabel(currentSrs, card.id, AnkiGrade.HARD),
                                        containerColor = ToriiOrange,
                                        shadowColor = ToriiOrangeDark,
                                        compact = true,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onGrade(AnkiGrade.HARD)
                                        },
                                        modifier = Modifier.weight(1f).testTag("anki_grade_hard")
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AnkiGradeButton(
                                        grade = AnkiGrade.GOOD,
                                        intervalLabel = AnkiSrsEngine.previewIntervalLabel(currentSrs, card.id, AnkiGrade.GOOD),
                                        containerColor = MatchaGreen,
                                        shadowColor = MatchaGreenDark,
                                        compact = true,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onGrade(AnkiGrade.GOOD)
                                        },
                                        modifier = Modifier.weight(1f).testTag("anki_grade_good")
                                    )
                                    AnkiGradeButton(
                                        grade = AnkiGrade.EASY,
                                        intervalLabel = AnkiSrsEngine.previewIntervalLabel(currentSrs, card.id, AnkiGrade.EASY),
                                        containerColor = SoraBlue,
                                        shadowColor = SoraBlueDark,
                                        compact = true,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onGrade(AnkiGrade.EASY)
                                        },
                                        modifier = Modifier.weight(1f).testTag("anki_grade_easy")
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Standard vertical study layout (portrait phones & tablets)
                cardContent(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding)
                )

                Spacer(Modifier.height(if (metrics.isShortHeight) 8.dp else 14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding, vertical = if (metrics.isShortHeight) 6.dp else 12.dp)
                ) {
                    if (!session.isRevealed) {
                        Tactile3DButton(
                            text = "Tampilkan Jawaban",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRevealAnswer()
                            },
                            containerColor = SoraBlue,
                            shadowColor = SoraBlueDark,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "anki_show_answer_button"
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 5.dp else 8.dp)
                        ) {
                            AnkiGradeButton(
                                grade = AnkiGrade.AGAIN,
                                intervalLabel = AnkiSrsEngine.previewIntervalLabel(currentSrs, card.id, AnkiGrade.AGAIN),
                                containerColor = SakuraCoral,
                                shadowColor = SakuraCoralDark,
                                compact = isNarrow,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onGrade(AnkiGrade.AGAIN)
                                },
                                modifier = Modifier.weight(1f).testTag("anki_grade_again")
                            )
                            AnkiGradeButton(
                                grade = AnkiGrade.HARD,
                                intervalLabel = AnkiSrsEngine.previewIntervalLabel(currentSrs, card.id, AnkiGrade.HARD),
                                containerColor = ToriiOrange,
                                shadowColor = ToriiOrangeDark,
                                compact = isNarrow,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onGrade(AnkiGrade.HARD)
                                },
                                modifier = Modifier.weight(1f).testTag("anki_grade_hard")
                            )
                            AnkiGradeButton(
                                grade = AnkiGrade.GOOD,
                                intervalLabel = AnkiSrsEngine.previewIntervalLabel(currentSrs, card.id, AnkiGrade.GOOD),
                                containerColor = MatchaGreen,
                                shadowColor = MatchaGreenDark,
                                compact = isNarrow,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onGrade(AnkiGrade.GOOD)
                                },
                                modifier = Modifier.weight(1f).testTag("anki_grade_good")
                            )
                            AnkiGradeButton(
                                grade = AnkiGrade.EASY,
                                intervalLabel = AnkiSrsEngine.previewIntervalLabel(currentSrs, card.id, AnkiGrade.EASY),
                                containerColor = SoraBlue,
                                shadowColor = SoraBlueDark,
                                compact = isNarrow,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onGrade(AnkiGrade.EASY)
                                },
                                modifier = Modifier.weight(1f).testTag("anki_grade_easy")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnkiFlipCard(
    card: FlashcardItem,
    isRevealed: Boolean,
    reverseMode: Boolean,
    showFurigana: Boolean,
    showRomaji: Boolean,
    isCompactHeight: Boolean,
    srsState: CardSrsState,
    onTapCard: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isRevealed) 180f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "anki_card_flip_rotation"
    )
    val showingBack = rotation >= 90f

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.8.dp,
            color = if (showingBack) MatchaGreen.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = !isRevealed, onClick = onTapCard)
            .testTag("anki_flashcard_surface")
    ) {
        if (!showingBack) {
            // FRONT FACE
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isCompactHeight) 14.dp else 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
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
                    SrsStateChip(srsState)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    if (!reverseMode) {
                        if (showFurigana && card.reading.isNotBlank() && card.reading != card.front && card.category != DeckCategory.KANJI) {
                            Text(
                                text = card.reading,
                                style = MaterialTheme.typography.titleMedium,
                                color = ToriiOrange,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                        }

                        val frontFontSize = when {
                            card.front.length <= 2 -> if (isCompactHeight) 56.sp else 84.sp
                            card.front.length <= 5 -> if (isCompactHeight) 34.sp else 44.sp
                            card.front.length <= 10 -> if (isCompactHeight) 26.sp else 32.sp
                            else -> if (isCompactHeight) 20.sp else 24.sp
                        }
                        Text(
                            text = card.front,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = frontFontSize,
                                lineHeight = frontFontSize * 1.15f,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        if (showRomaji && card.romaji.isNotBlank() && card.category != DeckCategory.KANA) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = card.romaji,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Text(
                            text = "Apa bahasa Jepangnya?",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = card.meaningId,
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Ketuk kartu untuk melihat jawaban",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // BACK FACE (un-mirrored with rotationY = 180f)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MatchaGreen.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "JAWABAN • ${card.category.labelId}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MatchaGreenDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (card.strokes > 0) {
                        Text(
                            text = "${card.strokes} goresan",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Japanese main term
                val backJpSize = if (card.front.length <= 2) 56.sp else 28.sp
                Text(
                    text = card.front,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = backJpSize,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                if (card.reading.isNotBlank() || card.romaji.isNotBlank()) {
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
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                // Indonesian Meaning
                Text(
                    text = card.meaningId,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                // Kanji Onyomi & Kunyomi pills
                if (card.onyomi.isNotBlank() || card.kunyomi.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (card.onyomi.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = FujiIndigo.copy(alpha = 0.12f),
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
                                color = SoraBlue.copy(alpha = 0.12f),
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

                // Example Box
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
                            Text(
                                text = "Contoh Pemakaian",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SoraBlue
                            )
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

@Composable
private fun SrsStateChip(state: CardSrsState) {
    val (label, color) = when (state) {
        CardSrsState.NEW -> "Baru" to SoraBlue
        CardSrsState.LEARNING -> "Belajar" to ToriiOrange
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
            text = "Sesi Hafalan Selesai!",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = session.deck.title,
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
            SessionStatBox("Diulas", "${session.reviewedCount}", SoraBlue, Modifier.weight(1f))
            SessionStatBox("Akurasi", "$accuracy%", MatchaGreen, Modifier.weight(1f))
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
