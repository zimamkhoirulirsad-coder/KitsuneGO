package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.KaiwaScenarios
import com.example.data.ai.KaiwaTranscriptCodec
import com.example.data.ai.KaiwaTranscriptTurn
import com.example.data.firebase.KaiwaLog
import com.example.data.firebase.SenseiMemoryProfile
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KaiwaTranscriptHistorySheet(
    kaiwaLogs: List<KaiwaLog>,
    senseiMemory: SenseiMemoryProfile?,
    onSpeakJapanese: (String) -> Unit,
    onSaveWordAsFlashcard: ((front: String, reading: String, meaningId: String, exampleJp: String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedLog by remember { mutableStateOf<KaiwaLog?>(null) }
    var cardDraftTurn by remember { mutableStateOf<KaiwaTranscriptTurn?>(null) }
    val dateFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            val activeLog = selectedLog
            if (activeLog == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FujiIndigo.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = FujiIndigo,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Transkrip & Memori Sensei",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tersimpan otomatis khusus untuk akunmu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    if (senseiMemory != null) {
                        item(key = "sensei_memory_overview") {
                            SenseiMemoryOverviewCard(memory = senseiMemory)
                        }
                    }

                    item(key = "transcript_section_header") {
                        Text(
                            text = "Riwayat Percakapan (${kaiwaLogs.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (kaiwaLogs.isEmpty()) {
                        item(key = "empty_logs") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = FujiIndigo,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "Belum ada transkrip tersimpan",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Mulai ngobrol suara bersama Kitsune Sensei — setiap percakapan dan catatan belajar akan tersimpan di sini.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(kaiwaLogs, key = { it.id.ifBlank { "${it.scenarioId}_${it.score}_${it.turnsCount}" } }) { log ->
                            val title = log.scenarioTitle.ifBlank {
                                KaiwaScenarios.findById(log.scenarioId).title
                            }
                            val dateLabel = log.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Baru saja"
                            val turnCount = if (log.turnsCount > 0) log.turnsCount else {
                                KaiwaTranscriptCodec.decode(log.transcriptJson).count { it.speaker == "user" }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { selectedLog = log }
                                    .testTag("transcript_log_item")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MatchaGreen.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "Skor ${log.score}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MatchaGreenDark,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "$dateLabel • ${turnCount.coerceAtLeast(1)} giliran bicara • +${log.xpEarned} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val preview = log.senseiTakeaway.ifBlank { log.summary }
                                    if (preview.isNotBlank()) {
                                        Text(
                                            text = preview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (log.weakPoints.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            log.weakPoints.take(3).forEach { wp ->
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = ToriiOrange.copy(alpha = 0.13f)
                                                ) {
                                                    Text(
                                                        text = "Fokus: $wp",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ToriiOrange,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Full Transcript Detail View
                val decodedTurns = remember(activeLog.id, activeLog.transcriptJson) {
                    KaiwaTranscriptCodec.decode(activeLog.transcriptJson)
                }
                val title = activeLog.scenarioTitle.ifBlank {
                    KaiwaScenarios.findById(activeLog.scenarioId).title
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { selectedLog = null },
                        modifier = Modifier.testTag("transcript_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke daftar transkrip"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Skor ${activeLog.score}/100 • +${activeLog.xpEarned} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MatchaGreenDark
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (activeLog.senseiTakeaway.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KobanGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, KobanGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = KobanGoldDark, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "Catatan Kitsune Sensei",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = KobanGoldDark
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = activeLog.senseiTakeaway,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Spacer(Modifier.height(8.dp))

                if (decodedTurns.isEmpty()) {
                    Text(
                        text = activeLog.summary.ifBlank { "Transkrip detail tidak tersedia untuk sesi lama ini." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 440.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(decodedTurns) { turn ->
                            TranscriptTurnRow(
                                turn = turn,
                                onSpeakJapanese = onSpeakJapanese,
                                onAddToFlashcard = if (onSaveWordAsFlashcard != null && turn.japanese.isNotBlank()) {
                                    { cardDraftTurn = turn }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val draft = cardDraftTurn
    if (draft != null && onSaveWordAsFlashcard != null) {
        SaveTranscriptFlashcardDialog(
            initialFront = draft.japanese,
            initialReading = draft.furigana,
            initialMeaning = draft.indonesian,
            initialExample = draft.japanese,
            onConfirm = { front, reading, meaning, example ->
                onSaveWordAsFlashcard(front, reading, meaning, example)
                cardDraftTurn = null
            },
            onDismiss = { cardDraftTurn = null }
        )
    }
}

@Composable
fun SaveTranscriptFlashcardDialog(
    initialFront: String,
    initialReading: String = "",
    initialMeaning: String = "",
    initialExample: String = "",
    onConfirm: (front: String, reading: String, meaningId: String, exampleJp: String) -> Unit,
    onDismiss: () -> Unit
) {
    var front by remember(initialFront) { mutableStateOf(initialFront.trim()) }
    var reading by remember(initialReading) { mutableStateOf(initialReading.trim()) }
    var meaning by remember(initialMeaning) { mutableStateOf(initialMeaning.trim()) }
    var example by remember(initialExample) { mutableStateOf(initialExample.trim()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Jadikan Flashcard",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ubah menjadi kata/frasa sulit yang ingin kamu hafal:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("Kata / Frasa Jepang") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reading,
                    onValueChange = { reading = it },
                    label = { Text("Cara baca (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text("Arti Bahasa Indonesia *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = example,
                    onValueChange = { example = it },
                    label = { Text("Contoh kalimat (opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(front.trim(), reading.trim(), meaning.trim(), example.trim()) },
                enabled = front.isNotBlank() && meaning.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ToriiOrange)
            ) {
                Text("Simpan Kartu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SenseiMemoryOverviewCard(memory: SenseiMemoryProfile) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = FujiIndigo.copy(alpha = 0.10f),
        border = BorderStroke(1.2.dp, FujiIndigo.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Psychology, contentDescription = null, tint = FujiIndigo, modifier = Modifier.size(20.dp))
                Text(
                    text = "Memori Kitsune Sensei Tentangmu",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (memory.coachSummary.isNotBlank()) {
                Text(
                    text = memory.coachSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (memory.strengths.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    memory.strengths.take(4).forEach { s ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MatchaGreen.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MatchaGreenDark, modifier = Modifier.size(12.dp))
                                Text(
                                    text = s,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MatchaGreenDark
                                )
                            }
                        }
                    }
                }
            }
            if (memory.weakAreas.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    memory.weakAreas.take(4).forEach { w ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SakuraCoral.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Latih: $w",
                                style = MaterialTheme.typography.labelSmall,
                                color = SakuraCoral,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            if (memory.recommendedNextTopic.isNotBlank()) {
                Text(
                    text = "Saran berikutnya: ${memory.recommendedNextTopic}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = FujiIndigo
                )
            }
        }
    }
}

@Composable
private fun TranscriptTurnRow(
    turn: KaiwaTranscriptTurn,
    onSpeakJapanese: (String) -> Unit,
    onAddToFlashcard: (() -> Unit)? = null
) {
    val isUser = turn.speaker == "user"
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isUser) SoraBlue.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (isUser) SoraBlue.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isUser) {
                        if (turn.spokenLanguage == "id") "Kamu (Tanya ID)" else "Kamu (Jepang)"
                    } else {
                        "Kitsune Sensei"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (isUser) SoraBlue else FujiIndigo
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onAddToFlashcard != null) {
                        IconButton(
                            onClick = onAddToFlashcard,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = "Simpan sebagai flashcard",
                                tint = MatchaGreenDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (turn.japanese.isNotBlank() && turn.spokenLanguage != "id") {
                        IconButton(
                            onClick = { onSpeakJapanese(turn.japanese) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Putar audio transkrip",
                                tint = ToriiOrange,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            if (!isUser && turn.senseiCoachingId.isNotBlank()) {
                Text(
                    text = turn.senseiCoachingId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (turn.japanese.isNotBlank()) {
                Text(
                    text = turn.japanese,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (turn.indonesian.isNotBlank()) {
                Text(
                    text = turn.indonesian,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (turn.naturalSuggestionJp.isNotBlank()) {
                Text(
                    text = "Lebih natural: ${turn.naturalSuggestionJp}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MatchaGreenDark
                )
            }
        }
    }
}
