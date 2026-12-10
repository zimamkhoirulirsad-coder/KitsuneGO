package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.curriculum.IrodoriCatalog
import com.example.data.curriculum.IrodoriLesson
import com.example.data.curriculum.IrodoriLevel
import com.example.data.curriculum.IrodoriUnit
import com.example.data.curriculum.KotobaCard
import com.example.data.curriculum.LessonStatus
import com.example.data.curriculum.UnitAccent
import com.example.data.firebase.UnitProgress
import com.example.data.firebase.UserProfile
import com.example.data.notifications.getKotobaOfTheDay
import com.example.ui.components.AnimatedSpringProgressBar
import com.example.ui.components.GamificationTopBar
import com.example.ui.components.LiquidGlassBarContentClearance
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
import com.example.ui.theme.computeResponsiveMetrics
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningPathScreen(
    profile: UserProfile,
    unitProgress: Map<String, UnitProgress>,
    onOpenLessonStudy: (unitId: String) -> Unit,
    onPlayAudio: (String) -> Unit,
    onHeartsClick: () -> Unit,
    weakItemCount: Int = 0,
    kotobaClaimedToday: Boolean = false,
    onStartSmartReview: () -> Unit = {},
    onClaimDailyKotoba: (String) -> Unit = {},
    onPlayAudioSlow: (String) -> Unit = onPlayAudio,
    isDarkTheme: Boolean = false,
    onToggleTheme: (() -> Unit)? = null,
    scrollToTopTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dailyKotoba = remember { getKotobaOfTheDay() }
    var showKotobaSheet by remember { mutableStateOf(false) }
    var selectedLevel by remember { mutableStateOf(IrodoriLevel.STARTER) }
    val catalogVersion by IrodoriCatalog.catalogVersion.collectAsStateWithLifecycle()

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val levelLessons = remember(selectedLevel, catalogVersion) {
        IrodoriCatalog.lessonsForLevel(selectedLevel)
    }
    val featuredLesson = levelLessons.firstOrNull { lesson ->
        lesson.units.any { unitProgress[it.id]?.completed != true }
    } ?: levelLessons.first()
    val otherLessons = remember(levelLessons, featuredLesson.id) {
        levelLessons.filter { it.id != featuredLesson.id }
    }

    // Determine next active unit index in featured lesson
    val nextActiveIndex = featuredLesson.units.indexOfFirst { unit ->
        unitProgress[unit.id]?.completed != true
    }.let { if (it == -1) (featuredLesson.units.lastIndex).coerceAtLeast(0) else it }

    val completedCount = featuredLesson.units.count { unitProgress[it.id]?.completed == true }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GamificationTopBar(
            profile = profile,
            onHeartsClick = onHeartsClick,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val metrics = computeResponsiveMetrics(maxWidth, maxHeight)
            val pathAmplitudeDp = (maxWidth.value * 0.14f).coerceIn(24f, 68f)
            val lessonRows = remember(otherLessons, metrics.gridColumns) {
                val cols = if (metrics.gridColumns >= 2) 2 else 1
                otherLessons.chunked(cols)
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = metrics.contentMaxWidth)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding,
                    top = 12.dp,
                    bottom = LiquidGlassBarContentClearance + navBarBottom + 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Compact Daily Goal + 2-Pill Quick Dock
                item(key = "compact_top_dock") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DailyGoalCompactStrip(profile = profile)
                        QuickAssistPillRow(
                            kotoba = dailyKotoba,
                            kotobaClaimedToday = kotobaClaimedToday,
                            weakItemCount = weakItemCount,
                            onOpenKotoba = { showKotobaSheet = true },
                            onStartSmartReview = onStartSmartReview
                        )
                    }
                }

                // Level Switcher: Starter / A1 / A2
                item(key = "level_switcher") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        IrodoriLevel.entries.forEachIndexed { index, level ->
                            SegmentedButton(
                                selected = selectedLevel == level,
                                onClick = { selectedLevel = level },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = IrodoriLevel.entries.size
                                ),
                                label = {
                                    Text(
                                        text = "${level.jpLabel} (${level.shortLabel})",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }
                }

                // Featured Lesson Hero Banner
                item(key = "featured_header_${featuredLesson.id}") {
                    LessonHeroBanner(
                        lesson = featuredLesson,
                        completedUnits = completedCount,
                        totalUnits = featuredLesson.units.size,
                        onOpenTextbook = {
                            featuredLesson.units.firstOrNull()?.let { onOpenLessonStudy(it.id) }
                        }
                    )
                }

                // Winding Duolingo-style Skill Nodes with responsive path amplitude
                itemsIndexed(
                    items = featuredLesson.units,
                    key = { _, unit -> unit.id }
                ) { index, unit ->
                    val progress = unitProgress[unit.id]
                    val isCompleted = progress?.completed == true
                    val isActive = index == nextActiveIndex
                    val horizontalOffset = (sin(index * 1.15) * pathAmplitudeDp).dp

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (index == 2 || (featuredLesson.units.size <= 2 && index == 0)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_kitsune_sensei_1796776861607),
                                contentDescription = "Kitsune Sensei menyemangati",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = if (maxWidth < 360.dp) 4.dp else 12.dp)
                                    .size(if (maxWidth < 360.dp) 64.dp else 84.dp)
                                    .clip(CircleShape)
                                    .border(3.dp, ToriiOrange.copy(alpha = 0.45f), CircleShape)
                            )
                        }

                        SkillPathNode(
                            unit = unit,
                            progress = progress,
                            isCompleted = isCompleted,
                            isActive = isActive,
                            modifier = Modifier.offset(x = horizontalOffset),
                            onClick = { onOpenLessonStudy(unit.id) }
                        )
                    }
                }

                // All Lessons in Selected Level
                item(key = "roadmap_header") {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Daftar Bab ${selectedLevel.fullLabel}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Ketuk bab mana saja untuk membuka materi dialog, audio, dan kuis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                itemsIndexed(
                    items = lessonRows,
                    key = { idx, row -> "row_${selectedLevel.id}_${row.first().id}_$idx" }
                ) { _, row ->
                    if (row.size == 1) {
                        CatalogLessonCard(
                            lesson = row[0],
                            unitProgress = unitProgress,
                            onOpenLesson = { lesson ->
                                lesson.units.firstOrNull()?.let { onOpenLessonStudy(it.id) }
                            }
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            row.forEach { lesson ->
                                Box(modifier = Modifier.weight(1f)) {
                                    CatalogLessonCard(
                                        lesson = lesson,
                                        unitProgress = unitProgress,
                                        onOpenLesson = { target ->
                                            target.units.firstOrNull()?.let { onOpenLessonStudy(it.id) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showKotobaSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showKotobaSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            KotobaOfTheDaySheetContent(
                kotoba = dailyKotoba,
                showFurigana = profile.showFurigana,
                showRomaji = profile.showRomaji,
                claimedToday = kotobaClaimedToday,
                onPlayNormal = { onPlayAudio(dailyKotoba.furigana.ifBlank { dailyKotoba.japanese }) },
                onPlaySlow = { onPlayAudioSlow(dailyKotoba.furigana.ifBlank { dailyKotoba.japanese }) },
                onClaimBonus = {
                    onClaimDailyKotoba(dailyKotoba.japanese)
                    showKotobaSheet = false
                }
            )
        }
    }
}

@Composable
private fun DailyGoalCompactStrip(profile: UserProfile) {
    val progressFraction = (profile.todayXp.toFloat() / profile.dailyGoalXp.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        tint = KobanGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Target Harian",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${profile.todayXp} / ${profile.dailyGoalXp} XP",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ToriiOrange
                )
            }
            AnimatedSpringProgressBar(
                targetProgress = progressFraction,
                color = MatchaGreen,
                height = 7.dp
            )
        }
    }
}

@Composable
private fun QuickAssistPillRow(
    kotoba: KotobaCard,
    kotobaClaimedToday: Boolean,
    weakItemCount: Int,
    onOpenKotoba: () -> Unit,
    onStartSmartReview: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left Compact Pill: Kotoba Hari Ini (opens interactive detail sheet)
        val kotobaBg = ToriiOrange.copy(alpha = 0.13f).compositeOver(MaterialTheme.colorScheme.surface)
        CompactActionPill(
            title = kotoba.japanese,
            subtitle = if (kotobaClaimedToday) "Kotoba • Selesai" else "Kotoba • +5 XP",
            icon = if (kotobaClaimedToday) Icons.Filled.CheckCircle else Icons.Filled.WbSunny,
            iconTint = if (kotobaClaimedToday) MatchaGreen else ToriiOrange,
            containerColor = kotobaBg,
            borderColor = ToriiOrange.copy(alpha = 0.45f),
            testTag = "open_kotoba_daily_pill",
            modifier = Modifier.weight(1f),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenKotoba()
            }
        )

        // Right Compact Pill: Smart Review
        val reviewBg = FujiIndigo.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surface)
        CompactActionPill(
            title = "Smart Review",
            subtitle = if (weakItemCount > 0) "$weakItemCount soal lemah" else "Latihan Kilat +25 XP",
            icon = Icons.Filled.Psychology,
            iconTint = FujiIndigo,
            containerColor = reviewBg,
            borderColor = FujiIndigo.copy(alpha = 0.5f),
            testTag = "start_smart_review_button",
            modifier = Modifier.weight(1f),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onStartSmartReview()
            }
        )
    }
}

