package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.curriculum.IrodoriLevel
import com.example.ui.theme.computeResponsiveMetrics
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.IrodoriCatalog
import com.example.data.curriculum.KanjiCard
import com.example.data.curriculum.KotobaCard
import com.example.data.firebase.CardMastery
import com.example.data.firebase.UserProfile
import com.example.ui.components.LiquidGlassBarContentClearance
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.FujiIndigoSoft
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.MatchaGreenSoft
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SakuraCoralDark
import com.example.ui.theme.SakuraCoralSoft
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.SoraBlueSoft
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.ToriiOrangeSoft
import kotlinx.coroutines.delay

@Composable
fun FlashcardScreen(
    profile: UserProfile,
    cardMastery: Map<String, CardMastery>,
    onRateCard: (cardId: String, cardType: String, confidence: Int) -> Unit,
    onSpeedMatchWin: (pairsMatched: Int, secondsLeft: Int) -> Unit,
    onWritingPracticeComplete: (charLabel: String, score: Int) -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    scrollToTopTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Kotoba, 1 = Kanji, 2 = Kilat, 3 = Tulis
    var selectedLevel by remember { mutableStateOf<IrodoriLevel?>(null) }
    var selectedLessonIds by remember { mutableStateOf(setOf<String>()) }
    var kotobaIndex by remember { mutableIntStateOf(0) }
    var kanjiIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    val catalogVersion by IrodoriCatalog.catalogVersion.collectAsStateWithLifecycle()
    val availableLessons = remember(selectedLevel, catalogVersion) {
        if (selectedLevel == null) IrodoriCatalog.lessons else IrodoriCatalog.lessonsForLevel(selectedLevel!!)
    }
    val levelKotoba = remember(selectedLevel, catalogVersion) {
        IrodoriCatalog.kotobaForLevel(selectedLevel).ifEmpty { IrodoriCatalog.kotobaCards }
    }
    val levelKanji = remember(selectedLevel, catalogVersion) {
        IrodoriCatalog.kanjiForLevel(selectedLevel).ifEmpty { IrodoriCatalog.kanjiCards }
    }
    val kotobaList = remember(levelKotoba, selectedLessonIds) {
        if (selectedLessonIds.isEmpty()) levelKotoba
        else levelKotoba.filter { it.lessonId in selectedLessonIds }.ifEmpty { levelKotoba }
    }
    val kanjiList = remember(levelKanji, selectedLessonIds) {
        if (selectedLessonIds.isEmpty()) levelKanji
        else levelKanji.filter { it.lessonId in selectedLessonIds }.ifEmpty { levelKanji }
    }
    val masteredKotoba = kotobaList.count { (cardMastery[it.id]?.masteryLevel ?: 0) >= 2 }
    val masteredKanji = kanjiList.count { (cardMastery[it.id]?.masteryLevel ?: 0) >= 2 }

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
            Column(
                modifier = Modifier
                    .widthIn(max = metrics.contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Flashcard Kanji & Kotoba",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Hafal: $masteredKotoba/${kotobaList.size} Kotoba • $masteredKanji/${kanjiList.size} Kanji",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedMode == 0,
                        onClick = { selectedMode = 0; isFlipped = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 4),
                        modifier = Modifier.testTag("flashcard_tab_kotoba")
                    ) { Text("Kotoba", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    SegmentedButton(
                        selected = selectedMode == 1,
                        onClick = { selectedMode = 1; isFlipped = false },
                        shape = SegmentedButtonDefaults.itemShape(1, 4),
                        modifier = Modifier.testTag("flashcard_tab_kanji")
                    ) { Text("Kanji", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    SegmentedButton(
                        selected = selectedMode == 2,
                        onClick = { selectedMode = 2; isFlipped = false },
                        shape = SegmentedButtonDefaults.itemShape(2, 4),
                        modifier = Modifier.testTag("flashcard_tab_speed")
                    ) { Text("Kilat", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    SegmentedButton(
                        selected = selectedMode == 3,
                        onClick = { selectedMode = 3; isFlipped = false },
                        shape = SegmentedButtonDefaults.itemShape(3, 4),
                        modifier = Modifier.testTag("flashcard_tab_writing")
                    ) { Text("Tulis", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedLevel == null,
                        onClick = {
                            selectedLevel = null
                            selectedLessonIds = emptySet()
                            kotobaIndex = 0
                            kanjiIndex = 0
                            isFlipped = false
                        },
                        label = { Text("Semua Level") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ToriiOrangeSoft,
                            selectedLabelColor = ToriiOrangeDark
                        )
                    )
                    IrodoriLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = selectedLevel == lvl,
                            onClick = {
                                selectedLevel = lvl
                                selectedLessonIds = emptySet()
                                kotobaIndex = 0
                                kanjiIndex = 0
                                isFlipped = false
                            },
                            label = { Text("${lvl.jpLabel} (${lvl.shortLabel})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ToriiOrangeSoft,
                                selectedLabelColor = ToriiOrangeDark
                            )
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedLessonIds.isEmpty(),
                        onClick = {
                            selectedLessonIds = emptySet()
                            kotobaIndex = 0
                            kanjiIndex = 0
                            isFlipped = false
                        },
                        label = { Text("Semua Bab") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SoraBlueSoft,
                            selectedLabelColor = SoraBlueDark
                        )
                    )
                    availableLessons.forEach { lesson ->
                        val isSelected = lesson.id in selectedLessonIds
                        val chipLabel = if (selectedLevel == null) {
                            "${lesson.levelId.take(2)} ${lesson.numberLabel}"
                        } else {
                            lesson.numberLabel
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedLessonIds = if (isSelected) {
                                    selectedLessonIds - lesson.id
                                } else {
                                    selectedLessonIds + lesson.id
                                }
                                kotobaIndex = 0
                                kanjiIndex = 0
                                isFlipped = false
                            },
                            label = { Text(chipLabel, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SoraBlueSoft,
                                selectedLabelColor = SoraBlueDark
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            when (selectedMode) {
            0 -> {
                val card = kotobaList[kotobaIndex % kotobaList.size]
                val mastery = cardMastery[card.id]?.masteryLevel ?: 0
                KotobaDeckView(
                    card = card,
                    cardIndex = kotobaIndex % kotobaList.size,
                    totalCards = kotobaList.size,
                    masteryLevel = mastery,
                    isFlipped = isFlipped,
                    showFurigana = profile.showFurigana,
                    showRomaji = profile.showRomaji,
                    onFlip = { isFlipped = !isFlipped },
                    onPlayAudio = onPlayAudio,
                    onRate = { confidence ->
                        onRateCard(card.id, "kotoba", confidence)
                        isFlipped = false
                        kotobaIndex = (kotobaIndex + 1) % kotobaList.size
                    },
                    scrollToTopTrigger = scrollToTopTrigger,
                    modifier = Modifier.weight(1f)
                )
            }

            1 -> {
                val card = kanjiList[kanjiIndex % kanjiList.size]
                val mastery = cardMastery[card.id]?.masteryLevel ?: 0
                KanjiDeckView(
                    card = card,
                    cardIndex = kanjiIndex % kanjiList.size,
                    totalCards = kanjiList.size,
                    masteryLevel = mastery,
                    isFlipped = isFlipped,
                    onFlip = { isFlipped = !isFlipped },
                    onPlayAudio = onPlayAudio,
                    onRate = { confidence ->
                        onRateCard(card.id, "kanji", confidence)
                        isFlipped = false
                        kanjiIndex = (kanjiIndex + 1) % kanjiList.size
                    },
                    scrollToTopTrigger = scrollToTopTrigger,
                    modifier = Modifier.weight(1f)
                )
            }

            2 -> {
                SpeedMatchMiniGame(
                    kotobaPool = kotobaList,
                    onWin = onSpeedMatchWin,
                    scrollToTopTrigger = scrollToTopTrigger,
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                WritingPracticeSection(
                    kanjiPool = kanjiList,
                    onPlayAudio = onPlayAudio,
                    onPracticeCompleted = onWritingPracticeComplete,
                    scrollToTopTrigger = scrollToTopTrigger,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    }
}

@Composable
private fun KotobaDeckView(
    card: KotobaCard,
    cardIndex: Int,
    totalCards: Int,
    masteryLevel: Int,
    isFlipped: Boolean,
    showFurigana: Boolean,
    showRomaji: Boolean,
    onFlip: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    onRate: (Int) -> Unit,
    scrollToTopTrigger: Int,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) scrollState.animateScrollTo(0)
    }

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "kotoba_flip"
    )

    Column(
        modifier = modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DeckProgressHeader(
            current = cardIndex + 1,
            total = totalCards,
            category = card.categoryId,
            masteryLevel = masteryLevel
        )

        // 3D Flippable Flashcard
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, if (isFlipped) MatchaGreen else ToriiOrange),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .clickable(onClick = onFlip)
                .testTag("kotoba_flashcard")
        ) {
            if (rotation <= 90f) {
                // FRONT SIDE
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (showFurigana && card.furigana != card.japanese) {
                        Text(
                            text = card.furigana,
                            style = MaterialTheme.typography.titleMedium,
                            color = ToriiOrange
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(
                        text = card.japanese,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    if (showRomaji) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = card.romaji,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconButton(
                            onClick = { onPlayAudio(card.furigana.ifBlank { card.japanese }, false) },
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(SoraBlue)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Putar audio", tint = Color.White)
                        }
                        IconButton(
                            onClick = { onPlayAudio(card.furigana.ifBlank { card.japanese }, true) },
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(SoraBlueSoft)
                        ) {
                            Icon(Icons.Filled.SlowMotionVideo, contentDescription = "Putar lambat", tint = SoraBlueDark)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Flip, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Ketuk kartu untuk melihat arti & contoh",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // BACK SIDE (rotated 180 so text reads normally)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "ARTI BAHASA INDONESIA",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MatchaGreenDark
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = card.indonesian,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Contoh di Kelas:",
                                style = MaterialTheme.typography.labelSmall,
                                color = ToriiOrange
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = card.exampleJp,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = card.exampleId,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        SrsRatingButtons(
            isFlipped = isFlipped,
            onFlipHint = onFlip,
            onRate = onRate
        )

        Spacer(
            Modifier
                .navigationBarsPadding()
                .height(LiquidGlassBarContentClearance)
        )
    }
}

@Composable
private fun KanjiDeckView(
    card: KanjiCard,
    cardIndex: Int,
    totalCards: Int,
    masteryLevel: Int,
    isFlipped: Boolean,
    onFlip: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    onRate: (Int) -> Unit,
    scrollToTopTrigger: Int,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) scrollState.animateScrollTo(0)
    }

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "kanji_flip"
    )

    Column(
        modifier = modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DeckProgressHeader(
            current = cardIndex + 1,
            total = totalCards,
            category = "${card.strokes} Goresan",
            masteryLevel = masteryLevel
        )

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, if (isFlipped) MatchaGreen else FujiIndigo),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .clickable(onClick = onFlip)
                .testTag("kanji_flashcard")
        ) {
            if (rotation <= 90f) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = FujiIndigoSoft,
                        modifier = Modifier.size(144.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = card.character,
                                fontSize = 84.sp,
                                fontWeight = FontWeight.Bold,
                                color = FujiIndigo
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Ketuk kartu untuk melihat cara baca & trik ingat",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${card.character}  •  ${card.meaningId}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FujiIndigo
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = RoundedCornerShape(10.dp), color = ToriiOrangeSoft) {
                            Text(
                                text = "On: ${card.onyomi}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ToriiOrangeDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = SoraBlueSoft) {
                            Text(
                                text = "Kun: ${card.kunyomi}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SoraBlueDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Trik Ingat: ${card.mnemonicId}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MatchaGreenSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayAudio(card.sampleWordFurigana, false) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Dengarkan kata", tint = MatchaGreenDark)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${card.sampleWordJp} (${card.sampleWordFurigana}) = ${card.sampleWordId}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MatchaGreenDark
                            )
                        }
                    }
                }
            }
        }

        SrsRatingButtons(
            isFlipped = isFlipped,
            onFlipHint = onFlip,
            onRate = onRate
        )

        Spacer(
            Modifier
                .navigationBarsPadding()
                .height(LiquidGlassBarContentClearance)
        )
    }
}

@Composable
private fun DeckProgressHeader(
    current: Int,
    total: Int,
    category: String,
    masteryLevel: Int
) {
    val masteryLabel = when (masteryLevel) {
        0 -> "Baru"
        1 -> "Mulai Ingat"
        2 -> "Cukup Hafal"
        3 -> "Mahir"
        else -> "Dikuasai!"
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kartu $current / $total • $category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (masteryLevel >= 2) MatchaGreenSoft else ToriiOrangeSoft
            ) {
                Text(
                    text = masteryLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (masteryLevel >= 2) MatchaGreenDark else ToriiOrangeDark,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { current.toFloat() / total.coerceAtLeast(1).toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = ToriiOrange,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun SrsRatingButtons(
    isFlipped: Boolean,
    onFlipHint: () -> Unit,
    onRate: (Int) -> Unit
) {
    if (!isFlipped) {
        Tactile3DButton(
            text = "Balik Kartu",
            onClick = onFlipHint,
            containerColor = SoraBlue,
            shadowColor = SoraBlueDark,
            modifier = Modifier.fillMaxWidth(),
            testTag = "flip_card_button"
        )
    } else {
        Text(
            text = "Seberapa hafal kamu dengan kartu ini?",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Tactile3DButton(
                text = "Ulangi",
                onClick = { onRate(0) },
                containerColor = SakuraCoral,
                shadowColor = SakuraCoralDark,
                modifier = Modifier.weight(1f),
                testTag = "srs_rate_again"
            )
            Tactile3DButton(
                text = "Ragu",
                onClick = { onRate(1) },
                containerColor = KobanGold,
                shadowColor = KobanGoldDark,
                contentColor = Color(0xFF3E2900),
                modifier = Modifier.weight(1f),
                testTag = "srs_rate_hard"
            )
            Tactile3DButton(
                text = "Hafal!",
                onClick = { onRate(2) },
                containerColor = MatchaGreen,
                shadowColor = MatchaGreenDark,
                modifier = Modifier.weight(1f),
                testTag = "srs_rate_good"
            )
        }
    }
}

@Composable
private fun SpeedMatchMiniGame(
    kotobaPool: List<KotobaCard>,
    onWin: (pairsMatched: Int, secondsLeft: Int) -> Unit,
    scrollToTopTrigger: Int,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) scrollState.animateScrollTo(0)
    }

    var roundSeed by remember { mutableIntStateOf(0) }
    val pairs = remember(roundSeed, kotobaPool) { kotobaPool.shuffled().take(5) }
    val shuffledRight = remember(roundSeed) { pairs.shuffled() }

    var secondsLeft by remember(roundSeed) { mutableIntStateOf(60) }
    var matchedIds by remember(roundSeed) { mutableStateOf(setOf<String>()) }
    var selectedLeftId by remember(roundSeed) { mutableStateOf<String?>(null) }
    var wrongRightId by remember(roundSeed) { mutableStateOf<String?>(null) }
    var gameEnded by remember(roundSeed) { mutableStateOf(false) }

    LaunchedEffect(roundSeed, gameEnded) {
        if (!gameEnded) {
            while (secondsLeft > 0 && matchedIds.size < pairs.size) {
                delay(1000L)
                secondsLeft -= 1
            }
            if (secondsLeft == 0 && matchedIds.size < pairs.size) {
                gameEnded = true
            }
        }
    }

    Column(
        modifier = modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TactileCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = ToriiOrange)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${secondsLeft} detik",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (secondsLeft <= 10) SakuraCoral else ToriiOrange
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = MatchaGreenDark)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${matchedIds.size} / ${pairs.size} Pasang",
                        style = MaterialTheme.typography.titleMedium,
                        color = MatchaGreenDark
                    )
                }
            }
        }

        if (gameEnded) {
            val won = matchedIds.size >= pairs.size
            TactileCard(
                containerColor = if (won) MatchaGreenSoft else SakuraCoralSoft,
                borderColor = if (won) MatchaGreen else SakuraCoral
            ) {
                Text(
                    text = if (won) "Mode Kilat Selesai!" else "Waktu Habis!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (won) MatchaGreenDark else SakuraCoralDark
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (won) "Sisa waktu $secondsLeft detik! Bonus XP & Koban sudah ditambahkan."
                    else "Kamu mencocokkan ${matchedIds.size} pasang. Ayo coba ronde baru!",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(14.dp))
                Tactile3DButton(
                    text = "Main Ronde Baru",
                    onClick = { roundSeed += 1 },
                    leadingIcon = Icons.Filled.Refresh,
                    containerColor = ToriiOrange,
                    shadowColor = ToriiOrangeDark,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "speed_match_restart"
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pairs.forEach { card ->
                        val isMatched = card.id in matchedIds
                        val isSelected = selectedLeftId == card.id
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isMatched -> MatchaGreenSoft
                                isSelected -> SoraBlueSoft
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.5.dp,
                                when {
                                    isMatched -> MatchaGreen
                                    isSelected -> SoraBlue
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isMatched) {
                                    selectedLeftId = card.id
                                    wrongRightId = null
                                }
                        ) {
                            Text(
                                text = card.japanese,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isMatched) MatchaGreenDark else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    shuffledRight.forEach { card ->
                        val isMatched = card.id in matchedIds
                        val isWrong = wrongRightId == card.id
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isMatched -> MatchaGreenSoft
                                isWrong -> SakuraCoralSoft
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.5.dp,
                                when {
                                    isMatched -> MatchaGreen
                                    isWrong -> SakuraCoral
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isMatched) {
                                    val left = selectedLeftId ?: return@clickable
                                    if (left == card.id) {
                                        val nextMatched = matchedIds + card.id
                                        matchedIds = nextMatched
                                        selectedLeftId = null
                                        wrongRightId = null
                                        if (nextMatched.size >= pairs.size) {
                                            gameEnded = true
                                            onWin(nextMatched.size, secondsLeft)
                                        }
                                    } else {
                                        wrongRightId = card.id
                                        selectedLeftId = null
                                    }
                                }
                        ) {
                            Text(
                                text = card.indonesian,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isMatched) MatchaGreenDark else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(
            Modifier
                .navigationBarsPadding()
                .height(LiquidGlassBarContentClearance)
        )
    }
}
