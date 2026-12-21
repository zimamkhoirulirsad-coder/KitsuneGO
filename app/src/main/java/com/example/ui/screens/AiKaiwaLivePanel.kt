package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.LiveKaiwaSessionState
import com.example.data.ai.LiveKaiwaStatus
import com.example.data.ai.LiveTranscriptLine
import com.example.data.local.DEFAULT_GEMINI_LIVE_MODEL
import com.example.data.local.DEFAULT_GEMINI_LIVE_VOICE
import com.example.data.local.LiveKaiwaSettings
import com.example.ui.components.KitsuneLiveMascot
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiKaiwaLivePanel(
    liveState: LiveKaiwaSessionState,
    settings: LiveKaiwaSettings,
    hasMicPermission: Boolean,
    permissionDeniedOnce: Boolean,
    sessionSaved: Boolean,
    historyCount: Int,
    onToggleMute: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onStartLiveSession: () -> Unit,
    onEndLiveSession: () -> Unit,
    onSaveTranscript: () -> Unit,
    onAddLineToFlashcard: (LiveTranscriptLine) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSessionRunning = liveState.status == LiveKaiwaStatus.CONNECTING ||
        liveState.status == LiveKaiwaStatus.LISTENING ||
        liveState.status == LiveKaiwaStatus.SENSEI_SPEAKING

    var showTranscriptSheet by rememberSaveable { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(isSessionRunning) {
        if (isSessionRunning) {
            elapsedSeconds = 0
            while (true) {
                delay(1000L)
                elapsedSeconds += 1
            }
        }
    }

    val timerLabel = remember(elapsedSeconds) {
        val mins = elapsedSeconds / 60
        val secs = elapsedSeconds % 60
        "%02d:%02d".format(mins, secs)
    }

    // If API key is not configured yet, keep the clean onboarding guide card
    if (!settings.hasApiKey && !isSessionRunning && liveState.messages.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KitsuneLiveMascot(
                status = LiveKaiwaStatus.IDLE,
                senseiLevel = 0f,
                micLevel = 0f,
                isMuted = false,
                modifier = Modifier.size(180.dp)
            )
            LiveApiKeyGuideCard(onOpenSettings = onOpenSettings)
        }
        return
    }

    // Full-focus phone call mode UI
    val statusColor = when {
        liveState.status == LiveKaiwaStatus.LISTENING && liveState.isMuted -> Color(0xFF94A3B8)
        liveState.status == LiveKaiwaStatus.LISTENING -> MatchaGreen
        liveState.status == LiveKaiwaStatus.SENSEI_SPEAKING -> Color(0xFF8E95FF)
        liveState.status == LiveKaiwaStatus.CONNECTING -> KobanGold
        liveState.status == LiveKaiwaStatus.ERROR -> SakuraCoral
        else -> Color(0xFFB6BDD6)
    }
    val statusText = when {
        liveState.status == LiveKaiwaStatus.LISTENING && liveState.isMuted -> "Mikrofon dibisukan"
        liveState.status == LiveKaiwaStatus.SENSEI_SPEAKING -> "Sensei bicara"
        liveState.status == LiveKaiwaStatus.LISTENING -> "Mendengarkan..."
        liveState.status == LiveKaiwaStatus.CONNECTING -> "Menghubungkan..."
        liveState.status == LiveKaiwaStatus.ERROR -> "Koneksi terputus"
        liveState.messages.isNotEmpty() -> "Panggilan selesai"
        else -> "Siap menelepon"
    }

    val latestCaption = when {
        liveState.pendingSenseiTranscript.isNotBlank() -> liveState.pendingSenseiTranscript
        liveState.pendingUserTranscript.isNotBlank() -> liveState.pendingUserTranscript
        liveState.messages.isNotEmpty() -> liveState.messages.last().text
        else -> null
    }
    val latestIsUser = when {
        liveState.pendingSenseiTranscript.isNotBlank() -> false
        liveState.pendingUserTranscript.isNotBlank() -> true
        liveState.messages.isNotEmpty() -> liveState.messages.last().isFromUser
        else -> false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF14182D),
                        Color(0xFF1C2240),
                        Color(0xFF101325)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Call Status + Timer + Settings Key Icon
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // History quick icon
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Riwayat transkrip",
                            tint = Color.White.copy(alpha = 0.78f)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Kitsune Sensei",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        )
                        if (isSessionRunning || elapsedSeconds > 0) {
                            Text(
                                text = timerLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.sp
                                )
                            )
                        }
                    }

                    // API key settings quick icon
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = "Pengaturan API key",
                            tint = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                // Status indicator pill
                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                    }
                }
            }

            // 2. Center Hero: Large Live2D-style Kitsune Mascot
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                KitsuneLiveMascot(
                    status = liveState.status,
                    senseiLevel = liveState.senseiLevel,
                    micLevel = liveState.micLevel,
                    isMuted = liveState.isMuted,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .heightIn(min = 240.dp, max = 380.dp)
                )

                Spacer(Modifier.height(10.dp))

                // Subtle single-line caption preview (tap to open full transcript sheet)
                if (latestCaption != null && liveState.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showTranscriptSheet = true }
                    ) {
                        Text(
                            text = (if (latestIsUser) "Kamu: " else "Sensei: ") + latestCaption,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.88f)
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }

                // Compact permission / error banners
                if (permissionDeniedOnce && !hasMicPermission) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KobanGold.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, KobanGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(0.94f)
                    ) {
                        Text(
                            text = "Izin mikrofon diperlukan untuk menelepon Sensei.",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (!liveState.errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SakuraCoral.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, SakuraCoral.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(0.94f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = liveState.errorMessage,
                                style = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(onClick = onOpenSettings) {
                                Text("Cek API Key", color = KobanGold)
                            }
                        }
                    }
                }

                if (sessionSaved && !isSessionRunning && liveState.messages.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MatchaGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Transkrip tersimpan ke riwayat",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MatchaGreen,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // 3. Bottom Phone Call Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Mute / Unmute Microphone
                    PhoneControlButton(
                        icon = if (liveState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        label = if (liveState.isMuted) "Buka Mic" else "Mute",
                        containerColor = if (liveState.isMuted) Color.White else Color.White.copy(alpha = 0.14f),
                        contentColor = if (liveState.isMuted) Color(0xFF14182D) else Color.White,
                        enabled = isSessionRunning,
                        onClick = onToggleMute
                    )

                    // Center: Large End Call / Start Call button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSessionRunning) {
                                        Color(0xFFE53935)
                                    } else {
                                        MatchaGreen
                                    }
                                )
                                .clickable {
                                    if (isSessionRunning) {
                                        onEndLiveSession()
                                    } else {
                                        onStartLiveSession()
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = if (isSessionRunning) Icons.Filled.CallEnd else Icons.Filled.Call,
                                contentDescription = if (isSessionRunning) "Akhiri panggilan" else "Mulai panggilan",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isSessionRunning) "Akhiri" else if (liveState.messages.isNotEmpty()) "Panggil Lagi" else "Telepon",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    // Right: Transcript Bottom Sheet toggle
                    val transcriptCount = liveState.messages.size
                    PhoneControlButton(
                        icon = Icons.Filled.Subtitles,
                        label = if (transcriptCount > 0) "Transkrip ($transcriptCount)" else "Transkrip",
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White,
                        enabled = true,
                        onClick = { showTranscriptSheet = true }
                    )
                }
            }
        }
    }

    if (showTranscriptSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showTranscriptSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            LiveTranscriptSheetContent(
                liveState = liveState,
                sessionSaved = sessionSaved,
                isSessionRunning = isSessionRunning,
                historyCount = historyCount,
                onSaveTranscript = onSaveTranscript,
                onOpenHistory = {
                    showTranscriptSheet = false
                    onOpenHistory()
                },
                onAddLineToFlashcard = { line ->
                    onAddLineToFlashcard(line)
                }
            )
        }
    }
}

