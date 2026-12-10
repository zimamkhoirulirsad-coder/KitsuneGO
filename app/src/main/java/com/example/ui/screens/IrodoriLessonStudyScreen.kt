package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.IrodoriCatalog
import com.example.data.curriculum.IrodoriPhrase
import com.example.data.curriculum.IrodoriUnit
import com.example.data.curriculum.StudyLayoutType
import com.example.data.firebase.UnitProgress
import com.example.ui.components.AnimatedSpringProgressBar
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.FujiIndigoDark
import com.example.ui.theme.FujiIndigoSoft
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.MatchaGreenSoft
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.SoraBlueSoft
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.ToriiOrangeSoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Interactive, responsive Irodori Starter (入門) Bab 0 — 教室の日本語 study experience.
 * Features horizontal swipe pagination, adaptive multi-column layout on wider screens,
 * tactile spring cards, active-recall meaning reveal, expandable usage notes,
 * live studied-phrase progress, and normal/slow audio playback.
 */
@Composable
fun IrodoriLessonStudyScreen(
    initialUnitId: String,
    unitProgress: Map<String, UnitProgress>,
    defaultShowFurigana: Boolean,
    defaultShowRomaji: Boolean,
    onPlayTrackOrPhrase: (trackKey: String?, japaneseText: String, speed: Float) -> Unit,
    onStopAudio: () -> Unit,
    onStartQuiz: (IrodoriUnit) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = {
        onStopAudio()
        onClose()
    })

    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val allUnits = remember(initialUnitId) {
        val targetLessonId = IrodoriCatalog.findUnit(initialUnitId)?.lessonId ?: "L00"
        IrodoriCatalog.getUnitsForLesson(targetLessonId)
    }
    val initialIndex = remember(initialUnitId) {
        allUnits.indexOfFirst { it.id == initialUnitId }.coerceAtLeast(0)
    }

    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { allUnits.size })
    val chipRowState = rememberLazyListState()
    val currentUnit = allUnits[pagerState.currentPage.coerceIn(0, allUnits.lastIndex)]
    val currentProgress = unitProgress[currentUnit.id]

    var showFurigana by remember(defaultShowFurigana) { mutableStateOf(defaultShowFurigana) }
    var showRomaji by remember(defaultShowRomaji) { mutableStateOf(defaultShowRomaji) }
    var showIndonesian by remember { mutableStateOf(true) }

    var isPlayingSection by remember { mutableStateOf(false) }
    var activePlayingPhraseId by remember { mutableStateOf<String?>(null) }
    var activeSchedulePhase by remember { mutableIntStateOf(0) }

    // Interactive study states: phrases listened/marked understood, revealed meanings, expanded tips
    val studiedPhraseIds = remember { mutableStateMapOf<String, Boolean>() }
    val revealedMeaningIds = remember { mutableStateMapOf<String, Boolean>() }
    val expandedTipIds = remember { mutableStateMapOf<String, Boolean>() }

    DisposableEffect(Unit) {
        onDispose { onStopAudio() }
    }

    // Keep top tab chips aligned and stop active sequence when swiping to a new section
    LaunchedEffect(pagerState.currentPage) {
        chipRowState.animateScrollToItem(pagerState.currentPage.coerceAtLeast(0))
        isPlayingSection = false
        activePlayingPhraseId = null
        activeSchedulePhase = 0
        onStopAudio()
    }

    // Sequential track playback across all phrases in the active section
    LaunchedEffect(isPlayingSection, currentUnit.id) {
        if (!isPlayingSection) {
            activePlayingPhraseId = null
            return@LaunchedEffect
        }
        val phrases = currentUnit.phrases
        for ((idx, phrase) in phrases.withIndex()) {
            if (!isPlayingSection) break
            activePlayingPhraseId = phrase.id
            studiedPhraseIds[phrase.id] = true
            if (currentUnit.studyLayout == StudyLayoutType.SCHEDULE_TIMELINE) {
                activeSchedulePhase = idx.coerceIn(0, 2)
            }
            onPlayTrackOrPhrase(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, 1.0f)
            val waitMs = (1650L + phrase.furigana.length * 125L).coerceIn(1900L, 5200L)
            delay(waitMs)
        }
        isPlayingSection = false
        activePlayingPhraseId = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Responsive Top Study Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStopAudio()
                            onClose()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lesson_study_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke Peta Belajar"
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "入門  教室の日本語",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitleLabel = if (currentUnit.isBossReview) {
                            "Bab 0 • Ujian Akhir"
                        } else {
                            "Bab 0 • Bagian ${currentUnit.order} dari 5 • Geser untuk pindah"
                        }
                        Text(
                            text = subtitleLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ToriiOrangeSoft,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = "Track ${currentUnit.audioTrack}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ToriiOrangeDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Auto-scrolling Section Switcher Chips
                LazyRow(
                    state = chipRowState,
                    modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(allUnits, key = { _, u -> u.id }) { idx, unit ->
                        val isSelected = idx == pagerState.currentPage
                        val done = unitProgress[unit.id]?.completed == true
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            },
                            leadingIcon = if (done) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MatchaGreenDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = {
                                val shortLabel = when (unit.order) {
                                    1 -> "1. Absensi"
                                    2 -> "2. Jadwal"
                                    3 -> "3. はい/いいえ"
                                    4 -> "4. Instruksi (a–i)"
                                    5 -> "5. Tanya & Izin"
                                    else -> "Ujian Bab 0"
                                }
                                Text(shortLabel, maxLines = 1)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ToriiOrangeSoft,
                                selectedLabelColor = ToriiOrangeDark
                            ),
                            modifier = Modifier.testTag("study_tab_${unit.id}")
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

        // Swipeable Multi-Page Interactive Lesson Body
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { pageIndex ->
            val unit = allUnits[pageIndex]
            val studiedInSection = unit.phrases.count { studiedPhraseIds[it.id] == true }

            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val isWide = maxWidth >= 560.dp
                val containerMaxWidth = if (isWide) 840.dp else 600.dp

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = containerMaxWidth)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Section Header + Live Studied Progress + Toggle Chips
                    item(key = "header_${unit.id}") {
                        LessonSectionHeaderCard(
                            unit = unit,
                            studiedCount = studiedInSection,
                            isPlayingSection = isPlayingSection && currentUnit.id == unit.id,
                            showFurigana = showFurigana,
                            showRomaji = showRomaji,
                            showIndonesian = showIndonesian,
                            onToggleFurigana = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showFurigana = !showFurigana
                            },
                            onToggleRomaji = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showRomaji = !showRomaji
                            },
                            onToggleIndonesian = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showIndonesian = !showIndonesian
                                if (showIndonesian) revealedMeaningIds.clear()
                            },
                            onTogglePlayAll = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isPlayingSection) {
                                    isPlayingSection = false
                                    onStopAudio()
                                } else {
                                    isPlayingSection = true
                                }
                            }
                        )
                    }

                    when (unit.studyLayout) {
                        StudyLayoutType.DIALOGUE -> {
                            item(key = "dialogue_intro_${unit.id}") {
                                Text(
                                    text = when (unit.order) {
                                        1 -> "Dialog Kelas — Guru mengabsen Ton-san & Márcia-san (ketuk balon untuk dengar):"
                                        3 -> "Dialog Kelas — Konfirmasi tugas sudah selesai atau belum:"
                                        else -> "Dialog Kelas — Ungkapan siswa bertanya & meminta izin:"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            itemsIndexed(
                                items = unit.phrases,
                                key = { _, p -> p.id }
                            ) { _, phrase ->
                                val meaningVisible = showIndonesian || revealedMeaningIds[phrase.id] == true
                                InteractiveDialogueBubbleCard(
                                    phrase = phrase,
                                    isActive = activePlayingPhraseId == phrase.id,
                                    isStudied = studiedPhraseIds[phrase.id] == true,
                                    showFurigana = showFurigana,
                                    showRomaji = showRomaji,
                                    showIndonesian = meaningVisible,
                                    isTipExpanded = expandedTipIds[phrase.id] == true,
                                    onPlayNormal = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isPlayingSection = false
                                        activePlayingPhraseId = phrase.id
                                        studiedPhraseIds[phrase.id] = true
                                        if (!showIndonesian) revealedMeaningIds[phrase.id] = true
                                        onPlayTrackOrPhrase(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, 1.0f)
                                    },
                                    onPlaySlow = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isPlayingSection = false
                                        activePlayingPhraseId = phrase.id
                                        studiedPhraseIds[phrase.id] = true
                                        onPlayTrackOrPhrase(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, 0.75f)
                                    },
                                    onToggleStudied = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        studiedPhraseIds[phrase.id] = studiedPhraseIds[phrase.id] != true
                                    },
                                    onToggleTip = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        expandedTipIds[phrase.id] = expandedTipIds[phrase.id] != true
                                    }
                                )
                            }
                        }

                        StudyLayoutType.SCHEDULE_TIMELINE -> {
                            item(key = "schedule_diagram_${unit.id}") {
                                InteractiveClassScheduleCard(
                                    activePhase = activeSchedulePhase,
                                    showFurigana = showFurigana,
                                    showRomaji = showRomaji,
                                    onSelectPhase = { phaseIdx ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isPlayingSection = false
                                        activeSchedulePhase = phaseIdx
                                        val phrase = unit.phrases.getOrNull(phaseIdx)
                                        if (phrase != null) {
                                            activePlayingPhraseId = phrase.id
                                            studiedPhraseIds[phrase.id] = true
                                            onPlayTrackOrPhrase(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, 1.0f)
                                        }
                                    },
                                    onPlayVocab = { jp ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isPlayingSection = false
                                        onPlayTrackOrPhrase(null, jp, 1.0f)
                                    }
                                )
                            }

                            itemsIndexed(
                                items = unit.phrases,
                                key = { _, p -> p.id }
                            ) { idx, phrase ->
                                val meaningVisible = showIndonesian || revealedMeaningIds[phrase.id] == true
                                InteractiveDialogueBubbleCard(
                                    phrase = phrase,
                                    isActive = activePlayingPhraseId == phrase.id || activeSchedulePhase == idx,
                                    isStudied = studiedPhraseIds[phrase.id] == true,
                                    showFurigana = showFurigana,
                                    showRomaji = showRomaji,
                                    showIndonesian = meaningVisible,
                                    isTipExpanded = expandedTipIds[phrase.id] == true,
                                    onPlayNormal = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isPlayingSection = false
                                        activeSchedulePhase = idx
                                        activePlayingPhraseId = phrase.id
                                        studiedPhraseIds[phrase.id] = true
                                        if (!showIndonesian) revealedMeaningIds[phrase.id] = true
                                        onPlayTrackOrPhrase(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, 1.0f)
                                    },
                                    onPlaySlow = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isPlayingSection = false
                                        activeSchedulePhase = idx
                                        activePlayingPhraseId = phrase.id
                                        studiedPhraseIds[phrase.id] = true
                                        onPlayTrackOrPhrase(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, 0.75f)
                                    },
                                    onToggleStudied = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        studiedPhraseIds[phrase.id] = studiedPhraseIds[phrase.id] != true
                                    },
                                    onToggleTip = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        expandedTipIds[phrase.id] = expandedTipIds[phrase.id] != true
                                    }
                                )
                            }
                        }

                        StudyLayoutType.INSTRUCTION_GRID -> {
                            item(key = "instruction_intro_${unit.id}") {
                                Text(
                                    text = "9 Instruksi Kelas Penting (a–i) — ketuk kartu untuk dengar & tandai paham:",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isWide) {
                                // Adaptive 2-column grid for tablets, foldables, and landscape orientation
                                val rows = unit.phrases.chunked(2)
                                itemsIndexed(
                                    items = rows,
                                    key = { rIdx, _ -> "inst_row_${unit.id}_$rIdx" }
                                ) { _, pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        pair.forEach { phrase ->
                                            val meaningVisible = showIndonesian || revealedMeaningIds[phrase.id] == true
                                            Box(modifier = Modifier.weight(1f)) {
                                                InteractiveInstructionCard(
                                                    phrase = phrase,
                                                    isActive = activePlayingPhraseId == phrase.id,
                                                    isStudied = studiedPhraseIds[phrase.id] == true,
                                                    showFurigana = showFurigana,
                                                    showRomaji = showRomaji,
                                                    showIndonesian = meaningVisible,
                                                    isTipExpanded = expandedTipIds[phrase.id] == true,
                                                    onPlayNormal = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        isPlayingSection = false
                                                        activePlayingPhraseId = phrase.id
                                                        studiedPhraseIds[phrase.id] = true
                                                        if (!showIndonesian) revealedMeaningIds[phrase.id] = true
                                                        onPlayTrackOrPhrase(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, 1.0f)
                                                    },
                                                    onPlaySlow = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        isPlayingSection = false
                                                        activePlayingPhraseId = phrase.id
                                                        studiedPhraseIds[phrase.id] = true
                                                        onPlayTrackOrPhrase(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, 0.75f)
                                                    },
                                                    onToggleStudied = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        studiedPhraseIds[phrase.id] = studiedPhraseIds[phrase.id] != true
                                                    },
                                                    onToggleTip = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        expandedTipIds[phrase.id] = expandedTipIds[phrase.id] != true
                                                    }
                                                )
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    items = unit.phrases,
                                    key = { _, p -> p.id }
                                ) { _, phrase ->
                                    val meaningVisible = showIndonesian || revealedMeaningIds[phrase.id] == true
                                    InteractiveInstructionCard(
                                        phrase = phrase,
                                        isActive = activePlayingPhraseId == phrase.id,
                                        isStudied = studiedPhraseIds[phrase.id] == true,
                                        showFurigana = showFurigana,
                                        showRomaji = showRomaji,
                                        showIndonesian = meaningVisible,
                                        isTipExpanded = expandedTipIds[phrase.id] == true,
                                        onPlayNormal = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            isPlayingSection = false
                                            activePlayingPhraseId = phrase.id
                                            studiedPhraseIds[phrase.id] = true
                                            if (!showIndonesian) revealedMeaningIds[phrase.id] = true
                                            onPlayTrackOrPhrase(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, 1.0f)
                                        },
                                        onPlaySlow = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            isPlayingSection = false
                                            activePlayingPhraseId = phrase.id
                                            studiedPhraseIds[phrase.id] = true
                                            onPlayTrackOrPhrase(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, 0.75f)
                                        },
                                        onToggleStudied = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            studiedPhraseIds[phrase.id] = studiedPhraseIds[phrase.id] != true
                                        },
                                        onToggleTip = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            expandedTipIds[phrase.id] = expandedTipIds[phrase.id] != true
                                        }
                                    )
                                }
                            }
                        }

                        StudyLayoutType.REVIEW_OVERVIEW -> {
                            item(key = "boss_overview_${unit.id}") {
                                TactileCard(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    borderColor = KobanGold
                                ) {
                                    Text(
                                        text = "Ringkasan Materi Bab 0",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Pastikan kamu sudah menguasai seluruh 5 bagian 教室の日本語 sebelum memulai ujian:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    val sections = allUnits.filter { !it.isBossReview }
                                    sections.forEachIndexed { i, sec ->
                                        val secCompleted = unitProgress[sec.id]?.completed == true
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    scope.launch { pagerState.animateScrollToPage(i) }
                                                }
                                                .padding(vertical = 10.dp, horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (secCompleted) MatchaGreenSoft else SoraBlueSoft
                                            ) {
                                                Text(
                                                    text = sec.audioTrack,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (secCompleted) MatchaGreenDark else SoraBlueDark,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${sec.titleJp} (${sec.titleId})",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${sec.phrases.size} ungkapan • Ketuk untuk ulas",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (secCompleted) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Selesai",
                                                    tint = MatchaGreen,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        if (i < sections.lastIndex) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "study_bottom_pad_${unit.id}") {
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }

        // Sticky Responsive Bottom Bar with Page Indicator & Quiz CTA
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Interactive Page Progress Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    repeat(allUnits.size) { dotIdx ->
                        val active = dotIdx == pagerState.currentPage
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 22.dp else 7.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 450f),
                            label = "pager_dot_w"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (active) ToriiOrange else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch { pagerState.animateScrollToPage(dotIdx) }
                                }
                        )
                    }
                }

                Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    Tactile3DButton(
                        text = if (currentProgress?.completed == true) {
                            "Ulangi Kuis ${currentUnit.titleId} (+${currentUnit.xpReward} XP)"
                        } else {
                            "Mulai Kuis: ${currentUnit.titleId} (+${currentUnit.xpReward} XP)"
                        },
                        onClick = {
                            isPlayingSection = false
                            onStopAudio()
                            onStartQuiz(currentUnit)
                        },
                        leadingIcon = Icons.Filled.PlayArrow,
                        containerColor = MatchaGreen,
                        shadowColor = MatchaGreenDark,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "start_unit_quiz_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun LessonSectionHeaderCard(
    unit: IrodoriUnit,
    studiedCount: Int,
    isPlayingSection: Boolean,
    showFurigana: Boolean,
    showRomaji: Boolean,
    showIndonesian: Boolean,
    onToggleFurigana: () -> Unit,
    onToggleRomaji: () -> Unit,
    onToggleIndonesian: () -> Unit,
    onTogglePlayAll: () -> Unit
) {
    TactileCard(
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = ToriiOrange.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (showFurigana && unit.titleFurigana.isNotBlank()) {
                    Text(
                        text = unit.titleFurigana,
                        style = MaterialTheme.typography.labelSmall,
                        color = ToriiOrange
                    )
                }
                Text(
                    text = unit.titleJp,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = unit.titleId,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!unit.isBossReview) {
                val playBg by animateColorAsState(
                    targetValue = if (isPlayingSection) ToriiOrange else SoraBlue,
                    label = "play_all_bg"
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = playBg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onTogglePlayAll)
                        .testTag("play_section_track_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isPlayingSection) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Putar semua audio bagian ini",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isPlayingSection) "Stop" else "Putar Semua",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Target Can-Do: ${unit.canDoId}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!unit.isBossReview && unit.phrases.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Progres menyimak",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$studiedCount / ${unit.phrases.size} dipahami",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (studiedCount == unit.phrases.size) MatchaGreenDark else SoraBlueDark
                )
            }
            Spacer(Modifier.height(4.dp))
            AnimatedSpringProgressBar(
                targetProgress = studiedCount.toFloat() / unit.phrases.size.toFloat(),
                color = if (studiedCount == unit.phrases.size) MatchaGreen else SoraBlue,
                height = 7.dp
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = showFurigana,
                onClick = onToggleFurigana,
                label = { Text("Furigana") }
            )
            FilterChip(
                selected = showRomaji,
                onClick = onToggleRomaji,
                label = { Text("Romaji") }
            )
            FilterChip(
                selected = showIndonesian,
                onClick = onToggleIndonesian,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Translate,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = { Text(if (showIndonesian) "Arti" else "Uji Ingatan") }
            )
        }
    }
}

