package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AppThemeMode
import com.example.data.local.ReminderSettings
import com.example.data.local.UserOnboardingProfile
import com.example.ui.components.CelebrationType
import com.example.ui.components.LocalBottomBarClearance
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.AnkiDashboardData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnkiStatsProfileScreen(
    data: AnkiDashboardData,
    userEmail: String?,
    isAdmin: Boolean = false,
    isGuest: Boolean = false,
    themeMode: AppThemeMode,
    reminderSettings: ReminderSettings,
    onboardingProfile: UserOnboardingProfile = UserOnboardingProfile(),
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onUpdatePreferences: (showFurigana: Boolean, showRomaji: Boolean, dailyCardGoal: Int) -> Unit,
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onSendTestReminder: () -> Unit,
    onEditLearningProfile: () -> Unit = {},
    onOpenAdminDashboard: () -> Unit = {},
    onOpenLeaderboardQuests: (initialTab: Int) -> Unit = {},
    soundEffectsEnabled: Boolean = true,
    onToggleSoundEffects: (Boolean) -> Unit = {},
    onPreviewCelebration: (CelebrationType) -> Unit = {},
    onSignOut: () -> Unit,
    scrollToTopTrigger: Int,
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LocalBottomBarClearance.current
    var showLicensesDialog by remember { mutableStateOf(false) }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) scrollState.animateScrollTo(0)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateReminder(true, reminderSettings.hour, reminderSettings.minute)
        }
    }

    // Precomputed off-main-thread SRS statistics (zero O(N) UI-thread loops)
    val totalCards = data.allCards.size
    val newCount = data.statsNewCount
    val learningCount = data.statsLearningCount
    val reviewCount = data.statsReviewCount
    val masteredCount = data.statsMasteredCount
    val totalReviews = data.totalLifetimeReviews
    val retentionPercent = data.retentionPercent

    // Last 35 days (5 weeks x 7 days) for Anki Review Heatmap
    val last35Days = remember(data.dailyReviewHistory) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -34)
        (0 until 35).map {
            val key = sdf.format(cal.time)
            val count = data.dailyReviewHistory[key] ?: 0
            cal.add(Calendar.DAY_OF_YEAR, 1)
            key to count
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val screenWidth = maxWidth
        val metrics = computeResponsiveMetrics(screenWidth, maxHeight)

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
            // 1. Account Header
            TactileCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = null,
                        tint = ToriiOrange,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = data.profile.displayName.ifBlank { if (isGuest) "Tamu Kitsune" else "Pembelajar Kitsune" },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                isGuest -> "Mode Tamu • Progres tersimpan lokal di perangkat"
                                !userEmail.isNullOrBlank() -> "$userEmail • Tersinkron Cloud"
                                else -> "Tersinkronisasi Cloud Database"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isGuest) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ToriiOrange.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Tamu",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ToriiOrange,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 1-social. Leaderboard & Misi Mingguan Card
            TactileCard(borderColor = KobanGold.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = KobanGold,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Leaderboard & Misi Mingguan",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val rankText = data.myLeaderboardRank?.let { "Peringkat #$it" } ?: "Peringkat Cloud Aktif"
                        val questText = if (data.claimableQuestCount > 0) {
                            "${data.claimableQuestCount} hadiah misi siap diklaim!"
                        } else {
                            "${data.weeklyQuests.count { it.isCompleted }}/${data.weeklyQuests.size} misi selesai minggu ini"
                        }
                        Text(
                            text = "$rankText • $questText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Tactile3DButton(
                        text = if (data.claimableQuestCount > 0) "Klaim Misi (${data.claimableQuestCount})" else "Misi Mingguan",
                        onClick = { onOpenLeaderboardQuests(0) },
                        containerColor = MatchaGreen,
                        shadowColor = MatchaGreenDark,
                        modifier = Modifier.weight(1f),
                        testTag = "stats_open_quests_button"
                    )
                    Tactile3DButton(
                        text = "Leaderboard",
                        onClick = { onOpenLeaderboardQuests(1) },
                        containerColor = ToriiOrange,
                        shadowColor = ToriiOrangeDark,
                        modifier = Modifier.weight(1f),
                        testTag = "stats_open_leaderboard_button"
                    )
                }
            }

            // 1a. Admin Dashboard Card (strictly visible only for verified admin account)
            if (isAdmin) {
                TactileCard(borderColor = FujiIndigo.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = FujiIndigo,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dashboard Admin Database",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pantau semua akun pengguna, progres SRS, streak, dan riwayat AI Kaiwa secara real-time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Tactile3DButton(
                        text = "Buka Dashboard Admin",
                        onClick = onOpenAdminDashboard,
                        leadingIcon = Icons.Filled.AdminPanelSettings,
                        containerColor = FujiIndigo,
                        shadowColor = SoraBlueDark,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "stats_open_admin_dashboard_button"
                    )
                }
            }

            // 1b. Learning Needs Profile Card (re-open interactive onboarding anytime)
            TactileCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = ToriiOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Profil Kebutuhan Belajar",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tujuan: ${onboardingProfile.goal.title}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Level: ${onboardingProfile.level.shortLabel} • Rekomendasi: ${onboardingProfile.recommendedDeckLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    onboardingProfile.focusCategories.forEach { cat ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ToriiOrange.copy(alpha = 0.13f)
                        ) {
                            Text(
                                text = cat.labelId,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ToriiOrange,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onEditLearningProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_edit_onboarding_button")
                ) {
                    Text("Atur Ulang Kebutuhan Belajar")
                }
            }

            // 2. Stat Grid (4-column on tablets, 2x2 on phones)
            if (screenWidth >= 760.dp) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatsTile(Icons.Filled.LocalFireDepartment, "${data.profile.streakCount} hari", "Streak", ToriiOrange, Modifier.weight(1f))
                    StatsTile(Icons.Filled.TrendingUp, "$retentionPercent%", "Retensi", MatchaGreen, Modifier.weight(1f))
                    StatsTile(Icons.Filled.Style, "$totalReviews", "Total Ulasan", SoraBlue, Modifier.weight(1f))
                    StatsTile(Icons.Filled.CheckCircle, "$masteredCount", "Kartu Matang", FujiIndigo, Modifier.weight(1f))
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatsTile(Icons.Filled.LocalFireDepartment, "${data.profile.streakCount} hari", "Streak", ToriiOrange, Modifier.weight(1f))
                    StatsTile(Icons.Filled.TrendingUp, "$retentionPercent%", "Retensi", MatchaGreen, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatsTile(Icons.Filled.Style, "$totalReviews", "Total Ulasan", SoraBlue, Modifier.weight(1f))
                    StatsTile(Icons.Filled.CheckCircle, "$masteredCount", "Kartu Matang", FujiIndigo, Modifier.weight(1f))
                }
            }

            // 3. Anki 35-Day Review Heatmap (width-bounded on tablets so cells stay crisp)
            TactileCard {
                Text(
                    text = "Kalender Aktivitas (35 Hari Terakhir)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Hari ini: ${data.todayReviewedCount} kartu diulas",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    last35Days.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            week.forEach { (_, count) ->
                                val cellColor = when {
                                    count == 0 -> MaterialTheme.colorScheme.surfaceVariant
                                    count < 10 -> MatchaGreen.copy(alpha = 0.35f)
                                    count < 25 -> MatchaGreen.copy(alpha = 0.65f)
                                    else -> MatchaGreen
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cellColor)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Card Maturity Breakdown
            TactileCard {
                Text(
                    text = "Distribusi Kematangan ($totalCards kartu)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(999.dp))
                ) {
                    val safeTotal = totalCards.coerceAtLeast(1).toFloat()
                    if (masteredCount > 0) Box(Modifier.weight(masteredCount / safeTotal).fillMaxSize().background(FujiIndigo))
                    if (reviewCount > 0) Box(Modifier.weight(reviewCount / safeTotal).fillMaxSize().background(MatchaGreen))
                    if (learningCount > 0) Box(Modifier.weight(learningCount / safeTotal).fillMaxSize().background(ToriiOrange))
                    if (newCount > 0) Box(Modifier.weight(newCount / safeTotal).fillMaxSize().background(SoraBlue.copy(alpha = 0.5f)))
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LegendDot("Baru", newCount, SoraBlue)
                    LegendDot("Belajar", learningCount, ToriiOrange)
                    LegendDot("Ulas", reviewCount, MatchaGreen)
                    LegendDot("Matang", masteredCount, FujiIndigo)
                }
            }

            // 5. Study Preferences & Theme
            TactileCard {
                Text(
                    text = "Pengaturan Hafalan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Target Kartu per Hari:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(10, 20, 30, 50).forEach { goal ->
                        FilterChip(
                            selected = data.dailyCardGoal == goal,
                            onClick = { onUpdatePreferences(data.profile.showFurigana, data.profile.showRomaji, goal) },
                            label = { Text("$goal") }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tampilkan Furigana di depan kartu",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = data.profile.showFurigana,
                        onCheckedChange = { onUpdatePreferences(it, data.profile.showRomaji, data.dailyCardGoal) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tampilkan Romaji di depan kartu",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = data.profile.showRomaji,
                        onCheckedChange = { onUpdatePreferences(data.profile.showFurigana, it, data.dailyCardGoal) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Efek suara kuis & perayaan streak",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = soundEffectsEnabled,
                        onCheckedChange = onToggleSoundEffects,
                        modifier = Modifier.testTag("stats_sound_effects_switch")
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tema Tampilan:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        Triple(AppThemeMode.SYSTEM, "Sistem", Icons.Filled.BrightnessAuto),
                        Triple(AppThemeMode.LIGHT, "Terang", Icons.Filled.LightMode),
                        Triple(AppThemeMode.DARK, "Gelap", Icons.Filled.DarkMode)
                    ).forEach { (mode, label, icon) ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ToriiOrange.copy(alpha = 0.16f),
                                selectedLabelColor = ToriiOrange
                            )
                        )
                    }
                }
            }

            // 6. Daily Review Reminder
            TactileCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = KobanGold, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Pengingat Ulasan Harian", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = String.format("Setiap pukul %02d:%02d", reminderSettings.hour, reminderSettings.minute),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = reminderSettings.enabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onUpdateReminder(enable, reminderSettings.hour, reminderSettings.minute)
                            }
                        }
                    )
                }
            }

            // 6b. Tentang & Lisensi Materi (Wajib tampil sesuai lisensi dataset)
            TactileCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = SoraBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tentang & Lisensi Materi",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "165 deck • 10.081 kartu • 429 soal tryout (EDRDG CC BY-SA 4.0, MIT, ©The Japan Foundation)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showLicensesDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_open_licenses_button")
                ) {
                    Text("Lihat Atribusi & Lisensi Lengkap")
                }
            }

            // 7. Sign Out / Switch to Google Sign-In
            Tactile3DButton(
                text = if (isGuest) "Masuk dengan Google (Sinkron Cloud)" else "Keluar Akun Google",
                onClick = onSignOut,
                leadingIcon = Icons.AutoMirrored.Filled.Logout,
                containerColor = if (isGuest) ToriiOrange else MaterialTheme.colorScheme.surfaceVariant,
                shadowColor = if (isGuest) ToriiOrangeDark else MaterialTheme.colorScheme.outline,
                contentColor = if (isGuest) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
                testTag = "stats_sign_out_button"
            )
        }
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = {
                Text(
                    text = "Tentang & Lisensi Materi KitsuneGo",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Cakupan Materi (165 Deck • 10.081 Kartu • 429 Soal):",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "JLPT tidak menerbitkan daftar resmi kosakata, kanji, atau tata bahasa per level, dan soal ujian asli JLPT/JFT-Basic tidak dipublikasikan. Materi JLPT dan soal tryout di KitsuneGo adalah gabungan dataset terbuka komunitas berlisensi jelas dan soal latihan (simulasi format resmi).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Atribusi Dataset:",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "• Kanji: KANJIDIC2 / JMdict © Electronic Dictionary Research and Development Group (EDRDG), CC BY-SA 4.0; level JLPT oleh Jonathan Waller (tanos.co.uk), CC BY, melalui kanji-data oleh David Gouveia (MIT).\n" +
                            "• Kotoba: OpenJLPT (CC BY-SA 4.0; hulu Jonathan Waller CC BY + JMdict CC BY-SA 4.0, contoh kalimat Tatoeba CC BY 2.0 FR) dan open-anki-jlpt-decks (MIT, data Jonathan Waller CC BY).\n" +
                            "• Bunpou JLPT: nihongo-mono (MIT License, Copyright Stefanus Ndaru Wedhatama).\n" +
                            "• Soal Latihan JLPT: Jake627520/japanese-kana-learning (MIT License, Copyright 2026 Jake Chiu).\n" +
                            "• Materi Irodori (A1–A2) & 9 Contoh Soal Resmi JFT-Basic: ©The Japan Foundation.\n" +
                            "• Arti & Penjelasan Bahasa Indonesia: materi lokal KitsuneGo + terjemahan Esum (12 Des 2026).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Pemberitahuan Lisensi MIT (nihongo-mono & japanese-kana-learning):",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, subject to the above copyright notices and this permission notice being included in all copies or substantial portions of the Software. THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text("Tutup", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun StatsTile(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    TactileCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, count: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "$label ($count)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
