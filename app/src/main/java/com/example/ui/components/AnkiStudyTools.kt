package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.anki.AnkiSrsEngine
import com.example.data.anki.CardSrsProgress
import com.example.data.anki.CardSrsState
import com.example.data.anki.FlashcardDeck
import com.example.data.anki.FlashcardItem
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun ankiFlagColor(flag: Int): Color = when (flag) {
    1 -> SakuraCoral
    2 -> ToriiOrange
    3 -> MatchaGreen
    4 -> SoraBlue
    else -> Color.Transparent
}

fun ankiFlagName(flag: Int): String = when (flag) {
    1 -> "Merah"
    2 -> "Oranye"
    3 -> "Hijau"
    4 -> "Biru"
    else -> "Tanpa Bendera"
}

/**
 * Iconic AnkiDroid 3-color remaining queue counter (Blue New + Red/Orange Learn + Green Review)
 * with a crisp underline beneath the active card's current bucket.
 */
@Composable
fun AnkiTopQueueCounters(
    newCount: Int,
    learningCount: Int,
    reviewCount: Int,
    activeState: CardSrsState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnkiCounterBadge(
            count = newCount,
            color = SoraBlue,
            isActive = activeState == CardSrsState.NEW
        )
        AnkiCounterBadge(
            count = learningCount,
            color = SakuraCoral,
            isActive = activeState == CardSrsState.LEARNING
        )
        AnkiCounterBadge(
            count = reviewCount,
            color = MatchaGreen,
            isActive = activeState == CardSrsState.REVIEW || activeState == CardSrsState.MASTERED
        )
    }
}

@Composable
private fun AnkiCounterBadge(
    count: Int,
    color: Color,
    isActive: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold,
                textDecoration = if (isActive) TextDecoration.Underline else TextDecoration.None
            ),
            color = if (count > 0 || isActive) color else color.copy(alpha = 0.45f)
        )
    }
}

/**
 * AnkiDroid-style interactive Whiteboard canvas so learners can practice writing Kanji/Kana
 * with their finger directly inside the review session before revealing the answer.
 */
@Composable
fun AnkiWhiteboardCanvas(
    cardKey: String,
    modifier: Modifier = Modifier
) {
    val strokes = remember(cardKey) { mutableStateListOf<List<Offset>>() }
    val currentStroke = remember(cardKey) { mutableStateListOf<Offset>() }
    val strokeColor = MaterialTheme.colorScheme.onSurface
    val guideColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .height(175.dp)
            .testTag("anki_whiteboard_canvas")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(cardKey) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                currentStroke.clear()
                                currentStroke.add(offset)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                currentStroke.add(change.position)
                            },
                            onDragEnd = {
                                if (currentStroke.isNotEmpty()) {
                                    strokes.add(currentStroke.toList())
                                    currentStroke.clear()
                                }
                            },
                            onDragCancel = {
                                currentStroke.clear()
                            }
                        )
                    }
            ) {
                // Subtle Kanji practice crosshair guides
                drawLine(
                    color = guideColor,
                    start = Offset(size.width / 2f, 12f),
                    end = Offset(size.width / 2f, size.height - 12f),
                    strokeWidth = 2f
                )
                drawLine(
                    color = guideColor,
                    start = Offset(12f, size.height / 2f),
                    end = Offset(size.width - 12f, size.height / 2f),
                    strokeWidth = 2f
                )

                fun drawPoints(points: List<Offset>) {
                    if (points.size == 1) {
                        drawCircle(color = strokeColor, radius = 4f, center = points.first())
                        return
                    }
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = strokeColor,
                        style = Stroke(
                            width = 8f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                strokes.forEach { drawPoints(it) }
                if (currentStroke.isNotEmpty()) drawPoints(currentStroke)
            }

            if (strokes.isEmpty() && currentStroke.isEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Draw,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Papan coretan latihan tulis Kanji/Kana",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                IconButton(
                    onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                    enabled = strokes.isNotEmpty(),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Hapus goresan terakhir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        strokes.clear()
                        currentStroke.clear()
                    },
                    enabled = strokes.isNotEmpty(),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CleaningServices,
                        contentDescription = "Bersihkan papan coretan",
                        tint = SakuraCoral,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Anki-style {{type:...}} input box shown on the front when Type-in Answer mode is enabled.
 */
@Composable
fun AnkiTypeAnswerBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text("Ketik jawabanmu (Mode Anki)") },
        placeholder = { Text(placeholder) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("anki_type_answer_input")
    )
}