@Composable
private fun InteractiveDialogueBubbleCard(
    phrase: IrodoriPhrase,
    isActive: Boolean,
    isStudied: Boolean,
    showFurigana: Boolean,
    showRomaji: Boolean,
    showIndonesian: Boolean,
    isTipExpanded: Boolean,
    onPlayNormal: () -> Unit,
    onPlaySlow: () -> Unit,
    onToggleStudied: () -> Unit,
    onToggleTip: () -> Unit
) {
    val isSensei = phrase.speakerRole.startsWith("Sensei", ignoreCase = true)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "bubble_scale"
    )
    val surfaceColor = MaterialTheme.colorScheme.surface
    val bubbleBg by animateColorAsState(
        targetValue = when {
            isActive -> SoraBlue.copy(alpha = 0.16f).compositeOver(surfaceColor)
            isSensei -> surfaceColor
            else -> ToriiOrange.copy(alpha = 0.12f).compositeOver(surfaceColor)
        },
        label = "bubble_bg"
    )
    val bubbleBorder by animateColorAsState(
        targetValue = when {
            isActive -> SoraBlue
            isStudied -> MatchaGreen.copy(alpha = 0.85f)
            isSensei -> KobanGold.copy(alpha = 0.85f)
            else -> ToriiOrange.copy(alpha = 0.65f)
        },
        label = "bubble_border"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isSensei) 0.dp else 14.dp,
                end = if (isSensei) 14.dp else 0.dp
            ),
        horizontalArrangement = if (isSensei) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = if (isSensei) 6.dp else 20.dp,
                topEnd = if (isSensei) 20.dp else 6.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp
            ),
            color = bubbleBg,
            border = BorderStroke(if (isActive) 2.dp else 1.4.dp, bubbleBorder),
            shadowElevation = if (isActive) 4.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onPlayNormal
                )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSensei) KobanGold.copy(alpha = 0.28f) else ToriiOrange.copy(alpha = 0.22f),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSensei) Icons.Filled.School else Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = if (isSensei) KobanGoldDark else ToriiOrangeDark,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = phrase.speakerRole,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isSensei) KobanGoldDark else ToriiOrangeDark
                        )
                        if (isActive) {
                            Spacer(Modifier.width(6.dp))
                            ActiveSoundWaveBadge()
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPlayNormal,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SoraBlue)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Dengarkan ${phrase.japanese}",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onPlaySlow,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SoraBlueSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SlowMotionVideo,
                                contentDescription = "Dengarkan pelan ${phrase.japanese}",
                                tint = SoraBlueDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (showFurigana && phrase.furigana != phrase.japanese) {
                    Text(
                        text = phrase.furigana,
                        style = MaterialTheme.typography.labelSmall,
                        color = ToriiOrangeDark
                    )
                }
                Text(
                    text = phrase.japanese,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (showRomaji) {
                    Text(
                        text = phrase.romaji,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(
                    visible = showIndonesian,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Text(
                        text = phrase.indonesian,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (!showIndonesian) {
                    Text(
                        text = "Ketuk balon untuk mendengar & membuka arti",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoraBlueDark,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Interactive Footer: Expandable Tips + Studied Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (phrase.sceneCueId.isNotBlank() || phrase.usageNoteId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleTip)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isTipExpanded) "Tutup Tips" else "Situasi & Tips",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    imageVector = if (isTipExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isStudied) MatchaGreenSoft else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleStudied)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isStudied) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = "Tandai paham",
                                tint = if (isStudied) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isStudied) "Paham" else "Tandai",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isStudied) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isTipExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Spacer(Modifier.height(6.dp))
                        if (phrase.sceneCueId.isNotBlank()) {
                            Text(
                                text = "Situasi: ${phrase.sceneCueId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (phrase.usageNoteId.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Catatan: ${phrase.usageNoteId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoraBlueDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveSoundWaveBadge() {
    val pulse = rememberInfiniteTransition(label = "sound_wave")
    val scale by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "wave_scale"
    )
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SoraBlue
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = "Sedang diputar",
                tint = Color.White,
                modifier = Modifier
                    .size(13.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = "Aktif",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

/**
 * Interactive visual class schedule timeline:
 * 授業 (jugyoo) → 休み時間 (yasumi-jikan) → 授業 → 休み時間 → 授業
 * linked dynamically to 始めましょう, 休みましょう, and 終わりましょう.
 */
@Composable
private fun InteractiveClassScheduleCard(
    activePhase: Int,
    showFurigana: Boolean,
    showRomaji: Boolean,
    onSelectPhase: (Int) -> Unit,
    onPlayVocab: (String) -> Unit
) {
    val scheduleCardBg = MatchaGreen.copy(alpha = 0.12f).compositeOver(MaterialTheme.colorScheme.surface)
    TactileCard(
        containerColor = scheduleCardBg,
        borderColor = MatchaGreen.copy(alpha = 0.65f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = null,
                tint = MatchaGreenDark,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Diagram Jadwal Kelas Interaktif",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MatchaGreenDark
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val markers = listOf(
                Triple(0, "始めましょう", "Mulai"),
                Triple(1, "休みましょう", "Istirahat"),
                Triple(2, "終わりましょう", "Selesai")
            )
            markers.forEach { (idx, jp, label) ->
                val selected = activePhase == idx
                val bg by animateColorAsState(
                    targetValue = if (selected) MatchaGreen else MaterialTheme.colorScheme.surface,
                    label = "phase_bg_$idx"
                )
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.03f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
                    label = "phase_scale_$idx"
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(1.3.dp, if (selected) MatchaGreenDark else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectPhase(idx) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (selected) Color.White else MatchaGreenDark
                        )
                        Text(
                            text = jp,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScheduleBlockCell(
                kanji = "授業",
                furigana = "じゅぎょう",
                isBreak = false,
                highlighted = activePhase == 0,
                showFurigana = showFurigana,
                modifier = Modifier.weight(1.2f),
                onClick = { onSelectPhase(0) }
            )
            ScheduleBlockCell(
                kanji = "休み",
                furigana = "やすみじかん",
                isBreak = true,
                highlighted = activePhase == 1,
                showFurigana = showFurigana,
                modifier = Modifier.weight(0.95f),
                onClick = { onSelectPhase(1) }
            )
            ScheduleBlockCell(
                kanji = "授業",
                furigana = "じゅぎょう",
                isBreak = false,
                highlighted = false,
                showFurigana = showFurigana,
                modifier = Modifier.weight(1.2f),
                onClick = { onPlayVocab("じゅぎょう") }
            )
            ScheduleBlockCell(
                kanji = "休み",
                furigana = "やすみじかん",
                isBreak = true,
                highlighted = activePhase == 1,
                showFurigana = showFurigana,
                modifier = Modifier.weight(0.95f),
                onClick = { onSelectPhase(1) }
            )
            ScheduleBlockCell(
                kanji = "授業",
                furigana = "じゅぎょう",
                isBreak = false,
                highlighted = activePhase == 2,
                showFurigana = showFurigana,
                modifier = Modifier.weight(1.2f),
                onClick = { onSelectPhase(2) }
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoraBlueSoft,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPlayVocab("じゅぎょう") }
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        text = "授業 (じゅぎょう)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SoraBlueDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (showRomaji) "jugyoo • Pelajaran" else "Pelajaran / Kelas",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MatchaGreen.copy(alpha = 0.5f)),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPlayVocab("やすみじかん") }
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        text = "休み時間 (やすみじかん)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MatchaGreenDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (showRomaji) "yasumi-jikan • Istirahat" else "Waktu istirahat",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleBlockCell(
    kanji: String,
    furigana: String,
    isBreak: Boolean,
    highlighted: Boolean,
    showFurigana: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = when {
            highlighted && isBreak -> MatchaGreen
            highlighted && !isBreak -> SoraBlue
            isBreak -> MaterialTheme.colorScheme.surface
            else -> SoraBlueSoft
        },
        label = "block_bg"
    )
    val textColor = when {
        highlighted -> Color.White
        isBreak -> MatchaGreenDark
        else -> SoraBlueDark
    }
    val liftOffset by animateDpAsState(
        targetValue = if (highlighted) (-2).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "block_lift"
    )

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(
            width = if (highlighted) 2.dp else 1.dp,
            color = if (isBreak) MatchaGreen else SoraBlue
        ),
        shadowElevation = if (highlighted) 4.dp else 0.dp,
        modifier = modifier
            .offset(y = liftOffset)
            .height(58.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (showFurigana) {
                Text(
                    text = if (isBreak) "やすみ" else furigana,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
            Text(
                text = kanji,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InteractiveInstructionCard(
    phrase: IrodoriPhrase,
    isActive: Boolean,
    isStudied: Boolean,
    showFurigana: Boolean,
    showRomaji: Boolean,
    showIndonesian: Boolean,
    isTipExpanded: Boolean,
    onPlayNormal: () -> Unit,
    onPlaySlow: () -> Unit,
    onToggleStudied: () -> Unit,
    onToggleTip: () -> Unit
) {
    val icon: ImageVector = when (phrase.labelTag) {
        "a." -> Icons.Filled.Headphones
        "b." -> Icons.Filled.RecordVoiceOver
        "c." -> Icons.Filled.Visibility
        "d." -> Icons.Filled.MenuBook
        "e." -> Icons.Filled.Groups
        "f." -> Icons.Filled.AutoStories
        "g." -> Icons.Filled.Edit
        "h." -> Icons.Filled.AssignmentTurnedIn
        "i." -> Icons.Filled.DirectionsWalk
        else -> Icons.Filled.School
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "inst_scale"
    )
    val surfaceColor = MaterialTheme.colorScheme.surface
    val cardBg by animateColorAsState(
        targetValue = if (isActive) FujiIndigo.copy(alpha = 0.16f).compositeOver(surfaceColor) else surfaceColor,
        label = "inst_bg"
    )
    val cardBorder by animateColorAsState(
        targetValue = when {
            isActive -> FujiIndigo
            isStudied -> MatchaGreen
            else -> MaterialTheme.colorScheme.outline
        },
        label = "inst_border"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.3.dp,
            color = cardBorder
        ),
        shadowElevation = if (isActive) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onPlayNormal
            )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isStudied) MatchaGreenSoft else FujiIndigoSoft,
                    border = BorderStroke(1.dp, (if (isStudied) MatchaGreen else FujiIndigo).copy(alpha = 0.35f)),
                    modifier = Modifier.size(54.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = phrase.labelTag.ifBlank { "•" },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isStudied) MatchaGreenDark else FujiIndigoDark
                        )
                        Icon(
                            imageVector = icon,
                            contentDescription = phrase.indonesian,
                            tint = if (isStudied) MatchaGreenDark else FujiIndigo,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    if (showFurigana && phrase.furigana != phrase.japanese) {
                        Text(
                            text = phrase.furigana,
                            style = MaterialTheme.typography.labelSmall,
                            color = ToriiOrange
                        )
                    }
                    Text(
                        text = phrase.japanese,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (showRomaji) {
                        Text(
                            text = phrase.romaji,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(
                        visible = showIndonesian,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Text(
                            text = phrase.indonesian,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = FujiIndigoDark
                        )
                    }
                    if (!showIndonesian) {
                        Text(
                            text = "Ketuk untuk mendengar & lihat arti",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoraBlueDark
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onPlayNormal,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SoraBlue)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Putar ${phrase.japanese}",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onPlaySlow,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SoraBlueSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SlowMotionVideo,
                            contentDescription = "Putar lambat ${phrase.japanese}",
                            tint = SoraBlueDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleTip)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isTipExpanded) "Tutup Tips" else "Konteks & Tips",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = if (isTipExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isStudied) MatchaGreenSoft else Color.Transparent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleStudied)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isStudied) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                            contentDescription = "Tandai paham",
                            tint = if (isStudied) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isStudied) "Paham" else "Tandai",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isStudied) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isTipExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Spacer(Modifier.height(6.dp))
                    if (phrase.sceneCueId.isNotBlank()) {
                        Text(
                            text = "Konteks (${phrase.labelTag}): ${phrase.sceneCueId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (phrase.usageNoteId.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Tips: ${phrase.usageNoteId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoraBlueDark
                        )
                    }
                }
            }
        }
    }
}
