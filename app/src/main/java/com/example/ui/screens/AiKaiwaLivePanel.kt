package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ai.GeminiLiveKaiwaClient
import com.example.data.ai.KaiwaScenarioPreset
import com.example.data.ai.KaiwaScenarios
import com.example.data.ai.LiveKaiwaSessionState
import com.example.data.ai.LiveKaiwaStatus
import com.example.data.ai.LiveSenseiRole
import com.example.data.ai.LiveTranscriptLine
import com.example.data.local.DEFAULT_GEMINI_LIVE_MODEL
import com.example.data.local.GEMINI_LIVE_VOICES
import com.example.data.local.JapaneseLevel
import com.example.data.local.LiveKaiwaSettings
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange

@Composable
fun AiKaiwaLivePanel(
    liveState: LiveKaiwaSessionState,
    settings: LiveKaiwaSettings,
    selectedChapter: String,
    selectedScenario: KaiwaScenarioPreset,
    selectedLevel: JapaneseLevel,
    selectedRole: LiveSenseiRole,
    hasMicPermission: Boolean,
    permissionDeniedOnce: Boolean,
    sessionSaved: Boolean,
    onSelectChapter: (String) -> Unit,
    onSelectScenario: (KaiwaScenarioPreset) -> Unit,
    onSelectLevel: (JapaneseLevel) -> Unit,
    onSelectRole: (LiveSenseiRole) -> Unit,
    onOpenSettings: () -> Unit,
    onStartLiveSession: () -> Unit,
    onEndLiveSession: () -> Unit,
    onSaveTranscript: () -> Unit,
    onAddLineToFlashcard: (LiveTranscriptLine) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSessionRunning = liveState.status == LiveKaiwaStatus.CONNECTING ||
        liveState.status == LiveKaiwaStatus.LISTENING ||
        liveState.status == LiveKaiwaStatus.SENSEI_SPEAKING

    val listState = rememberLazyListState()
    LaunchedEffect(
        liveState.messages.size,
        liveState.pendingUserTranscript,
        liveState.pendingSenseiTranscript
    ) {
        val totalItems = liveState.messages.size +
            (if (liveState.pendingUserTranscript.isNotBlank()) 1 else 0) +
            (if (liveState.pendingSenseiTranscript.isNotBlank()) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Setup & Guide / Live Transcript Area
        if (!settings.hasApiKey && !isSessionRunning && liveState.messages.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiveApiKeyGuideCard(onOpenSettings = onOpenSettings)
                LiveContextSelectorCard(
                    selectedChapter = selectedChapter,
                    selectedScenario = selectedScenario,
                    selectedLevel = selectedLevel,
                    selectedRole = selectedRole,
                    enabled = true,
                    onSelectChapter = onSelectChapter,
                    onSelectScenario = onSelectScenario,
                    onSelectLevel = onSelectLevel,
                    onSelectRole = onSelectRole
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isSessionRunning) {
                    item(key = "live_context_selector") {
                        LiveContextSelectorCard(
                            selectedChapter = selectedChapter,
                            selectedScenario = selectedScenario,
                            selectedLevel = selectedLevel,
                            selectedRole = selectedRole,
                            enabled = true,
                            onSelectChapter = onSelectChapter,
                            onSelectScenario = onSelectScenario,
                            onSelectLevel = onSelectLevel,
                            onSelectRole = onSelectRole
                        )
                    }
                } else {
                    item(key = "live_active_banner") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FujiIndigo.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, FujiIndigo.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = FujiIndigo,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$selectedChapter • ${selectedScenario.title} • ${selectedRole.label} • ${selectedLevel.shortLabel}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = FujiIndigo
                                )
                            }
                        }
                    }
                }

                if (permissionDeniedOnce && !hasMicPermission) {
                    item(key = "live_mic_denied") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = KobanGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, KobanGoldDark.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Izin mikrofon (RECORD_AUDIO) diperlukan untuk mode Live dua arah. Izinkan mikrofon saat diminta atau aktifkan di Pengaturan HP.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (!liveState.errorMessage.isNullOrBlank()) {
                    item(key = "live_error_banner") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SakuraCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SakuraCoral.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Gagal Mode Live",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SakuraCoral
                                )
                                Text(
                                    text = liveState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(onClick = onOpenSettings) {
                                    Text("Cek API Key / Model")
                                }
                            }
                        }
                    }
                }

                items(liveState.messages, key = { it.id }) { line ->
                    LiveTranscriptBubble(
                        line = line,
                        roleLabel = selectedRole.label,
                        onAddToFlashcard = { onAddLineToFlashcard(line) }
                    )
                }

                if (liveState.pendingUserTranscript.isNotBlank()) {
                    item(key = "live_pending_user") {
                        LiveTranscriptBubble(
                            line = LiveTranscriptLine(
                                id = "pending_user",
                                isFromUser = true,
                                text = liveState.pendingUserTranscript
                            ),
                            roleLabel = selectedRole.label,
                            isStreaming = true,
                            onAddToFlashcard = null
                        )
                    }
                }

                if (liveState.pendingSenseiTranscript.isNotBlank()) {
                    item(key = "live_pending_sensei") {
                        LiveTranscriptBubble(
                            line = LiveTranscriptLine(
                                id = "pending_sensei",
                                isFromUser = false,
                                text = liveState.pendingSenseiTranscript
                            ),
                            roleLabel = selectedRole.label,
                            isStreaming = true,
                            onAddToFlashcard = null
                        )
                    }
                }

                if (sessionSaved && !isSessionRunning && liveState.messages.isNotEmpty()) {
                    item(key = "live_saved_banner") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MatchaGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MatchaGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MatchaGreenDark, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Transkrip Live tersimpan di riwayat kaiwa!",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MatchaGreenDark
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Live Control Console
        LiveSessionConsole(
            status = liveState.status,
            isSessionRunning = isSessionRunning,
            hasApiKey = settings.hasApiKey,
            hasMicPermission = hasMicPermission,
            micLevel = liveState.micLevel,
            voiceName = settings.voice,
            modelName = settings.model,
            canSave = !isSessionRunning && liveState.messages.isNotEmpty() && !sessionSaved,
            sessionSaved = sessionSaved,
            onOpenSettings = onOpenSettings,
            onStartOrEnd = {
                if (!settings.hasApiKey) {
                    onOpenSettings()
                } else if (isSessionRunning) {
                    onEndLiveSession()
                } else {
                    onStartLiveSession()
                }
            },
            onSaveTranscript = onSaveTranscript
        )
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
                text = "Mode Live suara dua arah (gaya Jarvis) memakai API key milikmu sendiri yang hanya disimpan lokal di HP ini — tidak dikirim ke server kami.",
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
                Text("Buka Pengaturan Live & Tempel Key")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveContextSelectorCard(
    selectedChapter: String,
    selectedScenario: KaiwaScenarioPreset,
    selectedLevel: JapaneseLevel,
    selectedRole: LiveSenseiRole,
    enabled: Boolean,
    onSelectChapter: (String) -> Unit,
    onSelectScenario: (KaiwaScenarioPreset) -> Unit,
    onSelectLevel: (JapaneseLevel) -> Unit,
    onSelectRole: (LiveSenseiRole) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Konteks Sesi Live",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // 1. Bab Irodori (Bebas + Bab 1-14)
            Text(
                text = "Bab (Irodori)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(GeminiLiveKaiwaClient.IRODORI_CHAPTER_OPTIONS, key = { it }) { chapter ->
                    FilterChip(
                        selected = chapter == selectedChapter,
                        enabled = enabled,
                        onClick = { onSelectChapter(chapter) },
                        label = { Text(chapter, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ToriiOrange.copy(alpha = 0.16f),
                            selectedLabelColor = ToriiOrange
                        )
                    )
                }
            }

            // 2. Situasi (existing KaiwaScenarios)
            Text(
                text = "Situasi",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(KaiwaScenarios.presets, key = { "live_sc_${it.id}" }) { preset ->
                    FilterChip(
                        selected = preset.id == selectedScenario.id,
                        enabled = enabled,
                        onClick = { onSelectScenario(preset) },
                        label = { Text(preset.title, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FujiIndigo.copy(alpha = 0.16f),
                            selectedLabelColor = FujiIndigo
                        )
                    )
                }
            }

            // 3. Level (existing JapaneseLevel)
            Text(
                text = "Level",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                JapaneseLevel.entries.forEach { level ->
                    FilterChip(
                        selected = level == selectedLevel,
                        enabled = enabled,
                        onClick = { onSelectLevel(level) },
                        label = { Text(level.shortLabel, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MatchaGreen.copy(alpha = 0.18f),
                            selectedLabelColor = MatchaGreenDark
                        )
                    )
                }
            }

            // 4. Peran Sensei
            Text(
                text = "Peran Sensei",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                LiveSenseiRole.entries.forEach { role ->
                    FilterChip(
                        selected = role == selectedRole,
                        enabled = enabled,
                        onClick = { onSelectRole(role) },
                        label = { Text(role.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SoraBlue.copy(alpha = 0.18f),
                            selectedLabelColor = SoraBlue
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveTranscriptBubble(
    line: LiveTranscriptLine,
    roleLabel: String,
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
                if (isStreaming) FujiIndigo.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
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
                            if (isStreaming) "$roleLabel (bicara...)" else roleLabel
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
private fun LiveSessionConsole(
    status: LiveKaiwaStatus,
    isSessionRunning: Boolean,
    hasApiKey: Boolean,
    hasMicPermission: Boolean,
    micLevel: Float,
    voiceName: String,
    modelName: String,
    canSave: Boolean,
    sessionSaved: Boolean,
    onOpenSettings: () -> Unit,
    onStartOrEnd: () -> Unit,
    onSaveTranscript: () -> Unit
) {
    val isPulsing = status == LiveKaiwaStatus.LISTENING || status == LiveKaiwaStatus.SENSEI_SPEAKING
    val animatedMicScale by animateFloatAsState(
        targetValue = if (status == LiveKaiwaStatus.LISTENING) 1.06f + (micLevel * 0.34f) else 1f,
        animationSpec = tween(100),
        label = "live_mic_scale"
    )

    Surface(
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when {
                    !hasApiKey -> "Isi API key Gemini dulu untuk memulai sesi Live"
                    status == LiveKaiwaStatus.SENSEI_SPEAKING -> "Sensei bicara — langsung potong bicara jika ingin menyela"
                    else -> status.labelId
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isSessionRunning) FontWeight.Bold else FontWeight.Medium
                ),
                color = when (status) {
                    LiveKaiwaStatus.LISTENING -> MatchaGreenDark
                    LiveKaiwaStatus.SENSEI_SPEAKING -> FujiIndigo
                    LiveKaiwaStatus.CONNECTING -> KobanGoldDark
                    LiveKaiwaStatus.ERROR -> SakuraCoral
                    LiveKaiwaStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )

            Text(
                text = "Voice: $voiceName • $modelName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Settings button
                OutlinedButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "Pengaturan Live", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Atur", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }

                // Center: Start / End Orb
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(88.dp)
                ) {
                    if (isPulsing) {
                        // Only compose infinite transition while actively listening/speaking
                        val pulseTransition = rememberInfiniteTransition(label = "live_orb_pulse")
                        val senseiPulse by pulseTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.16f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(850, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "sensei_pulse"
                        )
                        val haloScale = if (status == LiveKaiwaStatus.LISTENING) animatedMicScale else senseiPulse
                        val haloColor = if (status == LiveKaiwaStatus.LISTENING) MatchaGreen else FujiIndigo
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .scale(haloScale)
                                .clip(CircleShape)
                                .background(haloColor.copy(alpha = 0.24f))
                        )
                    }

                    val orbBrush = when {
                        !hasApiKey -> Brush.linearGradient(listOf(KobanGoldDark, ToriiOrange))
                        isSessionRunning -> Brush.linearGradient(listOf(SakuraCoral, ToriiOrange))
                        !hasMicPermission -> Brush.linearGradient(listOf(KobanGoldDark, ToriiOrange))
                        else -> Brush.linearGradient(listOf(FujiIndigo, SoraBlue))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(orbBrush)
                            .clickable(onClick = onStartOrEnd)
                    ) {
                        when {
                            status == LiveKaiwaStatus.CONNECTING -> CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            isSessionRunning -> Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = "Akhiri sesi Live",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                            status == LiveKaiwaStatus.SENSEI_SPEAKING -> Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = "Sensei berbicara",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                            !hasMicPermission && hasApiKey -> Icon(
                                imageVector = Icons.Filled.MicOff,
                                contentDescription = "Izinkan mikrofon",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Mulai sesi Live",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                // Right: Save Transcript button
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        sessionSaved -> MatchaGreen.copy(alpha = 0.16f)
                        canSave -> MatchaGreen
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = canSave, onClick = onSaveTranscript)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (sessionSaved) "Tersimpan" else "Simpan",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = when {
                                sessionSaved -> MatchaGreenDark
                                canSave -> Color.White
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = "Transkrip",
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                sessionSaved -> MatchaGreenDark
                                canSave -> Color.White.copy(alpha = 0.9f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveKaiwaSettingsDialog(
    initialSettings: LiveKaiwaSettings,
    onSave: (apiKey: String, model: String, voice: String) -> Unit,
    onDismiss: () -> Unit
) {
    var apiKey by remember(initialSettings.apiKey) { mutableStateOf(initialSettings.apiKey) }
    var model by remember(initialSettings.model) { mutableStateOf(initialSettings.model) }
    var voice by remember(initialSettings.voice) { mutableStateOf(initialSettings.voice) }
    var showKey by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Pengaturan Mode Live",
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
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model Gemini Live") },
                    placeholder = { Text(DEFAULT_GEMINI_LIVE_MODEL) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Suara Sensei (Voice)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    GEMINI_LIVE_VOICES.forEach { v ->
                        FilterChip(
                            selected = voice == v,
                            onClick = { voice = v },
                            label = { Text(v) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FujiIndigo.copy(alpha = 0.16f),
                                selectedLabelColor = FujiIndigo
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(apiKey.trim(), model.trim(), voice.trim()) },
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
