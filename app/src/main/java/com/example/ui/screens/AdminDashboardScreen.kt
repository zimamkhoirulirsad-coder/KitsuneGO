package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.anki.DeckAccent
import com.example.data.anki.DeckCategory
import com.example.data.firebase.AdminUserDetail
import com.example.data.firebase.CloudAnnouncement
import com.example.data.firebase.CloudGlobalCard
import com.example.data.firebase.CloudGlobalDeck
import com.example.data.firebase.UserProfile
import com.example.data.local.JapaneseLevel
import com.example.data.local.LearningGoal
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import kotlinx.coroutines.delay
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.AdminUserDetailUiState
import com.example.ui.viewmodel.AdminUsersUiState

private enum class AdminUserFilter(val label: String) {
    ALL("Semua"),
    ACTIVE_TODAY("Aktif Hari Ini"),
    ONBOARDED("Profil Lengkap"),
    TOP_STREAK("Streak ≥ 3")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    usersState: AdminUsersUiState,
    detailState: AdminUserDetailUiState,
    announcements: List<CloudAnnouncement> = emptyList(),
    globalDecks: List<CloudGlobalDeck> = emptyList(),
    globalCards: List<CloudGlobalCard> = emptyList(),
    statusMessage: String? = null,
    onConsumeStatusMessage: () -> Unit = {},
    onRefresh: () -> Unit,
    onInspectUser: (UserProfile) -> Unit,
    onCloseInspector: () -> Unit,
    onPublishAnnouncement: (title: String, message: String, accent: DeckAccent) -> Unit = { _, _, _ -> },
    onToggleAnnouncementActive: (CloudAnnouncement) -> Unit = {},
    onDeleteAnnouncement: (String) -> Unit = {},
    onCreateGlobalDeck: (title: String, subtitle: String, category: DeckCategory, levelBadge: String, accent: DeckAccent) -> Unit = { _, _, _, _, _ -> },
    onDeleteGlobalDeck: (String) -> Unit = {},
    onAddGlobalCard: (
        deckId: String,
        category: DeckCategory,
        front: String,
        reading: String,
        romaji: String,
        meaningId: String,
        exampleJp: String,
        exampleId: String,
        noteId: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteGlobalCard: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Pengguna, 1 = Pengumuman, 2 = Deck Global
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AdminUserFilter.ALL) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(3200L)
            onConsumeStatusMessage()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val screenWidth = maxWidth
        val metrics = computeResponsiveMetrics(screenWidth, maxHeight)

