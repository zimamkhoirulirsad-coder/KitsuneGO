package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.ai.SenseiLearnerContext
import com.example.data.anki.DeckAccent
import com.example.data.anki.DeckCategory
import com.example.data.anki.FlashcardItem
import com.example.data.anki.PracticeBabBucket
import com.example.data.anki.PracticeBookSource
import com.example.data.anki.PracticeFlashcardMode
import com.example.data.anki.PracticeRangeHelper
import com.example.data.anki.StudyTrack
import com.example.data.audio.rememberJapaneseTtsPlayer
import com.example.ui.components.KaiwaTranscriptHistorySheet
import com.example.ui.components.LocalBottomBarClearance
import com.example.ui.components.StudyTrackPickerSheet
import com.example.ui.components.Tactile3DButton
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.FujiIndigoDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.AnkiDashboardData

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnkiPracticeScreen(
    data: AnkiDashboardData,
    selectedTrackId: String?,
    onSelectStudyTrack: (StudyTrack) -> Unit,
    onStartRangeFlashcards: (
        title: String,
        subtitle: String,
        levelBadge: String,
        category: DeckCategory,
        accent: DeckAccent,
        cards: List<FlashcardItem>,
        cramMode: Boolean
    ) -> Unit,
    onOpenAiKaiwa: (deckId: String, scenarioId: String?) -> Unit,
    onOpenTryoutExam: () -> Unit = {},
    scrollToTopTrigger: Int,
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LocalBottomBarClearance.current
    val tts = rememberJapaneseTtsPlayer()

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) scrollState.animateScrollTo(0)
    }

    val activeTrack = remember(selectedTrackId) {
        StudyTrack.fromId(selectedTrackId) ?: StudyTrack.IRODORI_A1
    }
    val learnerContext = remember(data, activeTrack) {
        data.toSenseiLearnerContext(activeTrack)
    }

    var showTrackPicker by rememberSaveable { mutableStateOf(false) }
    var showTranscriptHistory by rememberSaveable { mutableStateOf(false) }

    val defaultKaiwaDeckId = remember(data.decks, data.cardsByDeck, activeTrack) {
        data.decks.firstOrNull { activeTrack.matches(it) && (data.cardsByDeck[it.id]?.isNotEmpty() == true) }?.id
            ?: data.decks.firstOrNull { data.cardsByDeck[it.id]?.isNotEmpty() == true }?.id
            ?: ""
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = computeResponsiveMetrics(maxWidth, maxHeight)

        Column(
            modifier = Modifier
                .widthIn(max = metrics.contentMaxWidth)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding,
                    top = 14.dp,
                    bottom = bottomClearance + navBarBottom + 20.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Clean Header + Active Study Track selector pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Latihan",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Flashcard Kanji & Kotoba per Bab, Kaiwa Sensei & Tryout",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = activeTrack.accent.primaryColor().copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, activeTrack.accent.primaryColor().copy(alpha = 0.4f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showTrackPicker = true }
                        .testTag("practice_track_picker_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = activeTrack.shortTitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = activeTrack.accent.primaryColor(),
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Ubah fokus materi",
                            tint = activeTrack.accent.primaryColor(),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 2. Main Practice Card: Kanji Satuan & Kotoba Flashcard Range Picker (Dari Bab X ke Bab Y)
            FlashcardRangePracticeCard(
                data = data,
                activeTrack = activeTrack,
                onStartRangeFlashcards = onStartRangeFlashcards
            )

            // 3. Live Voice AI Kaiwa Sensei + Adaptive Learner Memory
            SenseiLiveCoachCard(
                data = data,
                learnerContext = learnerContext,
                onStartLiveKaiwa = {
                    val recommendedScenario = data.senseiMemory?.recommendedScenarioId
                        ?.takeIf { it.isNotBlank() }
                        ?: "sensei_personal_tutor"
                    onOpenAiKaiwa(defaultKaiwaDeckId, recommendedScenario)
                },
                onOpenTranscripts = { showTranscriptHistory = true }
            )

            // 4. Compact Tryout JLPT & JFT-Basic Banner
            TryoutCompactCard(
                data = data,
                onOpenTryoutExam = onOpenTryoutExam
            )
        }
    }

    if (showTrackPicker) {
        StudyTrackPickerSheet(
            selectedTrack = activeTrack,
            decks = data.decks,
            deckCounts = data.deckCounts,
            onSelectTrack = { track ->
                onSelectStudyTrack(track)
                showTrackPicker = false
            },
            onDismiss = { showTrackPicker = false }
        )
    }

    if (showTranscriptHistory) {
        KaiwaTranscriptHistorySheet(
            kaiwaLogs = data.kaiwaLogs,
            senseiMemory = data.senseiMemory,
            onSpeakJapanese = { jp -> tts.speak(jp) },
            onDismiss = { showTranscriptHistory = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FlashcardRangePracticeCard(
    data: AnkiDashboardData,
    activeTrack: StudyTrack,
    onStartRangeFlashcards: (
        title: String,
        subtitle: String,
        levelBadge: String,
        category: DeckCategory,
        accent: DeckAccent,
        cards: List<FlashcardItem>,
        cramMode: Boolean
    ) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedModeIndex by rememberSaveable { mutableIntStateOf(0) } // 0 = Kanji Satuan, 1 = Kotoba
    val mode = if (selectedModeIndex == 0) {
        PracticeFlashcardMode.KANJI_SATUAN
    } else {
        PracticeFlashcardMode.KOTOBA
    }

    val availableBooks = remember(activeTrack) {
        PracticeBookSource.availableForTrack(activeTrack)
    }
    var selectedBookId by remember(availableBooks) {
        mutableStateOf(availableBooks.first().id)
    }
    val selectedBook = remember(availableBooks, selectedBookId) {
        availableBooks.firstOrNull { it.id == selectedBookId } ?: availableBooks.first()
    }

    val buckets = remember(data.decks, data.cardsByDeck, selectedBook, mode) {
        PracticeRangeHelper.buildBabBuckets(
            decks = data.decks,
            cardsByDeck = data.cardsByDeck,
            source = selectedBook,
            mode = mode
        )
    }

    var fromIndex by remember(selectedBook.id, mode, buckets.size) {
        mutableIntStateOf(0)
    }
    var toIndex by remember(selectedBook.id, mode, buckets.size) {
        mutableIntStateOf(
            if (buckets.isEmpty()) 0 else minOf(2, buckets.lastIndex)
        )
    }

    val safeFromIdx = if (buckets.isEmpty()) 0 else fromIndex.coerceIn(0, buckets.lastIndex)
    val safeToIdx = if (buckets.isEmpty()) 0 else toIndex.coerceIn(safeFromIdx, buckets.lastIndex)
    val fromBucket = buckets.getOrNull(safeFromIdx)
    val toBucket = buckets.getOrNull(safeToIdx)

    val selectedCards = remember(buckets, safeFromIdx, safeToIdx, mode) {
        if (fromBucket == null || toBucket == null) {
            emptyList()
        } else {
            PracticeRangeHelper.collectCardsInRange(
                buckets = buckets,
                fromBab = fromBucket.number,
                toBab = toBucket.number,
                mode = mode
            )
        }
    }

    val accentColor = if (mode == PracticeFlashcardMode.KANJI_SATUAN) ToriiOrange else SoraBlue
    val accentShadow = if (mode == PracticeFlashcardMode.KANJI_SATUAN) ToriiOrangeDark else SoraBlueDark

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.42f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("practice_flashcard_range_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Flashcard per Rentang Bab",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = mode.descriptionId,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = selectedBook.badge,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // 2-Mode Switcher: Kanji Satuan vs Kotoba
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedModeIndex == 0,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedModeIndex = 0
                    },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = {
                        Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("practice_mode_kanji_satuan")
                ) {
                    Text("Kanji Satuan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = selectedModeIndex == 1,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedModeIndex = 1
                    },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("practice_mode_kotoba")
                ) {
                    Text("Kotoba", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Optional Book Selector when activeTrack spans multiple books (e.g. Semua Irodori / Semua Materi)
            if (availableBooks.size > 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(availableBooks, key = { it.id }) { book ->
                        val isSelected = book.id == selectedBook.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedBookId = book.id
                            },
                            label = { Text(book.shortTitle, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.16f),
                                selectedLabelColor = accentColor
                            ),
                            modifier = Modifier.testTag("practice_book_${book.id}")
                        )
                    }
                }
            }

            if (buckets.isEmpty() || fromBucket == null || toBucket == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada kartu ${mode.labelId} untuk ${selectedBook.fullTitle}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                // Dari Bab X -> Sampai Bab Y Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BabRangePickerBox(
                        caption = "DARI",
                        selectedBucket = fromBucket,
                        allBuckets = buckets,
                        canDecrement = safeFromIdx > 0,
                        canIncrement = safeFromIdx < buckets.lastIndex,
                        accentColor = accentColor,
                        onDecrement = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            fromIndex = (safeFromIdx - 1).coerceAtLeast(0)
                        },
                        onIncrement = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val next = (safeFromIdx + 1).coerceAtMost(buckets.lastIndex)
                            fromIndex = next
                            if (toIndex < next) toIndex = next
                        },
                        onSelectIndex = { idx ->
                            fromIndex = idx
                            if (toIndex < idx) toIndex = idx
                        },
                        testTagPrefix = "practice_from_bab",
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "sampai",
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )

                    BabRangePickerBox(
                        caption = "SAMPAI",
                        selectedBucket = toBucket,
                        allBuckets = buckets,
                        canDecrement = safeToIdx > 0,
                        canIncrement = safeToIdx < buckets.lastIndex,
                        accentColor = accentColor,
                        onDecrement = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val next = (safeToIdx - 1).coerceAtLeast(0)
                            toIndex = next
                            if (fromIndex > next) fromIndex = next
                        },
                        onIncrement = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            toIndex = (safeToIdx + 1).coerceAtMost(buckets.lastIndex)
                        },
                        onSelectIndex = { idx ->
                            toIndex = idx
                            if (fromIndex > idx) fromIndex = idx
                        },
                        testTagPrefix = "practice_to_bab",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Quick Range Presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RangePresetChip(
                        label = "1 Bab Ini",
                        selected = safeFromIdx == safeToIdx,
                        accentColor = accentColor,
                        onClick = { toIndex = safeFromIdx }
                    )
                    if (buckets.size >= 3) {
                        val targetEnd3 = (safeFromIdx + 2).coerceAtMost(buckets.lastIndex)
                        RangePresetChip(
                            label = "3 Bab",
                            selected = safeToIdx == targetEnd3 && safeToIdx > safeFromIdx,
                            accentColor = accentColor,
                            onClick = { toIndex = targetEnd3 }
                        )
                    }
                    if (buckets.size >= 5) {
                        val targetEnd5 = (safeFromIdx + 4).coerceAtMost(buckets.lastIndex)
                        RangePresetChip(
                            label = "5 Bab",
                            selected = safeToIdx == targetEnd5 && safeToIdx > safeFromIdx,
                            accentColor = accentColor,
                            onClick = { toIndex = targetEnd5 }
                        )
                    }
                    RangePresetChip(
                        label = "Semua (${buckets.first().number}–${buckets.last().number})",
                        selected = safeFromIdx == 0 && safeToIdx == buckets.lastIndex,
                        accentColor = accentColor,
                        onClick = {
                            fromIndex = 0
                            toIndex = buckets.lastIndex
                        }
                    )
                }

                // Live Preview Strip of Selected Cards
                val rangeLabel = if (fromBucket.number == toBucket.number) {
                    "${selectedBook.unitLabel} ${fromBucket.number}"
                } else {
                    "${selectedBook.unitLabel} ${fromBucket.number}–${toBucket.number}"
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accentColor.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${mode.labelId} • $rangeLabel",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = accentColor
                            )
                            Text(
                                text = "${selectedCards.size} kartu acak",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (selectedCards.isNotEmpty()) {
                            val previewItems = remember(selectedCards) { selectedCards.take(8) }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(previewItems, key = { it.id }) { card ->
                                    if (mode == PracticeFlashcardMode.KANJI_SATUAN) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .widthIn(min = 50.dp)
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = card.front.trim(),
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 22.sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = card.meaningId.substringBefore(",").substringBefore("/").trim(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.widthIn(max = 64.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .widthIn(max = 136.dp)
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = card.front,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = card.meaningId,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                if (selectedCards.size > previewItems.size) {
                                    item(key = "preview_more") {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = accentColor.copy(alpha = 0.14f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = 52.dp)
                                                    .padding(horizontal = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "+${selectedCards.size - previewItems.size}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = accentColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Start Flashcard CTA
                Tactile3DButton(
                    text = "Mulai Flashcard Acak (${selectedCards.size} Kartu)",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val title = "${mode.labelId} • ${selectedBook.shortTitle} ($rangeLabel)"
                        val subtitle = "${selectedCards.size} kartu ${mode.labelId.lowercase()} diacak dari $rangeLabel"
                        val deckAccent = if (mode == PracticeFlashcardMode.KANJI_SATUAN) {
                            DeckAccent.TORII
                        } else {
                            DeckAccent.SORA
                        }
                        onStartRangeFlashcards(
                            title,
                            subtitle,
                            "${selectedBook.badge} • $rangeLabel",
                            mode.category,
                            deckAccent,
                            selectedCards,
                            true
                        )
                    },
                    enabled = selectedCards.isNotEmpty(),
                    leadingIcon = Icons.Filled.Shuffle,
                    containerColor = accentColor,
                    shadowColor = accentShadow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("practice_start_range_flashcards_button")
                )
            }
        }
    }
}

@Composable
private fun BabRangePickerBox(
    caption: String,
    selectedBucket: PracticeBabBucket,
    allBuckets: List<PracticeBabBucket>,
    canDecrement: Boolean,
    canIncrement: Boolean,
    accentColor: Color,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Tappable Bab Header (opens dropdown for direct jump)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { menuExpanded = true }
                        .testTag("${testTagPrefix}_dropdown")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = selectedBucket.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = accentColor,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Pilih bab",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Stepper - / + row (48dp touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDecrement,
                        enabled = canDecrement,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("${testTagPrefix}_minus")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (canDecrement) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = "Kurangi bab",
                                    tint = if (canDecrement) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onIncrement,
                        enabled = canIncrement,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("${testTagPrefix}_plus")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (canIncrement) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Tambah bab",
                                    tint = if (canIncrement) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            allBuckets.forEachIndexed { index, bucket ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = "${bucket.label} (${bucket.cards.size} kartu)",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (bucket.number == selectedBucket.number) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (bucket.number == selectedBucket.number) accentColor else MaterialTheme.colorScheme.onSurface
                            )
                            if (bucket.topicTitle.isNotBlank()) {
                                Text(
                                    text = bucket.topicTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    onClick = {
                        onSelectIndex(index)
                        menuExpanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun RangePresetChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (selected) accentColor else Color.Transparent),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SenseiLiveCoachCard(
    data: AnkiDashboardData,
    learnerContext: SenseiLearnerContext,
    onStartLiveKaiwa: () -> Unit,
    onOpenTranscripts: () -> Unit
) {
    val memory = data.senseiMemory
    val focusHeadline = when {
        memory?.recommendedNextTopic?.isNotBlank() == true -> memory.recommendedNextTopic
        learnerContext.weakCards.isNotEmpty() ->
            "Ayo latih ngobrol memakai kartu yang masih sering lupa seperti ${learnerContext.weakCards.first().substringBefore("=")}."
        learnerContext.weakestTryoutSection.isNotBlank() ->
            "Berdasarkan tryout terakhirmu, Sensei siap bantu perkuat bagian ${learnerContext.weakestTryoutSection}."
        else ->
            "Ngobrol langsung tektok lewat suara dengan Kitsune Sensei — bebas bicara, langsung dikoreksi & ditranskrip otomatis."
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, FujiIndigo.copy(alpha = 0.42f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("practice_open_ai_kaiwa_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = FujiIndigo
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = FujiIndigo, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Kaiwa Live • Kitsune Sensei",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (memory != null && memory.totalVoiceSessions > 0) {
                                "${memory.totalVoiceSessions} sesi suara • Memori belajar aktif"
                            } else {
                                "Ngobrol suara langsung tektok + koreksi guru"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = FujiIndigo
                        )
                    }
                }

                if (data.kaiwaLogs.isNotEmpty() || memory != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FujiIndigo.copy(alpha = 0.12f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenTranscripts)
                            .testTag("practice_open_transcripts_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.History, contentDescription = "Lihat transkrip", tint = FujiIndigo, modifier = Modifier.size(15.dp))
                            Text(
                                text = "${data.kaiwaLogs.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = FujiIndigo
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FujiIndigo.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = focusHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val focusChips = buildList {
                        memory?.weakAreas?.take(2)?.forEach { add("Fokus: $it") }
                        if (isEmpty() && learnerContext.weakCards.isNotEmpty()) {
                            learnerContext.weakCards.take(2).forEach {
                                add("Ulang: ${it.substringBefore("(").substringBefore("=")}")
                            }
                        }
                    }
                    if (focusChips.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            focusChips.forEach { label ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ToriiOrange.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ToriiOrange,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Tactile3DButton(
                text = "Mulai Ngobrol Suara",
                onClick = onStartLiveKaiwa,
                leadingIcon = Icons.Filled.Mic,
                containerColor = FujiIndigo,
                shadowColor = FujiIndigoDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_start_voice_kaiwa_button")
            )
        }
    }
}

@Composable
private fun TryoutCompactCard(
    data: AnkiDashboardData,
    onOpenTryoutExam: () -> Unit
) {
    val bestTryout = data.tryoutLogs.maxByOrNull { it.scorePercent }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MatchaGreen.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenTryoutExam)
            .testTag("practice_open_tryout_exam_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MatchaGreen.copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = Icons.Filled.School,
                    contentDescription = null,
                    tint = MatchaGreenDark,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tryout JLPT N5–N3 & JFT-Basic",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (bestTryout != null) {
                        "Rekor terbaik ${bestTryout.scorePercent}% • Hasil terhubung ke analisis Sensei"
                    } else {
                        "Simulasi ujian berwaktu + evaluasi bagian terlemah"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MatchaGreen
            ) {
                Text(
                    text = "Mulai",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}