@Composable
private fun CompactActionPill(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    containerColor: Color,
    borderColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 750f),
        label = "quick_pill_scale"
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.3.dp, borderColor),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = iconTint.copy(alpha = 0.18f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun KotobaOfTheDaySheetContent(
    kotoba: KotobaCard,
    showFurigana: Boolean,
    showRomaji: Boolean,
    claimedToday: Boolean,
    onPlayNormal: () -> Unit,
    onPlaySlow: () -> Unit,
    onClaimBonus: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.WbSunny,
                    contentDescription = null,
                    tint = ToriiOrange,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Kotoba Hari Ini",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = kotoba.categoryId,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (showFurigana && kotoba.furigana != kotoba.japanese) {
                    Text(
                        text = kotoba.furigana,
                        style = MaterialTheme.typography.labelMedium,
                        color = ToriiOrange
                    )
                }
                Text(
                    text = kotoba.japanese,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (showRomaji) {
                    Text(
                        text = kotoba.romaji,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Arti: ${kotoba.indonesian}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onPlayNormal,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(SoraBlue)
                        .testTag("kotoba_daily_play")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Putar Kotoba Hari Ini",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onPlaySlow,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(SoraBlue.copy(alpha = 0.16f))
                        .testTag("kotoba_daily_play_slow")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SlowMotionVideo,
                        contentDescription = "Putar lambat Kotoba Hari Ini",
                        tint = SoraBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (kotoba.exampleJp.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Contoh kalimat:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = kotoba.exampleJp,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = kotoba.exampleId,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (claimedToday) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MatchaGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Sudah dipelajari hari ini (+5 XP diklaim)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MatchaGreen
                )
            }
        } else {
            Tactile3DButton(
                text = "Pahami Kotoba Ini (+5 XP)",
                onClick = onClaimBonus,
                containerColor = MatchaGreen,
                shadowColor = MatchaGreenDark,
                modifier = Modifier.fillMaxWidth(),
                testTag = "claim_daily_kotoba_button"
            )
        }
    }
}

