package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.IrodoriCatalog
import com.example.data.curriculum.IrodoriPhrase
import com.example.data.firebase.UserProfile
import com.example.ui.components.LiquidGlassBarContentClearance
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.MatchaGreenSoft
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.SoraBlueSoft
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.ToriiOrangeSoft
import kotlinx.coroutines.delay

/**
 * Interactive Irodori Shadowing & Native Audio Player Mode.
 * Auto-steps through each Bab 0 dialogue track with a "Giliranmu menirukan!" pause window,
 * 0.75x / 1.0x speed toggle, hideable furigana/meaning, loop-line control, and native MP3 + TTS playback.
 */
@Composable
fun ShadowingSection(
    profile: UserProfile,
    hasNativeAudioSource: Boolean,
    onPlayTrackLine: (trackKey: String, japaneseText: String, speed: Float) -> Unit,
    onStopAudio: () -> Unit,
    onCompleteShadowingTrack: (trackTitle: String) -> Unit,
    scrollToTopTrigger: Int,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) scrollState.animateScrollTo(0)
    }

    val dialogueUnits = remember {
        IrodoriCatalog.getAllUnits().filter { !it.isBossReview && it.phrases.isNotEmpty() }
    }

    var selectedTrackIndex by remember { mutableIntStateOf(0) }
    val activeUnit = dialogueUnits[selectedTrackIndex.coerceIn(0, dialogueUnits.lastIndex)]
    val lines = activeUnit.phrases

    var activeLineIndex by remember(activeUnit.id) { mutableIntStateOf(0) }
    var isPlayingSequence by remember(activeUnit.id) { mutableStateOf(false) }
    var isShadowPausePhase by remember(activeUnit.id) { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var loopSingleLine by remember { mutableStateOf(false) }
    var showFuriganaLocal by remember(profile.showFurigana) { mutableStateOf(profile.showFurigana) }
    var showMeaningLocal by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        onDispose { onStopAudio() }
    }

    // Sequenced Shadowing Engine: Plays Sensei/Siswa line, then opens a timed repeat window
    LaunchedEffect(isPlayingSequence, activeUnit.id, playbackSpeed, loopSingleLine) {
        if (!isPlayingSequence) {
            isShadowPausePhase = false
            return@LaunchedEffect
        }
        while (isPlayingSequence) {
            val idx = activeLineIndex.coerceIn(0, lines.lastIndex)
            val line = lines[idx]
            isShadowPausePhase = false
            onPlayTrackLine(line.id, line.furigana.ifBlank { line.japanese }, playbackSpeed)

            // Estimate spoken duration based on character count & speed
            val baseSpeakMs = (1600L + line.furigana.length * 130L)
            val scaledSpeakMs = (baseSpeakMs / playbackSpeed).toLong().coerceIn(1800L, 6000L)
            delay(scaledSpeakMs)

            if (!isPlayingSequence) break

            // Shadowing window: learner mimics the exact intonation aloud
            isShadowPausePhase = true
            delay((scaledSpeakMs * 0.95f).toLong().coerceIn(1800L, 4800L))
            isShadowPausePhase = false

            if (!isPlayingSequence) break

            if (loopSingleLine) {
                continue
            } else if (idx < lines.lastIndex) {
                activeLineIndex = idx + 1
            } else {
                isPlayingSequence = false
                onCompleteShadowingTrack(activeUnit.titleId)
                break
            }
        }
    }

    val sequenceProgress by animateFloatAsState(
        targetValue = (activeLineIndex + 1).toFloat() / lines.size.coerceAtLeast(1).toFloat(),
        label = "shadowing_progress"
    )

    Column(
        modifier = modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Track selector chips
        Text(
            text = "Pilih Track Audio Irodori (Starter, A1, A2):",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            itemsIndexed(dialogueUnits, key = { _, unit -> unit.id }) { idx, unit ->
                FilterChip(
                    selected = idx == selectedTrackIndex,
                    onClick = {
                        isPlayingSequence = false
                        onStopAudio()
                        selectedTrackIndex = idx
                    },
                    label = { Text("${unit.audioTrack} • ${unit.titleId}", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SoraBlueSoft,
                        selectedLabelColor = SoraBlueDark
                    )
                )
            }
        }

        // Shadowing Deck Controller Card
        TactileCard(
            containerColor = if (isShadowPausePhase) MatchaGreenSoft else MaterialTheme.colorScheme.surface,
            borderColor = if (isShadowPausePhase) MatchaGreen else SoraBlue
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Track ${activeUnit.audioTrack} — ${activeUnit.titleJp}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isShadowPausePhase) {
                            "Giliranmu menirukan dengan lantang sekarang!"
                        } else if (isPlayingSequence) {
                            "Dengarkan intonasi lalu ikuti setelah jeda..."
                        } else {
                            "Tekan Putar Shadowing untuk latihan berurutan (+15 XP)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isShadowPausePhase) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (hasNativeAudioSource) MatchaGreenSoft else ToriiOrangeSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (hasNativeAudioSource) Icons.Filled.CloudDone else Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = if (hasNativeAudioSource) MatchaGreenDark else ToriiOrangeDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (hasNativeAudioSource) "Native" else "TTS + Ready",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (hasNativeAudioSource) MatchaGreenDark else ToriiOrangeDark
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { sequenceProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (isShadowPausePhase) MatchaGreen else SoraBlue,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            // Primary Play / Pause + Quick Toggles
            Tactile3DButton(
                text = if (isPlayingSequence) "Jeda Shadowing" else "Putar Shadowing (${activeLineIndex + 1}/${lines.size})",
                onClick = {
                    if (isPlayingSequence) {
                        isPlayingSequence = false
                        onStopAudio()
                    } else {
                        isPlayingSequence = true
                    }
                },
                leadingIcon = if (isPlayingSequence) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                containerColor = if (isPlayingSequence) ToriiOrange else SoraBlue,
                shadowColor = if (isPlayingSequence) ToriiOrangeDark else SoraBlueDark,
                modifier = Modifier.fillMaxWidth(),
                testTag = "shadowing_play_toggle"
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = playbackSpeed < 0.9f,
                    onClick = { playbackSpeed = if (playbackSpeed < 0.9f) 1.0f else 0.75f },
                    leadingIcon = { Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (playbackSpeed < 0.9f) "0.75x Pelan" else "1.0x Normal") },
                    modifier = Modifier.testTag("shadowing_speed_chip")
                )
                FilterChip(
                    selected = loopSingleLine,
                    onClick = { loopSingleLine = !loopSingleLine },
                    leadingIcon = { Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Ulang Baris") },
                    modifier = Modifier.testTag("shadowing_loop_chip")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = showFuriganaLocal,
                    onClick = { showFuriganaLocal = !showFuriganaLocal },
                    label = { Text("Furigana") }
                )
                FilterChip(
                    selected = showMeaningLocal,
                    onClick = { showMeaningLocal = !showMeaningLocal },
                    leadingIcon = { Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Arti ID") }
                )
            }
        }

        // Interactive Synchronized Transcript Lines
        lines.forEachIndexed { idx, phrase ->
            ShadowingTranscriptLineCard(
                phrase = phrase,
                lineNumber = idx + 1,
                isActive = idx == activeLineIndex,
                isRepeatTurn = idx == activeLineIndex && isShadowPausePhase,
                showFurigana = showFuriganaLocal,
                showRomaji = profile.showRomaji,
                showMeaning = showMeaningLocal,
                onTapLine = {
                    activeLineIndex = idx
                    onPlayTrackLine(phrase.id, phrase.furigana.ifBlank { phrase.japanese }, playbackSpeed)
                }
            )
        }

        Spacer(
            Modifier
                .navigationBarsPadding()
                .height(LiquidGlassBarContentClearance)
        )
    }
}

@Composable
private fun ShadowingTranscriptLineCard(
    phrase: IrodoriPhrase,
    lineNumber: Int,
    isActive: Boolean,
    isRepeatTurn: Boolean,
    showFurigana: Boolean,
    showRomaji: Boolean,
    showMeaning: Boolean,
    onTapLine: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = when {
            isRepeatTurn -> MatchaGreenSoft
            isActive -> SoraBlueSoft.copy(alpha = 0.7f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.2.dp,
            color = when {
                isRepeatTurn -> MatchaGreen
                isActive -> SoraBlue
                else -> MaterialTheme.colorScheme.outline
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTapLine)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val tagPrefix = if (phrase.labelTag.isNotBlank()) "${phrase.labelTag} " else "#$lineNumber • "
                    Text(
                        text = "$tagPrefix${phrase.speakerRole}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (phrase.speakerRole.startsWith("Sensei")) SoraBlueDark else ToriiOrangeDark
                    )
                    if (isRepeatTurn) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MatchaGreen
                        ) {
                            Text(
                                text = "TIRUKAN",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                if (showFurigana && phrase.furigana != phrase.japanese) {
                    Text(
                        text = phrase.furigana,
                        style = MaterialTheme.typography.labelSmall,
                        color = ToriiOrange
                    )
                }
                Text(
                    text = phrase.japanese,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (showRomaji) {
                    Text(
                        text = phrase.romaji,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showMeaning) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = phrase.indonesian,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            IconButton(
                onClick = onTapLine,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isActive) SoraBlue else MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Putar baris dialog",
                    tint = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
