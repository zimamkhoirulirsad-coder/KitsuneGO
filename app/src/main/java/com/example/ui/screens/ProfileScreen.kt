package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.IrodoriCatalog
import com.example.data.firebase.CardMastery
import com.example.data.firebase.KaiwaLog
import com.example.data.firebase.UnitProgress
import com.example.data.firebase.UserProfile
import com.example.data.local.AppThemeMode
import com.example.data.local.ReminderSettings
import com.example.data.notifications.StreakReminderScheduler
import com.example.ui.components.LiquidGlassBarContentClearance
import com.example.ui.components.ScoreBadge
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.MatchaGreenSoft
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SakuraCoralDark
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueSoft
import com.example.ui.theme.ToriiOrange
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.ToriiOrangeSoft
import com.example.ui.theme.computeResponsiveMetrics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    userEmail: String?,
    unitProgress: Map<String, UnitProgress>,
    cardMastery: Map<String, CardMastery>,
    kaiwaLogs: List<KaiwaLog>,
    onUpdatePreferences: (showFurigana: Boolean, showRomaji: Boolean, dailyGoalXp: Int) -> Unit,
    onRefillHearts: () -> Unit,
    onSignOut: () -> Unit,
    isGuest: Boolean = false,
    onConnectGoogle: (() -> Unit)? = null,
    reminderSettings: ReminderSettings = ReminderSettings(),
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit = { _, _, _ -> },
    onSendTestReminder: () -> Unit = {},
    nativeAudioBaseUrl: String = "",
    cachedAudioSummary: String = "0 track (0 KB)",
    onSaveNativeAudioUrl: (String) -> Unit = {},
    onClearAudioCache: () -> Unit = {},
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    scrollToTopTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var audioUrlDraft by remember(nativeAudioBaseUrl) { mutableStateOf(nativeAudioBaseUrl) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
        }
        pendingNotificationAction = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (StreakReminderScheduler.hasNotificationPermission(context)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            scrollState.animateScrollTo(0)
        }
    }

    val catalogVersion by IrodoriCatalog.catalogVersion.collectAsStateWithLifecycle()
    val allUnits = remember(catalogVersion) { IrodoriCatalog.getAllUnits() }
    val completedUnits = allUnits.count { unitProgress[it.id]?.completed == true }
    val masteredCards = cardMastery.values.count { it.masteryLevel >= 2 }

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
                .padding(horizontal = metrics.horizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Learner Identity Banner
            TactileCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_kitsunego_fg_1796776859942),
                        contentDescription = "Avatar KitsuneGo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, ToriiOrange, CircleShape)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (isGuest) {
                            Text(
                                text = "Mode Tamu • Tersimpan lokal di perangkat",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoraBlue
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ToriiOrangeSoft
                        ) {
                            Text(
                                text = "Pelajar Irodori 入門 • Bab 0",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ToriiOrangeDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Guest Cloud Sync Upgrade Banner
            if (isGuest && onConnectGoogle != null) {
                TactileCard(
                    containerColor = SoraBlue.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surface),
                    borderColor = SoraBlue
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = null,
                            tint = SoraBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Simpan Progres ke Cloud",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Kamu sedang memakai Mode Tamu. Masuk dengan Google agar XP, streak, dan penguasaan Kanji tersinkron otomatis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Tactile3DButton(
                        text = "Masuk dengan Google",
                        onClick = onConnectGoogle,
                        containerColor = ToriiOrange,
                        shadowColor = ToriiOrangeDark,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "profile_google_sign_in_button"
                    )
                }
            }

            // Gamification Stats Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatTile(
                    icon = Icons.Filled.LocalFireDepartment,
                    value = "${profile.streakCount} Hari",
                    label = "Streak",
                    tint = ToriiOrange,
                    modifier = Modifier.weight(1f)
                )
                ProfileStatTile(
                    icon = Icons.Filled.Bolt,
                    value = "${profile.xp}",
                    label = "Total XP",
                    tint = KobanGoldDark,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatTile(
                    icon = Icons.Filled.Diamond,
                    value = "${profile.gems}",
                    label = "Koban",
                    tint = SoraBlue,
                    modifier = Modifier.weight(1f)
                )
                ProfileStatTile(
                    icon = Icons.Filled.Favorite,
                    value = "${profile.hearts} / 5",
                    label = "Hati Aktif",
                    tint = SakuraCoral,
                    modifier = Modifier.weight(1f)
                )
            }

            // Heart Refill Shop Card
            if (profile.hearts < 5) {
                TactileCard(
                    containerColor = ToriiOrange.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surface),
                    borderColor = ToriiOrange
                ) {
                    Text(
                        text = "Isi Ulang Hati",
                        style = MaterialTheme.typography.titleMedium,
                        color = ToriiOrange
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tukar 20 Koban untuk memulihkan Hati kembali penuh (5/5).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Tactile3DButton(
                        text = "Pulihkan Hati (20 Koban)",
                        onClick = onRefillHearts,
                        containerColor = SakuraCoral,
                        shadowColor = SakuraCoralDark,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "refill_hearts_button"
                    )
                }
            }

            // Kitsune Badges Section
            TactileCard {
                Text(
                    text = "Lencana Kitsune",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AchievementBadge(
                        icon = Icons.Filled.School,
                        title = "Murid Baru",
                        unlocked = completedUnits >= 1
                    )
                    AchievementBadge(
                        icon = Icons.Filled.EmojiEvents,
                        title = "Master Bab 0",
                        unlocked = completedUnits >= IrodoriCatalog.bab0Units.size
                    )
                    AchievementBadge(
                        icon = Icons.Filled.Mic,
                        title = "Berani Kaiwa",
                        unlocked = kaiwaLogs.isNotEmpty()
                    )
                    AchievementBadge(
                        icon = Icons.Filled.Style,
                        title = "Hafal 5 Kartu",
                        unlocked = masteredCards >= 5
                    )
                }
            }

            // Display & Goal Preferences
            TactileCard {
                Text(
                    text = "Pengaturan Belajar",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tampilkan Furigana", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Cara baca Hiragana di atas Kanji",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile.showFurigana,
                        onCheckedChange = { checked ->
                            onUpdatePreferences(checked, profile.showRomaji, profile.dailyGoalXp)
                        },
                        modifier = Modifier.testTag("toggle_furigana")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tampilkan Romaji", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Bantu baca alfabet Latin untuk pemula",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile.showRomaji,
                        onCheckedChange = { checked ->
                            onUpdatePreferences(profile.showFurigana, checked, profile.dailyGoalXp)
                        },
                        modifier = Modifier.testTag("toggle_romaji")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Text("Target XP Harian", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 50, 100).forEach { goal ->
                        FilterChip(
                            selected = profile.dailyGoalXp == goal,
                            onClick = { onUpdatePreferences(profile.showFurigana, profile.showRomaji, goal) },
                            label = { Text("$goal XP") }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Text("Mode Tampilan (Gelap / Terang)", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = themeMode == AppThemeMode.SYSTEM,
                        onClick = { onSelectThemeMode(AppThemeMode.SYSTEM) },
                        leadingIcon = {
                            Icon(Icons.Filled.BrightnessAuto, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Auto") },
                        modifier = Modifier.testTag("theme_mode_system")
                    )
                    FilterChip(
                        selected = themeMode == AppThemeMode.LIGHT,
                        onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
                        leadingIcon = {
                            Icon(Icons.Filled.LightMode, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Terang") },
                        modifier = Modifier.testTag("theme_mode_light")
                    )
                    FilterChip(
                        selected = themeMode == AppThemeMode.DARK,
                        onClick = { onSelectThemeMode(AppThemeMode.DARK) },
                        leadingIcon = {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Gelap") },
                        modifier = Modifier.testTag("theme_mode_dark")
                    )
                }
            }

            // Daily Streak Reminder Card
            TactileCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = ToriiOrange,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Pengingat Streak Harian",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Notifikasi ramah Kitsune + Kotoba harian",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = reminderSettings.enabled,
                        onCheckedChange = { wantEnabled ->
                            if (wantEnabled) {
                                runWithNotificationPermission {
                                    onUpdateReminder(true, reminderSettings.hour, reminderSettings.minute)
                                }
                            } else {
                                onUpdateReminder(false, reminderSettings.hour, reminderSettings.minute)
                            }
                        },
                        modifier = Modifier.testTag("toggle_streak_reminder")
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("Pilih Jam Pengingat:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Pair(7, 30), Pair(19, 0), Pair(21, 0)).forEach { (h, m) ->
                        val label = String.format("%02d:%02d", h, m)
                        FilterChip(
                            selected = reminderSettings.hour == h && reminderSettings.minute == m,
                            onClick = {
                                runWithNotificationPermission {
                                    onUpdateReminder(true, h, m)
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        runWithNotificationPermission { onSendTestReminder() }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_streak_notification_button")
                ) {
                    Text("Kirim Tes Notifikasi Sekarang")
                }
            }

            // Native Irodori Audio Cloud URL & Cache Card
            TactileCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CloudQueue,
                        contentDescription = null,
                        tint = SoraBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Audio Native Irodori & Cache",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Opsional: tempel URL folder MP3 Irodori (Cloudflare R2 / GitHub Releases / Firebase Storage) agar aplikasi memutar & menyimpan cache audio native per bab tanpa memperbesar APK.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = audioUrlDraft,
                    onValueChange = { audioUrlDraft = it },
                    placeholder = { Text("https://cdn.contoh.com/irodori-audio") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("native_audio_url_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onSaveNativeAudioUrl(audioUrlDraft) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_native_audio_url_button")
                    ) {
                        Text("Simpan URL")
                    }
                    OutlinedButton(
                        onClick = onClearAudioCache,
                        modifier = Modifier.testTag("clear_audio_cache_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bersihkan")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Cache offline saat ini: $cachedAudioSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Recent Kaiwa History
            if (kaiwaLogs.isNotEmpty()) {
                TactileCard {
                    Text(
                        text = "Riwayat Kaiwa Terbaru",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    kaiwaLogs.take(4).forEach { log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (log.mode == "pronunciation") "Latihan Pengucapan" else "Roleplay AI Sensei",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SoraBlue
                                )
                                Text(
                                    text = log.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            ScoreBadge(score = log.score)
                        }
                    }
                }
            }

            // Sign Out / Exit Guest Button
            Tactile3DButton(
                text = if (isGuest) "Kembali ke Halaman Masuk" else "Keluar Akun Google",
                onClick = onSignOut,
                leadingIcon = Icons.AutoMirrored.Filled.Logout,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                shadowColor = MaterialTheme.colorScheme.outline,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
                testTag = "sign_out_button"
            )

            Spacer(
                Modifier
                    .navigationBarsPadding()
                    .height(LiquidGlassBarContentClearance)
            )
        }
    }
}

@Composable
private fun ProfileStatTile(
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
                    style = MaterialTheme.typography.titleLarge,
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
private fun AchievementBadge(
    icon: ImageVector,
    title: String,
    unlocked: Boolean
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (unlocked) MatchaGreenSoft else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.5.dp,
            if (unlocked) MatchaGreen else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (unlocked) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (unlocked) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
