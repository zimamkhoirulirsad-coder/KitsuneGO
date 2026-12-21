package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.anki.DeckAccent
import com.example.data.anki.DeckCategory
import com.example.data.anki.DeckDueCounts
import com.example.data.anki.FlashcardDeck
import com.example.data.anki.StudyTrack
import com.example.data.local.JapaneseLevel
import com.example.data.local.LearningGoal
import com.example.data.local.UserOnboardingProfile
import com.example.ui.components.LocalBottomBarClearance
import com.example.ui.components.StudyTrackPickerSheet
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.lightweightLiquidGlass
import com.example.ui.components.liquidGlassRim
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.FujiIndigoDark
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SakuraCoralDark
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.AnkiDashboardData
import java.util.Calendar

private fun defaultTrackForOnboarding(profile: UserOnboardingProfile): StudyTrack = when {
    profile.goal == LearningGoal.WORK_IRODORI -> StudyTrack.IRODORI_A1
    profile.level == JapaneseLevel.ABSOLUTE_BEGINNER -> StudyTrack.KANA_BASICS
    profile.level == JapaneseLevel.JLPT_N5 -> StudyTrack.JLPT_N5
    profile.level == JapaneseLevel.INTERMEDIATE_N4 -> StudyTrack.JLPT_N4
    else -> StudyTrack.IRODORI_A1
}

private fun japaneseTimeGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 4..10 -> "おはよう"
        in 11..17 -> "こんにちは"
        else -> "こんばんは"
    }
}

fun DeckAccent.primaryColor(): Color = when (this) {
    DeckAccent.TORII -> ToriiOrange
    DeckAccent.MATCHA -> MatchaGreen
    DeckAccent.SORA -> SoraBlue
    DeckAccent.FUJI -> FujiIndigo
    DeckAccent.KOBAN -> KobanGold
    DeckAccent.SAKURA -> SakuraCoral
}