@Composable
private fun LessonHeroBanner(
    lesson: IrodoriLesson,
    completedUnits: Int,
    totalUnits: Int,
    onOpenTextbook: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ToriiOrange,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_classroom_banner_1796776863653),
                    contentDescription = "Ilustrasi ruang kelas bahasa Jepang Irodori Bab 0",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, ToriiOrangeDark.copy(alpha = 0.85f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${lesson.levelTag} • ${lesson.numberLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = lesson.titleJp,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = lesson.titleId,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ToriiOrangeDark)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lesson.subtitleId,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "$completedUnits/$totalUnits",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                val haptic = LocalHapticFeedback.current
                val btnInteraction = remember { MutableInteractionSource() }
                val btnPressed by btnInteraction.collectIsPressedAsState()
                val btnScale by animateFloatAsState(
                    targetValue = if (btnPressed) 0.97f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
                    label = "hero_btn_scale"
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = btnScale
                            scaleY = btnScale
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = btnInteraction,
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenTextbook()
                            }
                        )
                        .testTag("open_bab0_textbook_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = ToriiOrangeDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Buka Materi Bab 0 (Lengkap)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ToriiOrangeDark
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillPathNode(
    unit: IrodoriUnit,
    progress: UnitProgress?,
    isCompleted: Boolean,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val (mainColor, shadowColor) = when {
        isCompleted -> MatchaGreen to MatchaGreenDark
        unit.accent == UnitAccent.TORII -> ToriiOrange to ToriiOrangeDark
        unit.accent == UnitAccent.MATCHA -> MatchaGreen to MatchaGreenDark
        unit.accent == UnitAccent.SORA -> SoraBlue to SoraBlueDark
        unit.accent == UnitAccent.FUJI -> FujiIndigo to FujiIndigoDark
        else -> KobanGold to KobanGoldDark
    }

    val pulseTransition = rememberInfiniteTransition(label = "node_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isActive) 1.07f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(950),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        if (isActive) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, mainColor),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = "MULAI!",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = mainColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        // Tactile 3D circular Duolingo skill node with physical push-down spring & haptic feedback
        val haptic = LocalHapticFeedback.current
        val nodeInteraction = remember { MutableInteractionSource() }
        val nodePressed by nodeInteraction.collectIsPressedAsState()
        val nodePressDepth by animateDpAsState(
            targetValue = if (nodePressed) 5.dp else 0.dp,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 750f),
            label = "node_press_depth"
        )
        val nodePressScale by animateFloatAsState(
            targetValue = if (nodePressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 700f),
            label = "node_press_scale"
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(pulseScale * nodePressScale)
                .size(92.dp)
                .testTag("unit_node_${unit.id}")
                .clickable(
                    interactionSource = nodeInteraction,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
        ) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .border(4.dp, mainColor.copy(alpha = 0.35f), CircleShape)
                )
            }
            // Bottom shadow disc
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .offset(y = 6.dp)
                    .clip(CircleShape)
                    .background(shadowColor)
            )
            // Main top disc compresses onto shadow disc when pressed
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .offset(y = nodePressDepth)
                    .clip(CircleShape)
                    .background(mainColor)
                    .border(3.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        unit.isBossReview -> Icons.Filled.EmojiEvents
                        isCompleted -> Icons.Filled.Check
                        isActive -> Icons.Filled.PlayArrow
                        else -> Icons.Filled.School
                    },
                    contentDescription = unit.titleId,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Stars row
        val earnedStars = progress?.stars ?: 0
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(3) { starIdx ->
                Icon(
                    imageVector = if (starIdx < earnedStars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = null,
                    tint = if (starIdx < earnedStars) KobanGold else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        Text(
            text = unit.titleJp,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = unit.titleId,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CatalogLessonCard(
    lesson: IrodoriLesson,
    unitProgress: Map<String, UnitProgress>,
    onOpenLesson: (IrodoriLesson) -> Unit
) {
    val isReady = lesson.status == LessonStatus.READY && lesson.units.isNotEmpty()
    val completedUnits = lesson.units.count { unitProgress[it.id]?.completed == true }
    val allDone = isReady && completedUnits == lesson.units.size

    TactileCard(
        containerColor = if (isReady) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        onClick = if (isReady) { { onOpenLesson(lesson) } } else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            allDone -> MatchaGreenSoft
                            isReady -> ToriiOrangeSoft
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        allDone -> Icons.Filled.CheckCircle
                        isReady -> Icons.Filled.PlayArrow
                        else -> Icons.Filled.Lock
                    },
                    contentDescription = lesson.titleId,
                    tint = when {
                        allDone -> MatchaGreenDark
                        isReady -> ToriiOrangeDark
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${lesson.numberLabel}: ${lesson.titleJp}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lesson.titleId,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (isReady) {
                        "$completedUnits/${lesson.units.size} unit • ${lesson.subtitleId}"
                    } else {
                        lesson.subtitleId
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (allDone) MatchaGreenDark else ToriiOrange,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}


