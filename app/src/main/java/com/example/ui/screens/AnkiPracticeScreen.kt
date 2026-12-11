package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.anki.DeckCategory
import com.example.data.anki.FlashcardDeck
import com.example.data.anki.FlashcardItem
import com.example.ui.components.LocalBottomBarClearance
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.AnkiDashboardData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnkiPracticeScreen(
    data: AnkiDashboardData,
    onPracticeReward: (xp: Int, gems: Int, message: String) -> Unit,
    scrollToTopTrigger: Int,
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LocalBottomBarClearance.current
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) scrollState.animateScrollTo(0)
    }

    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Kuis, 1 = Cocokkan, 2 = Tulis
    val playableDecks = remember(data.decks, data.cardsByDeck) {
        data.decks.filter { (data.cardsByDeck[it.id]?.size ?: 0) >= 4 }
    }
    var selectedDeckId by remember(playableDecks) {
        mutableStateOf(playableDecks.firstOrNull()?.id ?: data.decks.firstOrNull()?.id.orEmpty())
    }
    val activeDeckCards = remember(selectedDeckId, data.cardsByDeck) {
        data.cardsByDeck[selectedDeckId].orEmpty()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = computeResponsiveMetrics(maxWidth, maxHeight)
        val isNarrow = maxWidth < 360.dp

        Column(
            modifier = Modifier
                .widthIn(max = metrics.contentMaxWidth)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding,
                    top = 12.dp,
                    bottom = bottomClearance + navBarBottom + 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Latihan Aktif",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Uji ingatan dari deck pilihanmu lewat kuis cepat, cocokkan pasangan, dan latihan menulis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedMode == 0,
                    onClick = { selectedMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                    icon = if (isNarrow) ({}) else ({ Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) }),
                    modifier = Modifier.testTag("practice_tab_quiz")
                ) {
                    Text("Kuis", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = selectedMode == 1,
                    onClick = { selectedMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                    icon = if (isNarrow) ({}) else ({ Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) }),
                    modifier = Modifier.testTag("practice_tab_match")
                ) {
                    Text("Cocokkan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = selectedMode == 2,
                    onClick = { selectedMode = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    icon = if (isNarrow) ({}) else ({ Icon(Icons.Filled.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) }),
                    modifier = Modifier.testTag("practice_tab_write")
                ) {
                    Text("Tulis", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (selectedMode != 2) {
                DeckSelectorStrip(
                    decks = playableDecks,
                    selectedDeckId = selectedDeckId,
                    onSelect = { selectedDeckId = it }
                )
            }

            when (selectedMode) {
                0 -> DeckQuickQuizPanel(
                    deckId = selectedDeckId,
                    cards = activeDeckCards,
                    showFurigana = data.profile.showFurigana,
                    onCompleted = { correct, total ->
                        val xp = (correct * 3).coerceAtLeast(10)
                        onPracticeReward(xp, 5, "Kuis selesai! Skor $correct/$total (+$xp XP)")
                    }
                )

                1 -> DeckSpeedMatchPanel(
                    deckId = selectedDeckId,
                    cards = activeDeckCards,
                    onVictory = { mistakes ->
                        val xp = if (mistakes == 0) 25 else 15
                        onPracticeReward(xp, 5, "Speed Match selesai! (+$xp XP)")
                    }
                )

                else -> KanaKanjiWriteCanvasPanel(
                    allCards = data.allCards,
                    onCompleted = { charFront ->
                        onPracticeReward(12, 3, "Latihan menulis 「$charFront」 selesai! (+12 XP)")
                    }
                )
            }
        }
    }
}

@Composable
private fun DeckSelectorStrip(
    decks: List<FlashcardDeck>,
    selectedDeckId: String,
    onSelect: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(decks, key = { it.id }) { deck ->
            FilterChip(
                selected = deck.id == selectedDeckId,
                onClick = { onSelect(deck.id) },
                label = { Text(deck.title, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = deck.accent.primaryColor().copy(alpha = 0.18f),
                    selectedLabelColor = deck.accent.primaryColor()
                )
            )
        }
    }
}

@Composable
private fun DeckQuickQuizPanel(
    deckId: String,
    cards: List<FlashcardItem>,
    showFurigana: Boolean,
    onCompleted: (correct: Int, total: Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var roundKey by remember(deckId) { mutableIntStateOf(0) }
    val questions = remember(deckId, cards, roundKey) {
        cards.shuffled().take(10)
    }
    var qIndex by remember(deckId, roundKey) { mutableIntStateOf(0) }
    var selectedAnswer by remember(deckId, roundKey, qIndex) { mutableStateOf<String?>(null) }
    var correctCount by remember(deckId, roundKey) { mutableIntStateOf(0) }
    var combo by remember(deckId, roundKey) { mutableIntStateOf(0) }
    var finished by remember(deckId, roundKey) { mutableStateOf(false) }

    if (questions.size < 4) {
        TactileCard {
            Text(
                text = "Pilih deck dengan minimal 4 kartu untuk memulai kuis pilihan ganda.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    if (finished) {
        TactileCard(borderColor = MatchaGreen) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MatchaGreen,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "Kuis Selesai!",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Jawaban benar: $correctCount dari ${questions.size} soal",
                    style = MaterialTheme.typography.titleMedium,
                    color = MatchaGreenDark
                )
                Tactile3DButton(
                    text = "Main Lagi (10 Soal Baru)",
                    onClick = { roundKey += 1 },
                    leadingIcon = Icons.Filled.Refresh,
                    containerColor = ToriiOrange,
                    shadowColor = ToriiOrangeDark,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    val current = questions[qIndex]
    val options = remember(current.id, roundKey) {
        val distractors = cards
            .filter { it.id != current.id && it.meaningId != current.meaningId }
            .shuffled()
            .distinctBy { it.meaningId }
            .take(3)
            .map { it.meaningId }
        (distractors + current.meaningId).shuffled()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Soal ${qIndex + 1} / ${questions.size}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (combo >= 2) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = KobanGold.copy(alpha = 0.22f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = KobanGoldDark, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Combo ${combo}x",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = KobanGoldDark
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { (qIndex + 1f) / questions.size.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = SoraBlue,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        TactileCard(borderColor = SoraBlue.copy(alpha = 0.45f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Pilih arti yang tepat:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                if (showFurigana && current.reading.isNotBlank() && current.reading != current.front && current.category != DeckCategory.KANJI) {
                    Text(
                        text = current.reading,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ToriiOrange
                    )
                }
                Text(
                    text = current.front,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = if (current.front.length <= 2) 58.sp else 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (selectedAnswer != null && current.reading.isNotBlank() && current.reading != current.front) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${current.reading} ${if (current.romaji.isNotBlank()) "• ${current.romaji}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ToriiOrange
                    )
                }
            }
        }

        options.forEach { option ->
            val isSelected = selectedAnswer == option
            val isCorrect = option == current.meaningId
            val locked = selectedAnswer != null
            val borderColor = when {
                !locked -> MaterialTheme.colorScheme.outline
                isCorrect -> MatchaGreen
                isSelected -> SakuraCoral
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            }
            val bgColor = when {
                !locked -> MaterialTheme.colorScheme.surface
                isCorrect -> MatchaGreen.copy(alpha = 0.14f)
                isSelected -> SakuraCoral.copy(alpha = 0.14f)
                else -> MaterialTheme.colorScheme.surface
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bgColor,
                border = BorderStroke(if (locked && (isCorrect || isSelected)) 2.dp else 1.2.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !locked) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedAnswer = option
                        if (isCorrect) {
                            correctCount += 1
                            combo += 1
                        } else {
                            combo = 0
                        }
                    }
            ) {
                Text(
                    text = option,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }

        if (selectedAnswer != null) {
            Tactile3DButton(
                text = if (qIndex + 1 < questions.size) "Soal Berikutnya" else "Lihat Hasil",
                onClick = {
                    if (qIndex + 1 < questions.size) {
                        qIndex += 1
                    } else {
                        finished = true
                        onCompleted(correctCount, questions.size)
                    }
                },
                containerColor = MatchaGreen,
                shadowColor = MatchaGreenDark,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DeckSpeedMatchPanel(
    deckId: String,
    cards: List<FlashcardItem>,
    onVictory: (mistakes: Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var roundKey by remember(deckId) { mutableIntStateOf(0) }
    val pairs = remember(deckId, cards, roundKey) {
        cards.shuffled().distinctBy { it.meaningId }.take(5)
    }
    val leftCards = remember(pairs) { pairs.shuffled() }
    val rightCards = remember(pairs) { pairs.shuffled() }

    var selectedLeftId by remember(deckId, roundKey) { mutableStateOf<String?>(null) }
    val matchedIds = remember(deckId, roundKey) { mutableStateListOf<String>() }
    var wrongRightId by remember(deckId, roundKey) { mutableStateOf<String?>(null) }
    var mistakes by remember(deckId, roundKey) { mutableIntStateOf(0) }
    var won by remember(deckId, roundKey) { mutableStateOf(false) }

    if (pairs.size < 4) {
        TactileCard {
            Text(
                text = "Pilih deck dengan minimal 4 kartu untuk bermain Cocokkan Pasangan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Cocokkan ${matchedIds.size} / ${pairs.size} pasangan",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Salah: $mistakes",
                style = MaterialTheme.typography.labelMedium,
                color = if (mistakes == 0) MatchaGreen else SakuraCoral
            )
        }

        if (won) {
            TactileCard(borderColor = MatchaGreen) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MatchaGreen, modifier = Modifier.size(50.dp))
                    Text(
                        text = "Semua Pasangan Cocok!",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Tactile3DButton(
                        text = "Ronde Baru",
                        onClick = { roundKey += 1 },
                        leadingIcon = Icons.Filled.Refresh,
                        containerColor = SoraBlue,
                        shadowColor = SoraBlueDark,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    leftCards.forEach { card ->
                        val isMatched = card.id in matchedIds
                        val isSelected = selectedLeftId == card.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isMatched -> MatchaGreen.copy(alpha = 0.14f)
                                isSelected -> SoraBlue.copy(alpha = 0.18f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isSelected || isMatched) 2.dp else 1.2.dp,
                                color = when {
                                    isMatched -> MatchaGreen
                                    isSelected -> SoraBlue
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isMatched) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedLeftId = card.id
                                    wrongRightId = null
                                }
                        ) {
                            Text(
                                text = card.front,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isMatched) MatchaGreenDark else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rightCards.forEach { card ->
                        val isMatched = card.id in matchedIds
                        val isWrong = wrongRightId == card.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isMatched -> MatchaGreen.copy(alpha = 0.14f)
                                isWrong -> SakuraCoral.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isMatched || isWrong) 2.dp else 1.2.dp,
                                color = when {
                                    isMatched -> MatchaGreen
                                    isWrong -> SakuraCoral
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isMatched && selectedLeftId != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (selectedLeftId == card.id) {
                                        matchedIds.add(card.id)
                                        selectedLeftId = null
                                        wrongRightId = null
                                        if (matchedIds.size == pairs.size) {
                                            won = true
                                            onVictory(mistakes)
                                        }
                                    } else {
                                        mistakes += 1
                                        wrongRightId = card.id
                                    }
                                }
                        ) {
                            Text(
                                text = card.meaningId,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isMatched) MatchaGreenDark else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KanaKanjiWriteCanvasPanel(
    allCards: List<FlashcardItem>,
    onCompleted: (charFront: String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var filterTab by remember { mutableIntStateOf(0) } // 0 = Kanji N5, 1 = Kanji N4, 2 = Hiragana, 3 = Katakana
    val pool = remember(allCards, filterTab) {
        when (filterTab) {
            0 -> allCards.filter { it.deckId == "deck_kanji_n5" }
            1 -> allCards.filter { it.deckId == "deck_kanji_n4" }
            2 -> allCards.filter { it.deckId == "deck_hiragana" }
            else -> allCards.filter { it.deckId == "deck_katakana" }
        }
    }
    var charIndex by remember(filterTab) { mutableIntStateOf(0) }
    val item = pool.getOrNull(charIndex.coerceIn(0, (pool.size - 1).coerceAtLeast(0))) ?: return

    var showGuide by remember { mutableStateOf(true) }
    // Cached Path objects avoid recreating Path & copying point lists on every 120Hz touch sample
    val completedPaths = remember(item.id) { mutableStateListOf<Path>() }
    var activePath by remember(item.id) { mutableStateOf<Path?>(null) }
    var activePointCount by remember(item.id) { mutableIntStateOf(0) }
    var drawTick by remember(item.id) { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Kanji N5", "Kanji N4", "Hiragana", "Katakana").forEachIndexed { idx, label ->
                FilterChip(
                    selected = filterTab == idx,
                    onClick = { filterTab = idx },
                    label = { Text(label) }
                )
            }
        }

        // Lazy character selector strip (smooth even for 60+ kanji)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(pool, key = { _, c -> c.id }) { idx, c ->
                val selected = idx == charIndex
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) ToriiOrange else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, if (selected) ToriiOrangeDark else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { charIndex = idx }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = c.front,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        TactileCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.front}  •  ${item.meaningId}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val readingInfo = listOfNotNull(
                        item.onyomi.takeIf { it.isNotBlank() && it != "-" }?.let { "On: $it" },
                        item.kunyomi.takeIf { it.isNotBlank() && it != "-" }?.let { "Kun: $it" },
                        item.romaji.takeIf { it.isNotBlank() }?.let { "Baca: $it" }
                    ).joinToString(" • ")
                    if (readingInfo.isNotBlank()) {
                        Text(
                            text = readingInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = ToriiOrange
                        )
                    }
                    if (item.noteId.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.noteId,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (item.strokes > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SoraBlue.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${completedPaths.size}/${item.strokes} goresan",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SoraBlueDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Calligraphy Writing Canvas (bounded cleanly on tablets & landscape phones)
        val inkColor = MaterialTheme.colorScheme.onSurface
        val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        val strokeStyle = remember { Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round) }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, ToriiOrange.copy(alpha = 0.45f)),
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .aspectRatio(1.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (showGuide) {
                        Text(
                            text = item.front,
                            fontSize = 160.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.11f),
                            textAlign = TextAlign.Center
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(item.id) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        activePath = Path().apply { moveTo(offset.x, offset.y) }
                                        activePointCount = 1
                                        drawTick++
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activePath?.lineTo(change.position.x, change.position.y)
                                        activePointCount++
                                        drawTick++
                                    },
                                    onDragEnd = {
                                        val finished = activePath
                                        if (finished != null && activePointCount >= 2) {
                                            completedPaths.add(finished)
                                        }
                                        activePath = null
                                        activePointCount = 0
                                        drawTick++
                                    },
                                    onDragCancel = {
                                        activePath = null
                                        activePointCount = 0
                                        drawTick++
                                    }
                                )
                            }
                    ) {
                        // Read drawTick so Canvas invalidates smoothly while drawing
                        val tick = drawTick
                        if (tick >= 0) {
                            drawLine(gridColor, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 2f)
                            drawLine(gridColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 2f)

                            completedPaths.forEach { path ->
                                drawPath(path, color = inkColor, style = strokeStyle)
                            }
                            activePath?.let { path ->
                                drawPath(path, color = inkColor, style = strokeStyle)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showGuide = !showGuide },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (showGuide) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (showGuide) "Panduan" else "Tanpa")
            }
            OutlinedButton(
                onClick = {
                    completedPaths.clear()
                    activePath = null
                    activePointCount = 0
                    drawTick++
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hapus")
            }
        }

        Tactile3DButton(
            text = "Selesai & Karakter Berikutnya",
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (completedPaths.isNotEmpty()) {
                    onCompleted(item.front)
                }
                completedPaths.clear()
                activePath = null
                activePointCount = 0
                drawTick++
                charIndex = (charIndex + 1) % pool.size
            },
            enabled = completedPaths.isNotEmpty(),
            containerColor = MatchaGreen,
            shadowColor = MatchaGreenDark,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