fun DeckAccent.darkColor(): Color = when (this) {
    DeckAccent.TORII -> ToriiOrangeDark
    DeckAccent.MATCHA -> MatchaGreenDark
    DeckAccent.SORA -> SoraBlueDark
    DeckAccent.FUJI -> FujiIndigoDark
    DeckAccent.KOBAN -> KobanGoldDark
    DeckAccent.SAKURA -> SakuraCoralDark
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckHomeScreen(
    data: AnkiDashboardData,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onStartDailyReview: (StudyTrack) -> Unit,
    onStartDeckStudy: (deckId: String, cramMode: Boolean) -> Unit,
    onCreateDeck: (title: String, subtitle: String, category: DeckCategory, accent: DeckAccent) -> Unit,
    onDeleteDeck: (deckId: String) -> Unit,
    onResetDeck: (deckId: String) -> Unit,
    onAddCardToDeck: (
        deckId: String,
        category: DeckCategory,
        front: String,
        reading: String,
        romaji: String,
        meaningId: String,
        onyomi: String,
        kunyomi: String,
        exampleJp: String,
        exampleId: String,
        noteId: String
    ) -> Unit,
    scrollToTopTrigger: Int,
    selectedTrackId: String? = null,
    onSelectStudyTrack: (StudyTrack) -> Unit = {},
    onboardingProfile: UserOnboardingProfile = UserOnboardingProfile(),
    onEditLearningProfile: () -> Unit = {},
    dismissedAnnouncementIds: Set<String> = emptySet(),
    onDismissAnnouncement: (String) -> Unit = {},
    onOpenLeaderboardQuests: (initialTab: Int) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LocalBottomBarClearance.current

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) listState.animateScrollToItem(0)
    }

    val activeTrack = remember(selectedTrackId, onboardingProfile.goal, onboardingProfile.level) {
        StudyTrack.fromId(selectedTrackId) ?: defaultTrackForOnboarding(onboardingProfile)
    }
    var selectedCategory by remember(activeTrack) { mutableStateOf<DeckCategory?>(null) }
    var showTrackPicker by remember { mutableStateOf(false) }
    var showCreateDeckDialog by remember { mutableStateOf(false) }
    var addCardTargetDeck by remember { mutableStateOf<FlashcardDeck?>(null) }

    val trackDecks = remember(data.decks, activeTrack) {
        data.decks.filter { activeTrack.matches(it) }
    }

    val trackCategoryCounts = remember(trackDecks) {
        DeckCategory.entries.associateWith { cat ->
            if (cat == DeckCategory.CUSTOM) {
                trackDecks.count { it.isCustom }
            } else {
                trackDecks.count { it.category == cat }
            }
        }
    }

    val filteredDecks = remember(trackDecks, selectedCategory) {
        when (selectedCategory) {
            null -> trackDecks
            DeckCategory.CUSTOM -> trackDecks.filter { it.isCustom }
            else -> trackDecks.filter { it.category == selectedCategory }
        }
    }

    val trackDueSummary = remember(trackDecks, data.deckCounts) {
        var n = 0
        var l = 0
        var r = 0
        var m = 0
        var cappedNew = 0
        trackDecks.forEach { deck ->
            val c = data.deckCounts[deck.id]
            if (c != null) {
                n += c.newCount
                l += c.learningCount
                r += c.reviewCount
                m += c.masteredCount
                cappedNew += c.newCount.coerceAtMost(10)
            }
        }
        intArrayOf(n, l, r, m, l + r + cappedNew)
    }

    val learnerName = remember(data.profile.displayName, onboardingProfile.nickname) {
        onboardingProfile.nickname.trim().ifBlank {
            data.profile.displayName.trim().ifBlank { "Pelajar Kitsune" }
        }
    }
    val greetingJp = remember { japaneseTimeGreeting() }

    val visibleAnnouncements = remember(data.announcements, dismissedAnnouncementIds) {
        data.announcements.filter { ann ->
            val annId = ann.announcementId.ifBlank { ann.id }
            ann.active && annId !in dismissedAnnouncementIds
        }.take(2)
    }

    val totalNew = trackDueSummary[0]
    val totalLearning = trackDueSummary[1]
    val totalReview = trackDueSummary[2]
    val totalMastered = trackDueSummary[3]
    val trackDueToday = trackDueSummary[4]
    val goalProgress = (data.todayReviewedCount.toFloat() / data.dailyCardGoal.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = computeResponsiveMetrics(maxWidth, maxHeight)
        val gridColumns = metrics.gridColumns
        val isNarrow = maxWidth < 360.dp

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding,
                top = 12.dp,
                bottom = bottomClearance + navBarBottom + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = metrics.contentMaxWidth)
                .fillMaxSize()
        ) {
            // 1. Clean Top Header Bar with Top-Left Curriculum Menu Button
            item(key = "home_top_header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Top-left menu button to pick structured study curriculum (Irodori A1/A2, JLPT N5/N4/N3, Kana, etc.)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .lightweightLiquidGlass(
                                shape = RoundedCornerShape(14.dp),
                                fallbackColor = MaterialTheme.colorScheme.surface
                            )
                            .clickable { showTrackPicker = true }
                            .testTag("open_study_track_menu"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Menu pilih materi belajar",
                            tint = ToriiOrange,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "$greetingJp, $learnerName",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeTrack.shortTitle} • ${data.profile.xp} XP",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = activeTrack.accent.primaryColor(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 6.dp else 8.dp)
                    ) {
                        // Streak badge
                        Box(
                            modifier = Modifier
                                .lightweightLiquidGlass(
                                    shape = CircleShape,
                                    fallbackColor = ToriiOrange.copy(alpha = 0.14f),
                                    tintOverride = ToriiOrange.copy(alpha = 0.14f)
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (isNarrow) 8.dp else 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = ToriiOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "${data.profile.streakCount}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ToriiOrange
                                )
                            }
                        }

                        // Create Deck button (48.dp height touch target)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ToriiOrange,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .liquidGlassRim(RoundedCornerShape(14.dp))
                                .clickable { showCreateDeckDialog = true }
                                .testTag("create_deck_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (isNarrow) 10.dp else 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Buat Deck",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (!isNarrow) {
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Deck",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1b. Live Admin Broadcast Announcements
            if (visibleAnnouncements.isNotEmpty()) {
                items(
                    items = visibleAnnouncements,
                    key = { "ann_${it.announcementId.ifBlank { it.id }}" },
                    contentType = { "announcement" }
                ) { ann ->
                    val annId = ann.announcementId.ifBlank { ann.id }
                    val annColor = ann.accentEnum().primaryColor()
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = annColor.copy(alpha = if (isDarkTheme) 0.16f else 0.11f),
                        border = BorderStroke(1.3.dp, annColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_announcement_banner_$annId")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = annColor
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Campaign,
                                    contentDescription = "Pengumuman",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ann.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ann.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDismissAnnouncement(annId) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Tutup pengumuman",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Daily Review Hero Card
            item(key = "daily_review_hero") {
                val heroGradient = if (isDarkTheme) {
                    Brush.linearGradient(listOf(Color(0xFF282038), Color(0xFF1E293B)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFFFFF5EE), Color(0xFFF3F8FF)))
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, ToriiOrange.copy(alpha = 0.35f)),
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(heroGradient)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = ToriiOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Target Hafalan Harian",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ToriiOrange
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${data.todayReviewedCount} / ${data.dailyCardGoal} kartu diulas",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MatchaGreen.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "$totalMastered matang",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDarkTheme) MatchaGreen else MatchaGreenDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { goalProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = MatchaGreen,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        // Anki 3-color global due summary
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnkiCountPill(
                                label = "Baru",
                                count = totalNew,
                                color = SoraBlue,
                                modifier = Modifier.weight(1f)
                            )
                            AnkiCountPill(
                                label = "Belajar",
                                count = totalLearning,
                                color = ToriiOrange,
                                modifier = Modifier.weight(1f)
                            )
                            AnkiCountPill(
                                label = "Ulasan",
                                count = totalReview,
                                color = MatchaGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Tactile3DButton(
                            text = if (activeTrack == StudyTrack.ALL) {
                                "Mulai Ulasan Harian ($trackDueToday kartu)"
                            } else {
                                "Ulasan Acak • ${activeTrack.shortTitle} ($trackDueToday)"
                            },
                            onClick = { onStartDailyReview(activeTrack) },
                            leadingIcon = Icons.Filled.PlayArrow,
                            containerColor = ToriiOrange,
                            shadowColor = ToriiOrangeDark,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "start_daily_review_button"
                        )
                    }
                }
            }

            // 3. Structured Active Curriculum Selector + Track-Scoped Sub-Category Chips
            item(key = "active_track_selector", contentType = "track_selector") {
                val trackAccent = activeTrack.accent.primaryColor()
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = trackAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.09f),
                        border = BorderStroke(1.3.dp, trackAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showTrackPicker = true }
                            .testTag("active_study_track_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = trackAccent.copy(alpha = 0.18f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = trackAccent,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MATERI DIPILIH • ${trackDecks.size} DECK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = trackAccent
                                )
                                Text(
                                    text = activeTrack.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = trackAccent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Ganti",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.Filled.ExpandMore,
                                        contentDescription = "Ganti materi belajar",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Show sub-category filter chips only when this track contains more than 1 category
                    val availableCats = DeckCategory.entries.filter { (trackCategoryCounts[it] ?: 0) > 0 }
                    if (availableCats.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("Semua (${trackDecks.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = trackAccent.copy(alpha = 0.16f),
                                    selectedLabelColor = trackAccent
                                )
                            )
                            availableCats.forEach { cat ->
                                val count = trackCategoryCounts[cat] ?: 0
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text("${cat.labelId} ($count)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = trackAccent.copy(alpha = 0.16f),
                                        selectedLabelColor = trackAccent
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 4. Empty state for Custom filter
            if (filteredDecks.isEmpty()) {
                item(key = "empty_decks") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Style,
                                contentDescription = null,
                                tint = ToriiOrange,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = if (data.decks.isEmpty()) "Belum ada materi di aplikasi" else "Belum ada deck di kategori ini",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (data.decks.isEmpty()) {
                                    "Semua materi bawaan sudah dikosongkan. Kamu bisa membuat deck baru atau menambahkan materi lewat Dashboard Admin."
                                } else {
                                    "Buat deck kustom sendiri untuk hafalan Kanji, Kotoba, atau catatan pribadimu."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Tactile3DButton(
                                text = "Buat Deck Baru",
                                onClick = { showCreateDeckDialog = true },
                                leadingIcon = Icons.Filled.Add,
                                containerColor = ToriiOrange,
                                shadowColor = ToriiOrangeDark
                            )
                        }
                    }
                }
            } else if (gridColumns > 1) {
                val rows = filteredDecks.chunked(gridColumns)
                items(
                    items = rows,
                    key = { row -> row.joinToString("_") { it.id } },
                    contentType = { "deck_grid_row" }
                ) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { deck ->
                            val counts = data.deckCounts[deck.id] ?: DeckDueCounts(0, 0, 0, 0, 0)
                            Box(modifier = Modifier.weight(1f)) {
                                AnkiDeckCard(
                                    deck = deck,
                                    counts = counts,
                                    onStudyClick = { onStartDeckStudy(deck.id, false) },
                                    onCramClick = { onStartDeckStudy(deck.id, true) },
                                    onAddCardClick = { addCardTargetDeck = deck },
                                    onResetDeckClick = { onResetDeck(deck.id) },
                                    onDeleteDeckClick = if (deck.isCustom) {
                                        { onDeleteDeck(deck.id) }
                                    } else null
                                )
                            }
                        }
                        repeat(gridColumns - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(
                    items = filteredDecks,
                    key = { it.id },
                    contentType = { "deck_card" }
                ) { deck ->
                    val counts = data.deckCounts[deck.id] ?: DeckDueCounts(0, 0, 0, 0, 0)
                    AnkiDeckCard(
                        deck = deck,
                        counts = counts,
                        onStudyClick = { onStartDeckStudy(deck.id, false) },
                        onCramClick = { onStartDeckStudy(deck.id, true) },
                        onAddCardClick = { addCardTargetDeck = deck },
                        onResetDeckClick = { onResetDeck(deck.id) },
                        onDeleteDeckClick = if (deck.isCustom) {
                            { onDeleteDeck(deck.id) }
                        } else null
                    )
                }
            }
        }
    }

    if (showTrackPicker) {
        StudyTrackPickerSheet(
            selectedTrack = activeTrack,
            decks = data.decks,
            deckCounts = data.deckCounts,
            onSelectTrack = { track ->
                onSelectStudyTrack(track)
                selectedCategory = null
            },
            onDismiss = { showTrackPicker = false }
        )
    }

    if (showCreateDeckDialog) {
        CreateDeckDialog(
            onDismiss = { showCreateDeckDialog = false },
            onCreate = { title, subtitle, category, accent ->
                onCreateDeck(title, subtitle, category, accent)
                showCreateDeckDialog = false
            }
        )
    }

    val targetDeck = addCardTargetDeck
    if (targetDeck != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { addCardTargetDeck = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AddEditCardSheetContent(
                deckTitle = targetDeck.title,
                defaultCategory = if (targetDeck.category == DeckCategory.CUSTOM) DeckCategory.KOTOBA else targetDeck.category,
                existingCard = null,
                onSave = { category, front, reading, romaji, meaningId, onyomi, kunyomi, exJp, exId, note ->
                    onAddCardToDeck(
                        targetDeck.id,
                        category,
                        front,
                        reading,
                        romaji,
                        meaningId,
                        onyomi,
                        kunyomi,
                        exJp,
                        exId,
                        note
                    )
                    addCardTargetDeck = null
                },
                onCancel = { addCardTargetDeck = null }
            )
        }
    }
}

@Composable
private fun AnkiCountPill(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AnkiDeckCard(
    deck: FlashcardDeck,
    counts: DeckDueCounts,
    onStudyClick: () -> Unit,
    onCramClick: () -> Unit,
    onAddCardClick: () -> Unit,
    onResetDeckClick: () -> Unit,
    onDeleteDeckClick: (() -> Unit)?
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val accent = deck.accent.primaryColor()
    val masteryFraction = if (counts.totalCards > 0) {
        counts.studiedCount.toFloat() / counts.totalCards.toFloat()
    } else 0f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onStudyClick)
            .testTag("deck_card_${deck.id}")
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Crisp colored left accent bar
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(accent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = deck.category.labelId,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            if (deck.isGlobal) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MatchaGreen.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = deck.levelBadge.ifBlank { "Resmi" },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MatchaGreen,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${counts.totalCards} kartu",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = deck.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (deck.subtitle.isNotBlank()) {
                            Text(
                                text = deck.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Opsi Deck",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Tambah Kartu ke Deck") },
                                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onAddCardClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reset Progres SRS") },
                                leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onResetDeckClick()
                                }
                            )
                            if (onDeleteDeckClick != null) {
                                DropdownMenuItem(
                                    text = { Text("Hapus Deck", color = SakuraCoral) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = SakuraCoral)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onDeleteDeckClick()
                                    }
                                )
                            }
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { masteryFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                // Anki-style 3-color counters row + quick Play pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MiniAnkiCounter("Baru", counts.newCount, SoraBlue)
                        MiniAnkiCounter("Belajar", counts.learningCount, ToriiOrange)
                        MiniAnkiCounter("Ulas", counts.reviewCount, MatchaGreen)
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Belajar",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAnkiCounter(label: String, value: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$value",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = if (value > 0) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun CreateDeckDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, subtitle: String, category: DeckCategory, accent: DeckAccent) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(DeckCategory.KOTOBA) }
    var accent by remember { mutableStateOf(DeckAccent.TORII) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Buat Deck Flashcard Baru",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nama Deck (contoh: Kotoba Kerja N3)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Deskripsi singkat (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Kategori:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(DeckCategory.KOTOBA, DeckCategory.KANJI, DeckCategory.BUNPOU, DeckCategory.KANA).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelId) }
                        )
                    }
                }
                Text(
                    text = "Warna Aksen:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DeckAccent.entries.forEach { acc ->
                        val c = acc.primaryColor()
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (accent == acc) {
                                        Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else Modifier
                                )
                                .clickable { accent = acc }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(title, subtitle, category, accent) },
                enabled = title.trim().isNotEmpty()
            ) {
                Text("Simpan Deck", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun AddEditCardSheetContent(
    deckTitle: String,
    defaultCategory: DeckCategory,
    existingCard: com.example.data.anki.FlashcardItem?,
    onSave: (
        category: DeckCategory,
        front: String,
        reading: String,
        romaji: String,
        meaningId: String,
        onyomi: String,
        kunyomi: String,
        exampleJp: String,
        exampleId: String,
        noteId: String
    ) -> Unit,
    onCancel: () -> Unit
) {
    var category by remember(existingCard) { mutableStateOf(existingCard?.category ?: defaultCategory) }
    var front by remember(existingCard) { mutableStateOf(existingCard?.front.orEmpty()) }
    var reading by remember(existingCard) { mutableStateOf(existingCard?.reading.orEmpty()) }
    var romaji by remember(existingCard) { mutableStateOf(existingCard?.romaji.orEmpty()) }
    var meaningId by remember(existingCard) { mutableStateOf(existingCard?.meaningId.orEmpty()) }
    var onyomi by remember(existingCard) { mutableStateOf(existingCard?.onyomi.orEmpty()) }
    var kunyomi by remember(existingCard) { mutableStateOf(existingCard?.kunyomi.orEmpty()) }
    var exampleJp by remember(existingCard) { mutableStateOf(existingCard?.exampleJp.orEmpty()) }
    var exampleId by remember(existingCard) { mutableStateOf(existingCard?.exampleId.orEmpty()) }
    var noteId by remember(existingCard) { mutableStateOf(existingCard?.noteId.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (existingCard == null) "Tambah Kartu Baru" else "Edit Kartu",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Deck: $deckTitle",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(DeckCategory.KOTOBA, DeckCategory.KANJI, DeckCategory.BUNPOU, DeckCategory.KANA).forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.labelId) }
                )
            }
        }

        OutlinedTextField(
            value = front,
            onValueChange = { front = it },
            label = { Text("Depan (Jepang / Kanji) *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = meaningId,
            onValueChange = { meaningId = it },
            label = { Text("Arti Bahasa Indonesia *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = reading,
                onValueChange = { reading = it },
                label = { Text("Furigana / Baca") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = romaji,
                onValueChange = { romaji = it },
                label = { Text("Romaji") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        if (category == DeckCategory.KANJI) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = onyomi,
                    onValueChange = { onyomi = it },
                    label = { Text("Onyomi") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = kunyomi,
                    onValueChange = { kunyomi = it },
                    label = { Text("Kunyomi") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        OutlinedTextField(
            value = exampleJp,
            onValueChange = { exampleJp = it },
            label = { Text("Contoh Kalimat Jepang (opsional)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = exampleId,
            onValueChange = { exampleId = it },
            label = { Text("Arti Contoh Kalimat (opsional)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = noteId,
            onValueChange = { noteId = it },
            label = { Text("Catatan / Trik Mnemonic (opsional)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Batal")
            }
            Tactile3DButton(
                text = "Simpan Kartu",
                onClick = {
                    onSave(category, front, reading, romaji, meaningId, onyomi, kunyomi, exampleJp, exampleId, noteId)
                },
                enabled = front.trim().isNotEmpty() && meaningId.trim().isNotEmpty(),
                containerColor = MatchaGreen,
                shadowColor = MatchaGreenDark,
                modifier = Modifier.weight(1.5f)
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