@Composable
private fun PhoneControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val alpha = if (enabled) 1f else 0.38f
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(containerColor.copy(alpha = containerColor.alpha * alpha))
                .clickable(enabled = enabled, onClick = onClick)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor.copy(alpha = alpha),
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White.copy(alpha = 0.80f * alpha),
                fontWeight = FontWeight.Medium
            )
        )
    }
}

@Composable
private fun LiveTranscriptSheetContent(
    liveState: LiveKaiwaSessionState,
    sessionSaved: Boolean,
    isSessionRunning: Boolean,
    historyCount: Int,
    onSaveTranscript: () -> Unit,
    onOpenHistory: () -> Unit,
    onAddLineToFlashcard: (LiveTranscriptLine) -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(liveState.messages.size, liveState.pendingUserTranscript, liveState.pendingSenseiTranscript) {
        val total = liveState.messages.size +
            (if (liveState.pendingUserTranscript.isNotBlank()) 1 else 0) +
            (if (liveState.pendingSenseiTranscript.isNotBlank()) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 260.dp, max = 520.dp)
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Transkrip Sesi Ini",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = "Ketuk ikon bookmark untuk jadikan flashcard",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onOpenHistory) {
                Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Riwayat ($historyCount)")
            }
        }

        if (liveState.messages.isEmpty() &&
            liveState.pendingUserTranscript.isBlank() &&
            liveState.pendingSenseiTranscript.isBlank()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(vertical = 36.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada percakapan. Mulai bicara dengan Sensei untuk melihat transkrip di sini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(liveState.messages, key = { it.id }) { line ->
                    LiveTranscriptBubble(
                        line = line,
                        isStreaming = false,
                        onAddToFlashcard = { onAddLineToFlashcard(line) }
                    )
                }
                if (liveState.pendingUserTranscript.isNotBlank()) {
                    item(key = "sheet_pending_user") {
                        LiveTranscriptBubble(
                            line = LiveTranscriptLine("pending_user", true, liveState.pendingUserTranscript),
                            isStreaming = true,
                            onAddToFlashcard = null
                        )
                    }
                }
                if (liveState.pendingSenseiTranscript.isNotBlank()) {
                    item(key = "sheet_pending_sensei") {
                        LiveTranscriptBubble(
                            line = LiveTranscriptLine("pending_sensei", false, liveState.pendingSenseiTranscript),
                            isStreaming = true,
                            onAddToFlashcard = null
                        )
                    }
                }
            }
        }

        val canSave = liveState.messages.isNotEmpty() && !sessionSaved && !isSessionRunning
        if (canSave) {
            Button(
                onClick = onSaveTranscript,
                colors = ButtonDefaults.buttonColors(containerColor = MatchaGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Simpan Transkrip ke Riwayat")
            }
        } else if (sessionSaved && liveState.messages.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MatchaGreen.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MatchaGreenDark, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Transkrip sesi ini sudah tersimpan di riwayat.",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MatchaGreenDark
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveApiKeyGuideCard(onOpenSettings: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = KobanGold.copy(alpha = 0.14f),
        border = BorderStroke(1.2.dp, KobanGoldDark.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    tint = KobanGoldDark,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Masukkan Gemini API Key Pribadi",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Mode Telepon Live memakai API key milikmu sendiri yang hanya disimpan lokal di HP ini — tidak dikirim ke server kami.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Cara dapat API key gratis:",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = FujiIndigo
                    )
                    Text("1. Buka aistudio.google.com/apikey", style = MaterialTheme.typography.bodySmall)
                    Text("2. Login dengan akun Google kamu", style = MaterialTheme.typography.bodySmall)
                    Text("3. Ketuk Create API key lalu salin", style = MaterialTheme.typography.bodySmall)
                    Text("4. Tempel di pengaturan mode Live di sini", style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(
                text = "Tanpa API key, aplikasi dan mode Tektok (STT) tetap berjalan normal.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(containerColor = ToriiOrange),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Masukkan API Key & Mulai Telepon")
            }
        }
    }
}