/**
 * Anki-style character comparison shown on the answer face after typing an answer.
 */
@Composable
fun AnkiTypeAnswerDiff(
    typed: String,
    expectedOptions: List<String>,
    modifier: Modifier = Modifier
) {
    val cleanTyped = typed.trim()
    if (cleanTyped.isEmpty()) return
    val cleanExpected = expectedOptions.firstOrNull { it.isNotBlank() } ?: return
    val matchedExact = expectedOptions.any { option ->
        option.isNotBlank() && (
            option.equals(cleanTyped, ignoreCase = true) ||
                option.split(";", ",", "/").any { part -> part.trim().equals(cleanTyped, ignoreCase = true) }
            )
    }

    val diffText = buildAnnotatedString {
        cleanTyped.forEachIndexed { index, ch ->
            val expectedChar = cleanExpected.getOrNull(index)
            val isMatch = matchedExact || (expectedChar != null && expectedChar.equals(ch, ignoreCase = true))
            withStyle(
                SpanStyle(
                    color = if (isMatch) MatchaGreen else SakuraCoral,
                    fontWeight = FontWeight.ExtraBold,
                    background = if (isMatch) MatchaGreen.copy(alpha = 0.14f) else SakuraCoral.copy(alpha = 0.16f)
                )
            ) {
                append(ch)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = (if (matchedExact) MatchaGreen else ToriiOrange).copy(alpha = 0.10f),
        border = BorderStroke(1.dp, (if (matchedExact) MatchaGreen else ToriiOrange).copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (matchedExact) "Jawaban ketikan cocok!" else "Perbandingan ketikanmu:",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (matchedExact) MatchaGreen else ToriiOrange
            )
            Text(
                text = diffText,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp)
            )
            if (!matchedExact) {
                Text(
                    text = "Target: $cleanExpected",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Authentic Anki Card Info modal displaying full SM-2 scheduling metadata for the active card.
 */
@Composable
fun AnkiCardInfoDialog(
    card: FlashcardItem,
    deck: FlashcardDeck,
    progress: CardSrsProgress?,
    flag: Int,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
    val stateLabel = when (progress?.state ?: CardSrsState.NEW) {
        CardSrsState.NEW -> "Baru (New)"
        CardSrsState.LEARNING -> "Sedang Dipelajari (Learning)"
        CardSrsState.REVIEW -> "Ulasan (Review)"
        CardSrsState.MASTERED -> "Matang (Mastered)"
    }
    val easePercent = ((progress?.easeFactor ?: 2.5f) * 100f).toInt()
    val intervalText = progress?.let { AnkiSrsEngine.formatInterval(it.intervalMinutes) } ?: "Belum dijadwalkan"
    val reviews = progress?.totalReviews ?: 0
    val accuracy = if (reviews > 0) ((progress!!.correctReviews * 100) / reviews) else 0
    val lastReviewText = progress?.lastReviewedAtMillis?.takeIf { it > 0L }?.let { dateFmt.format(Date(it)) } ?: "-"
    val nextReviewText = progress?.nextReviewAtMillis?.takeIf { it > 0L }?.let { dateFmt.format(Date(it)) } ?: "Sekarang"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Info Kartu Anki",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow("Deck", deck.title)
                InfoRow("Kategori", card.category.labelId)
                if (card.tag.isNotBlank()) InfoRow("Tag", card.tag)
                InfoRow("Bendera", ankiFlagName(flag))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                InfoRow("Status SRS", stateLabel)
                InfoRow("Interval", intervalText)
                InfoRow("Kemudahan (Ease)", "$easePercent%")
                InfoRow("Total Ulasan", "$reviews kali${if (reviews > 0) " ($accuracy% benar)" else ""}")
                InfoRow("Lupa (Lapses)", "${progress?.lapses ?: 0} kali")
                InfoRow("Terakhir Diulas", lastReviewText)
                InfoRow("Jatuh Tempo", nextReviewText)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
