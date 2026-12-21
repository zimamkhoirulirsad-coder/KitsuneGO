package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.CardSenseiInsight
import com.example.data.anki.FlashcardItem
import com.example.data.audio.rememberJapaneseTtsPlayer
import com.example.data.local.JapaneseLevel
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.viewmodel.SenseiUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSenseiBottomSheet(
    card: FlashcardItem,
    userLevel: JapaneseLevel,
    senseiState: SenseiUiState,
    onRequestInsight: (customQuestion: String?, forceRefresh: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tts = rememberJapaneseTtsPlayer()
    var followUpQuestion by remember(card.id) { mutableStateOf("") }

    LaunchedEffect(card.id) {
        onRequestInsight(null, false)
    }

    ModalBottomSheet(
        onDismissRequest = {
            tts.stop()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FujiIndigo.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = FujiIndigo,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Sensei • ${card.front}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${card.reading.ifBlank { card.romaji }} • ${card.meaningId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ToriiOrange
                    )
                }
                IconButton(
                    onClick = { tts.speak(card.front) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = "Dengarkan pelafalan kartu",
                        tint = SoraBlue
                    )
                }
            }

            // Quick prompt chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Beda dengan kata mirip?",
                    "Beri contoh bentuk kasual",
                    "Cara pakai di tempat kerja?"
                ).forEach { q ->
                    AssistChip(
                        onClick = { onRequestInsight(q, true) },
                        label = { Text(q, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // Body
            when (senseiState) {
                is SenseiUiState.Idle,
                is SenseiUiState.Loading -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = FujiIndigo.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = FujiIndigo,
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 3.dp
                            )
                            Column {
                                Text(
                                    text = "Kitsune Sensei sedang menyiapkan penjelasan...",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Menyesuaikan contoh kalimat untuk level ${userLevel.shortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is SenseiUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SakuraCoral.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, SakuraCoral.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Gagal menghubungi AI Sensei",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = SakuraCoral
                            )
                            Text(
                                text = senseiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Tactile3DButton(
                                text = "Coba Lagi",
                                onClick = { onRequestInsight(null, true) },
                                leadingIcon = Icons.Filled.Refresh,
                                containerColor = ToriiOrange,
                                shadowColor = ToriiOrangeDark,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                is SenseiUiState.Success -> {
                    SenseiInsightContent(
                        insight = senseiState.insight,
                        onSpeakJapanese = { tts.speak(it) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // Follow-up custom question
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = followUpQuestion,
                    onValueChange = { followUpQuestion = it },
                    placeholder = { Text("Tanya AI Sensei tentang kata ini...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_sensei_question_input")
                )
                IconButton(
                    onClick = {
                        val q = followUpQuestion.trim()
                        if (q.isNotEmpty()) {
                            followUpQuestion = ""
                            onRequestInsight(q, true)
                        }
                    },
                    enabled = followUpQuestion.isNotBlank() && senseiState !is SenseiUiState.Loading,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_sensei_send_question")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Kirim pertanyaan ke AI Sensei",
                        tint = FujiIndigo
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SenseiInsightContent(
    insight: CardSenseiInsight,
    onSpeakJapanese: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Nuance & politeness
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Nuansa & Konteks",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = FujiIndigo
                )
                Text(
                    text = insight.nuanceId,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (insight.politenessNoteId.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SoraBlue.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Kesopanan: ${insight.politenessNoteId}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = SoraBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // 2. Level-tailored examples with audio
        if (insight.examples.isNotEmpty()) {
            Text(
                text = "Contoh Kalimat Baru",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            insight.examples.forEach { ex ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MatchaGreen.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MatchaGreen.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = ex.japanese,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (ex.furigana.isNotBlank() && ex.furigana != ex.japanese) {
                                Text(
                                    text = ex.furigana,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ToriiOrange
                                )
                            }
                            if (ex.romaji.isNotBlank()) {
                                Text(
                                    text = ex.romaji,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = ex.indonesian,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MatchaGreenDark
                            )
                        }
                        IconButton(
                            onClick = { onSpeakJapanese(ex.japanese) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = "Putar contoh kalimat",
                                tint = MatchaGreenDark
                            )
                        }
                    }
                }
            }
        }

        // 3. Similar words
        if (insight.similarWords.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = ToriiOrange, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Beda dengan Kosakata Mirip",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            insight.similarWords.forEach { sim ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (sim.reading.isNotBlank() && sim.reading != sim.word) {
                                "${sim.word} (${sim.reading})"
                            } else sim.word,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ToriiOrange
                        )
                        Text(
                            text = sim.differenceId,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. Mnemonic & common mistake tip
        if (insight.mnemonicId.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = KobanGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, KobanGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = KobanGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = insight.mnemonicId,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (insight.commonMistakeTipId.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SakuraCoral.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, SakuraCoral.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = SakuraCoral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = insight.commonMistakeTipId,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
