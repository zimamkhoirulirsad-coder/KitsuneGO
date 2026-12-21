package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.firebase.LeaderboardEntry
import com.example.data.local.JapaneseLevel
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.AnkiDashboardData
import com.example.ui.viewmodel.WeeklyQuestStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardQuestsScreen(
    data: AnkiDashboardData,
    initialTab: Int = 0, // 0 = Misi Mingguan, 1 = Leaderboard
    onClaimQuest: (WeeklyQuestStatus) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var leaderboardSort by remember { mutableIntStateOf(0) } // 0 = XP Mingguan, 1 = Total XP, 2 = Streak

    val currentUid = data.profile.userId.ifBlank { data.profile.id }
    val sortedLeaderboard = remember(data.leaderboard, leaderboardSort, data.currentWeekKey) {
        when (leaderboardSort) {
            0 -> data.leaderboard.sortedWith(
                compareByDescending<LeaderboardEntry> {
                    if (it.weekKey == data.currentWeekKey) it.weeklyXp else 0
                }.thenByDescending { it.xp }
            )
            1 -> data.leaderboard.sortedByDescending { it.xp }
            else -> data.leaderboard.sortedWith(
                compareByDescending<LeaderboardEntry> { it.streakCount }
                    .thenByDescending { it.xp }
            )
        }
    }

    BackHandler { onClose() }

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
                .padding(top = statusTop)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("leaderboard_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Misi Mingguan & Leaderboard",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Minggu ${data.currentWeekKey} • ${data.profile.xp} XP • ${data.profile.gems} Koban",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Tab Switcher
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = {},
                    modifier = Modifier.testTag("social_tab_quests")
                ) {
                    val badge = if (data.claimableQuestCount > 0) " (${data.claimableQuestCount})" else ""
                    Text("Misi Mingguan$badge", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = {},
                    modifier = Modifier.testTag("social_tab_leaderboard")
                ) {
                    Text("Leaderboard (${data.leaderboard.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = metrics.horizontalPadding,
                        end = metrics.horizontalPadding,
                        top = 8.dp,
                        bottom = navBottom + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "quests_header") {
                        val completedCount = data.weeklyQuests.count { it.isCompleted }
                        TactileCard(borderColor = KobanGold.copy(alpha = 0.6f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = KobanGold.copy(alpha = 0.2f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Stars,
                                        contentDescription = null,
                                        tint = KobanGoldDark,
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .size(26.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tantangan Minggu Ini ($completedCount/${data.weeklyQuests.size})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Selesaikan misi untuk klaim bonus XP & Koban yang otomatis naikkan peringkatmu di Leaderboard!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(data.weeklyQuests, key = { _, q -> q.id }) { _, quest ->
                        WeeklyQuestCard(
                            quest = quest,
                            onClaim = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onClaimQuest(quest)
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = metrics.horizontalPadding,
                        end = metrics.horizontalPadding,
                        top = 6.dp,
                        bottom = navBottom + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "lb_sort_chips") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("XP Mingguan", "Total XP", "Streak").forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = leaderboardSort == idx,
                                    onClick = { leaderboardSort = idx },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ToriiOrange.copy(alpha = 0.16f),
                                        selectedLabelColor = ToriiOrange
                                    )
                                )
                            }
                        }
                    }

                    if (sortedLeaderboard.size >= 3) {
                        item(key = "lb_podium") {
                            TopThreePodium(
                                topThree = sortedLeaderboard.take(3),
                                sortMode = leaderboardSort,
                                currentWeekKey = data.currentWeekKey
                            )
                        }
                    }

                    if (sortedLeaderboard.isEmpty()) {
                        item(key = "lb_empty") {
                            TactileCard {
                                Text(
                                    text = "Belum ada data peringkat. Mulai ulas kartu atau selesaikan misi untuk tampil di papan peringkat!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            sortedLeaderboard,
                            key = { _, entry -> entry.userId.ifBlank { entry.id } }
                        ) { index, entry ->
                            val isMe = (entry.userId.ifBlank { entry.id }) == currentUid
                            LeaderboardRowCard(
                                rank = index + 1,
                                entry = entry,
                                isCurrentUser = isMe,
                                sortMode = leaderboardSort,
                                currentWeekKey = data.currentWeekKey
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyQuestCard(
    quest: WeeklyQuestStatus,
    onClaim: () -> Unit
) {
    val accent = when {
        quest.isClaimed -> MatchaGreen
        quest.canClaim -> KobanGold
        else -> SoraBlue
    }
    TactileCard(borderColor = accent.copy(alpha = if (quest.canClaim) 0.8f else 0.35f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = quest.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = quest.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = KobanGold.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "+${quest.rewardXp} XP • +${quest.rewardGems}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = KobanGoldDark,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Progres: ${quest.progress} / ${quest.target}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${(quest.ratio * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accent
            )
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { quest.ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        if (quest.canClaim) {
            Spacer(Modifier.height(10.dp))
            Tactile3DButton(
                text = "Klaim +${quest.rewardXp} XP & +${quest.rewardGems} Koban",
                onClick = onClaim,
                leadingIcon = Icons.Filled.EmojiEvents,
                containerColor = MatchaGreen,
                shadowColor = MatchaGreenDark,
                modifier = Modifier.fillMaxWidth(),
                testTag = "claim_quest_${quest.id}"
            )
        } else if (quest.isClaimed) {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MatchaGreen, modifier = Modifier.size(16.dp))
                Text(
                    text = "Hadiah minggu ini sudah diklaim",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MatchaGreen
                )
            }
        }
    }
}

@Composable
private fun TopThreePodium(
    topThree: List<LeaderboardEntry>,
    sortMode: Int,
    currentWeekKey: String
) {
    TactileCard(borderColor = KobanGold.copy(alpha = 0.5f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            PodiumSlot(
                rank = 2,
                entry = topThree[1],
                medalColor = Color(0xFFB0BEC5),
                sortMode = sortMode,
                currentWeekKey = currentWeekKey,
                modifier = Modifier.weight(1f)
            )
            PodiumSlot(
                rank = 1,
                entry = topThree[0],
                medalColor = KobanGold,
                sortMode = sortMode,
                currentWeekKey = currentWeekKey,
                modifier = Modifier.weight(1.15f)
            )
            PodiumSlot(
                rank = 3,
                entry = topThree[2],
                medalColor = Color(0xFFD98A5F),
                sortMode = sortMode,
                currentWeekKey = currentWeekKey,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PodiumSlot(
    rank: Int,
    entry: LeaderboardEntry,
    medalColor: Color,
    sortMode: Int,
    currentWeekKey: String,
    modifier: Modifier = Modifier
) {
    val metricLabel = when (sortMode) {
        0 -> "${if (entry.weekKey == currentWeekKey) entry.weeklyXp else 0} XP"
        1 -> "${entry.xp} XP"
        else -> "${entry.streakCount} hr"
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = medalColor.copy(alpha = 0.14f),
        border = BorderStroke(1.3.dp, medalColor.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = if (rank == 1) 14.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (rank == 1) Icons.Filled.EmojiEvents else Icons.Filled.MilitaryTech,
                contentDescription = null,
                tint = medalColor,
                modifier = Modifier.size(if (rank == 1) 30.dp else 24.dp)
            )
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                color = medalColor
            )
            Text(
                text = entry.displayName.ifBlank { "Pelajar" },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = metricLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean,
    sortMode: Int,
    currentWeekKey: String
) {
    val levelLabel = JapaneseLevel.entries.firstOrNull { it.name == entry.japaneseLevel }?.shortLabel ?: "Dasar"
    val metricValue = when (sortMode) {
        0 -> "${if (entry.weekKey == currentWeekKey) entry.weeklyXp else 0} XP"
        1 -> "${entry.xp} XP"
        else -> "${entry.streakCount} hari"
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrentUser) ToriiOrange.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isCurrentUser) 1.8.dp else 1.dp,
            color = if (isCurrentUser) ToriiOrange else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        when (rank) {
                            1 -> KobanGold.copy(alpha = 0.22f)
                            2 -> Color(0xFFB0BEC5).copy(alpha = 0.25f)
                            3 -> Color(0xFFD98A5F).copy(alpha = 0.22f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$rank",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.displayName.ifBlank { "Pelajar Kitsune" } + if (isCurrentUser) " (Kamu)" else "",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$levelLabel • ${entry.masteredCount} kartu matang • Streak ${entry.streakCount} hr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (sortMode == 2) Icons.Filled.LocalFireDepartment else Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = if (sortMode == 2) ToriiOrange else FujiIndigo,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = metricValue,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