@Composable
private fun LiveTranscriptBubble(
    line: LiveTranscriptLine,
    isStreaming: Boolean = false,
    onAddToFlashcard: (() -> Unit)?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (line.isFromUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = if (line.isFromUser) 16.dp else 6.dp,
                topEnd = if (line.isFromUser) 6.dp else 16.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            ),
            color = if (line.isFromUser) {
                if (isStreaming) ToriiOrange.copy(alpha = 0.72f) else ToriiOrange
            } else {
                if (isStreaming) FujiIndigo.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            },
            border = if (!line.isFromUser) {
                BorderStroke(1.dp, FujiIndigo.copy(alpha = if (isStreaming) 0.45f else 0.28f))
            } else {
                null
            },
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (line.isFromUser) {
                            if (isStreaming) "Kamu (bicara...)" else "Kamu"
                        } else {
                            if (isStreaming) "Kitsune Sensei (bicara...)" else "Kitsune Sensei"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (line.isFromUser) Color.White.copy(alpha = 0.85f) else FujiIndigo
                    )
                    if (onAddToFlashcard != null && !isStreaming) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = "Jadikan flashcard",
                            tint = if (line.isFromUser) Color.White.copy(alpha = 0.9f) else MatchaGreenDark,
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onAddToFlashcard)
                        )
                    }
                }
                Text(
                    text = line.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (line.isFromUser) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (line.isFromUser) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun LiveKaiwaSettingsDialog(
    initialSettings: LiveKaiwaSettings,
    onSave: (apiKey: String, model: String, voice: String) -> Unit,
    onDismiss: () -> Unit
) {
    var apiKey by remember(initialSettings.apiKey) { mutableStateOf(initialSettings.apiKey) }
    var showKey by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "API Key Mode Live",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "API key hanya disimpan lokal di perangkat ini dan tidak pernah ditulis ke log.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Gemini API Key") },
                    placeholder = { Text("Tempel key dari aistudio.google.com/apikey") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showKey) "Sembunyikan key" else "Lihat key"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FujiIndigo.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Model: $DEFAULT_GEMINI_LIVE_MODEL • Suara: $DEFAULT_GEMINI_LIVE_VOICE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = FujiIndigo,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        apiKey.trim(),
                        DEFAULT_GEMINI_LIVE_MODEL,
                        DEFAULT_GEMINI_LIVE_VOICE
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ToriiOrange)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
