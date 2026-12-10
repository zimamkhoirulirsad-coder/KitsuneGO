package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import com.example.data.anki.CardSrsState
import com.example.data.local.AppThemeMode
import com.example.data.local.ReminderSettings
import com.example.ui.components.LiquidGlassBarContentClearance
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

@Composable
fun AnkiStatsProfileScreen(
    data: AnkiDashboardData,
    userEmail: String?,
    isGuest: Boolean,
    themeMode: AppThemeMode,
    reminderSettings: ReminderSettings,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onUpdatePreferences: (showFurigana: Boolean, showRomaji: Boolean, dailyCardGoal: Int) -> Unit,
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onSendTestReminder: () -> Unit,
    onConnectGoogle: (() -> Unit)?,
    onSignOut: () -> Unit,
    scrollToTopTrigger: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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

    // Aggregate SRS statistics
    val totalCards = data.allCards.size
    val newCount = data.allCards.count { (data.srsProgress[it.id]?.state ?: CardSrsState.NEW) == CardSrsState.NEW }
    val learningCount = data.allCards.count { data.srsProgress[it.id]?.state == CardSrsState.LEARNING }
    val reviewCount = data.allCards.count { data.srsProgress[it.id]?.state == CardSrsState.REVIEW }
    val masteredCount = data.allCards.count { data.srsProgress[it.id]?.state == CardSrsState.MASTERED }

    val totalReviews = data.srsProgress.values.sumOf { it.totalReviews }
    val totalCorrect = data.srsProgress.values.sumOf { it.correctReviews }
    val retentionPercent = if (totalReviews > 0) ((totalCorrect * 100) / totalReviews) else 0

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
        val metrics = computeResponsiveMetrics(maxWidth, maxHeight)

        Column(
            modifier = Modifier
                .widthIn(max = metrics.contentMaxWidth)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding,
                    top = 12.dp,
                    bottom = LiquidGlassBarContentClearance + navBarBottom + 20.dp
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
                            text = data.profile.displayName.ifBlank { "Pembelajar Kitsune" },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isGuest) "Mode Tamu (Tersimpan di perangkat)" else (userEmail ?: "Tersinkronisasi Cloud"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isGuest && onConnectGoogle != null) {
                    Spacer(Modifier.height(10.dp))
                    Tactile3DButton(
                        text = "Hubungkan Akun Google (Backup Cloud)",
                        onClick = onConnectGoogle,
                        containerColor = SoraBlue,
                        shadowColor = SoraBlueDark,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 2. Stat Grid (2x2)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatsTile(Icons.Filled.LocalFireDepartment, "${data.profile.streakCount} hari", "Streak", ToriiOrange, Modifier.weight(1f))
                StatsTile(Icons.Filled.TrendingUp, "$retentionPercent%", "Retensi", MatchaGreen, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatsTile(Icons.Filled.Style, "$totalReviews", "Total Ulasan", SoraBlue, Modifier.weight(1f))
                StatsTile(Icons.Filled.CheckCircle, "$masteredCount", "Kartu Matang", FujiIndigo, Modifier.weight(1f))
            }

            // 3. Anki 35-Day Review Heatmap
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

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Text("Tampilkan Furigana di depan kartu", style = MaterialTheme.typography.bodyMedium)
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
                    Text("Tampilkan Romaji di depan kartu", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = data.profile.showRomaji,
                        onCheckedChange = { onUpdatePreferences(data.profile.showFurigana, it, data.dailyCardGoal) }
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tema Tampilan:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSendTestReminder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Kirim Tes Notifikasi")
                }
            }

            // 7. Sign Out
            Tactile3DButton(
                text = if (isGuest) "Kembali ke Halaman Masuk" else "Keluar Akun Google",
                onClick = onSignOut,
                leadingIcon = Icons.AutoMirrored.Filled.Logout,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                shadowColor = MaterialTheme.colorScheme.outline,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
                testTag = "stats_sign_out_button"
            )
        }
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