        Column(
            modifier = Modifier
                .widthIn(max = metrics.contentMaxWidth)
                .fillMaxSize()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = FujiIndigo,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dashboard Admin",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Pantau progres seluruh akun di database cloud secara real-time",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Muat ulang data admin",
                        tint = ToriiOrange
                    )
                }
            }

            // Status Toast Banner
            if (!statusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MatchaGreen.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MatchaGreen.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding, vertical = 4.dp)
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MatchaGreenDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // 3-Tab Admin Switcher
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                    icon = {},
                    modifier = Modifier.testTag("admin_tab_users")
                ) {
                    Text("Pengguna", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                    icon = {},
                    modifier = Modifier.testTag("admin_tab_announcements")
                ) {
                    Text("Siaran (${announcements.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    icon = {},
                    modifier = Modifier.testTag("admin_tab_global_decks")
                ) {
                    Text("Deck (${globalDecks.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (selectedTab == 1) {
                AdminAnnouncementsTab(
                    announcements = announcements,
                    horizontalPadding = metrics.horizontalPadding,
                    onPublish = onPublishAnnouncement,
                    onToggleActive = onToggleAnnouncementActive,
                    onDelete = onDeleteAnnouncement
                )
            } else if (selectedTab == 2) {
                AdminGlobalDecksTab(
                    globalDecks = globalDecks,
                    globalCards = globalCards,
                    horizontalPadding = metrics.horizontalPadding,
                    onCreateDeck = onCreateGlobalDeck,
                    onDeleteDeck = onDeleteGlobalDeck,
                    onAddCard = onAddGlobalCard,
                    onDeleteCard = onDeleteGlobalCard
                )
            } else when (usersState) {
                is AdminUsersUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = FujiIndigo)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Memuat database pengguna...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is AdminUsersUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TactileCard(borderColor = SakuraCoral) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Gagal Memuat Database Admin",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SakuraCoral
                                )
                                Text(
                                    text = usersState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Tactile3DButton(
                                    text = "Coba Lagi",
                                    onClick = onRefresh,
                                    containerColor = ToriiOrange,
                                    shadowColor = ToriiOrangeDark,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                is AdminUsersUiState.Success -> {
                    val snapshot = usersState.snapshot
                    val filteredUsers = remember(snapshot.users, searchQuery, filter, snapshot.todayDateKey) {
                        val q = searchQuery.trim().lowercase()
                        snapshot.users.filter { user ->
                            val filterOk = when (filter) {
                                AdminUserFilter.ALL -> true
                                AdminUserFilter.ACTIVE_TODAY -> user.lastStudyDate == snapshot.todayDateKey
                                AdminUserFilter.ONBOARDED -> user.onboardingCompleted
                                AdminUserFilter.TOP_STREAK -> user.streakCount >= 3
                            }
                            if (!filterOk) return@filter false
                            if (q.isEmpty()) true else {
                                user.displayName.lowercase().contains(q) ||
                                    user.email.lowercase().contains(q) ||
                                    user.japaneseLevel.lowercase().contains(q) ||
                                    user.learningGoal.lowercase().contains(q)
                            }
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(
                            horizontal = metrics.horizontalPadding,
                            vertical = 10.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // KPI Grid
                        item(key = "admin_kpi_grid") {
                            if (screenWidth >= 720.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdminKpiCard(Icons.Filled.Groups, "${snapshot.totalUsers}", "Total Pelajar", FujiIndigo, Modifier.weight(1f))
                                    AdminKpiCard(Icons.Filled.Today, "${snapshot.activeTodayCount}", "Aktif Hari Ini", MatchaGreen, Modifier.weight(1f))
                                    AdminKpiCard(Icons.Filled.Bolt, "${snapshot.totalGlobalXp}", "Total XP", ToriiOrange, Modifier.weight(1f))
                                    AdminKpiCard(Icons.Filled.LocalFireDepartment, String.format("%.1f hr", snapshot.averageStreak), "Rata Streak", KobanGold, Modifier.weight(1f))
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AdminKpiCard(Icons.Filled.Groups, "${snapshot.totalUsers}", "Total Pelajar", FujiIndigo, Modifier.weight(1f))
                                        AdminKpiCard(Icons.Filled.Today, "${snapshot.activeTodayCount}", "Aktif Hari Ini", MatchaGreen, Modifier.weight(1f))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AdminKpiCard(Icons.Filled.Bolt, "${snapshot.totalGlobalXp}", "Total XP", ToriiOrange, Modifier.weight(1f))
                                        AdminKpiCard(Icons.Filled.LocalFireDepartment, String.format("%.1f hr", snapshot.averageStreak), "Rata Streak", KobanGold, Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // Search + filter
                        item(key = "admin_search_bar") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Cari nama, email, level, atau tujuan...") },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_search_input")
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AdminUserFilter.entries.forEach { f ->
                                        FilterChip(
                                            selected = filter == f,
                                            onClick = { filter = f },
                                            label = { Text(f.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = FujiIndigo.copy(alpha = 0.16f),
                                                selectedLabelColor = FujiIndigo
                                            )
                                        )
                                    }
                                }

                                Text(
                                    text = "Menampilkan ${filteredUsers.size} dari ${snapshot.totalUsers} pengguna (ketuk pengguna untuk detail)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (filteredUsers.isEmpty()) {
                            item(key = "admin_empty_users") {
                                TactileCard {
                                    Text(
                                        text = "Belum ada pengguna yang cocok dengan filter saat ini.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(
                                items = filteredUsers,
                                key = { it.id.ifBlank { it.userId } }
                            ) { user ->
                                AdminUserRowCard(
                                    user = user,
                                    isActiveToday = user.lastStudyDate == snapshot.todayDateKey,
                                    onClick = { onInspectUser(user) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (detailState !is AdminUserDetailUiState.Idle) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCloseInspector,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AdminUserDetailSheetContent(detailState = detailState)
        }
    }
}

@Composable
private fun AdminKpiCard(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tint.copy(alpha = 0.11f),
        border = BorderStroke(1.2.dp, tint.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AdminUserRowCard(
    user: UserProfile,
    isActiveToday: Boolean,
    onClick: () -> Unit
) {
    val levelLabel = JapaneseLevel.entries.firstOrNull { it.name == user.japaneseLevel }?.shortLabel
        ?: user.japaneseLevel
    val goalLabel = LearningGoal.entries.firstOrNull { it.name == user.learningGoal }?.title
        ?: user.learningGoal

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (isActiveToday) MatchaGreen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isActiveToday) MatchaGreen.copy(alpha = 0.18f) else FujiIndigo.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (isActiveToday) MatchaGreenDark else FujiIndigo
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = user.displayName.ifBlank { "Tanpa Nama" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isActiveToday) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MatchaGreen.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "Aktif",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MatchaGreenDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (user.email.isNotBlank()) {
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$levelLabel • Target ${user.dailyCardGoal} kartu/hr • $goalLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoraBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${user.xp} XP",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ToriiOrange
                )
                Text(
                    text = "🔥 ${user.streakCount} hr",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = user.lastStudyDate.ifBlank { "-" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun AdminUserDetailSheetContent(detailState: AdminUserDetailUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (detailState) {
            is AdminUserDetailUiState.Idle -> Unit

            is AdminUserDetailUiState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), color = FujiIndigo)
                    Spacer(Modifier.width(12.dp))
                    Text("Memuat data ${detailState.displayName}...")
                }
            }

            is AdminUserDetailUiState.Error -> {
                Text(
                    text = "Gagal memuat detail: ${detailState.message}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SakuraCoral
                )
            }

            is AdminUserDetailUiState.Success -> {
                AdminUserDetailLoadedBody(detailState.detail)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AdminUserDetailLoadedBody(detail: AdminUserDetail) {
    val p = detail.profile
    val totalCardsStudied = detail.cardMastery.size
    val mastered = detail.cardMastery.count { it.srsState == "MASTERED" || it.masteryLevel >= 4 }
    val totalReviews = detail.cardMastery.sumOf { it.reviewCount }
    val totalCorrect = detail.cardMastery.sumOf { it.correctCount }
    val retention = if (totalReviews > 0) (totalCorrect * 100) / totalReviews else 0
    val goalTitle = LearningGoal.entries.firstOrNull { it.name == p.learningGoal }?.title ?: p.learningGoal
    val levelTitle = JapaneseLevel.entries.firstOrNull { it.name == p.japaneseLevel }?.title ?: p.japaneseLevel

    Text(
        text = p.displayName.ifBlank { "Pelajar Kitsune" },
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = MaterialTheme.colorScheme.onSurface
    )
    Text(
        text = "${p.email.ifBlank { "Email tidak tersedia" }} • UID: ${p.userId.take(10)}…",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AdminMiniBadge("XP", "${p.xp}", ToriiOrange, Modifier.weight(1f))
        AdminMiniBadge("Streak", "${p.streakCount} hr", KobanGold, Modifier.weight(1f))
        AdminMiniBadge("Retensi", "$retention%", MatchaGreen, Modifier.weight(1f))
        AdminMiniBadge("Matang", "$mastered", FujiIndigo, Modifier.weight(1f))
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

    Text(
        text = "Profil Kebutuhan Belajar",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
    )
    Text(
        text = "Tujuan: $goalTitle\nLevel: $levelTitle\nTarget Harian: ${p.dailyCardGoal} kartu/hari • Fokus: ${p.focusCategories.joinToString(", ")}\nTerakhir aktif: ${p.lastStudyDate.ifBlank { "-" }}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Style, contentDescription = null, tint = SoraBlue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Progres Flashcard & Konten Pribadi",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
    }
    Text(
        text = "• $totalCardsStudied kartu pernah diulas ($totalReviews total ulasan)\n" +
            "• ${detail.customDecks.size} deck buatan sendiri • ${detail.customCards.size} kartu buatan sendiri\n" +
            "• ${detail.dailyActivity.size} hari tercatat di kalender aktivitas",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (detail.dailyActivity.isNotEmpty()) {
        Text(
            text = "Aktivitas Harian Terbaru:",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            detail.dailyActivity.take(10).forEach { act ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MatchaGreen.copy(alpha = 0.14f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${act.reviewCount}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MatchaGreenDark
                        )
                        Text(
                            text = act.dateKey.takeLast(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (detail.kaiwaLogs.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Forum, contentDescription = null, tint = ToriiOrange, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Riwayat AI Kaiwa (${detail.kaiwaLogs.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
        detail.kaiwaLogs.take(5).forEach { log ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MatchaGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${log.scenarioId} • Skor ${log.score}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (log.summary.isNotBlank()) {
                            Text(
                                text = log.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = "+${log.xpEarned} XP",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ToriiOrange
                    )
                }
            }
        }
    }

    if (detail.tryoutLogs.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.School, contentDescription = null, tint = FujiIndigo, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Riwayat Tryout JLPT/JFT (${detail.tryoutLogs.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
        detail.tryoutLogs.take(5).forEach { log ->
            val label = when (log.examType) {
                "JFT_BASIC" -> "JFT-Basic A2"
                "JLPT_N4" -> "JLPT N4"
                "JLPT_N3" -> "JLPT N3"
                else -> "JLPT N5"
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$label • ${log.scorePercent}% (${log.correctCount}/${log.totalQuestions})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Kelemahan: ${log.weakestSection.ifBlank { "-" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (log.passed) "LULUS" else "ULANG",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (log.passed) MatchaGreen else SakuraCoral
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminMiniBadge(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
