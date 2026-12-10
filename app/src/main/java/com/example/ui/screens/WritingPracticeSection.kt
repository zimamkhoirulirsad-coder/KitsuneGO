package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.IrodoriCatalog
import com.example.ui.components.LiquidGlassBarContentClearance
import com.example.ui.components.ScoreBadge
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.FujiIndigoDark
import com.example.ui.theme.FujiIndigoSoft
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.MatchaGreenSoft
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.SoraBlueSoft
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.ToriiOrangeSoft
import kotlin.math.abs
import kotlin.math.hypot

private data class WritingCharItem(
    val id: String,
    val scriptLabel: String,
    val character: String,
    val reading: String,
    val meaningId: String,
    val targetStrokes: Int,
    val strokeTipId: String,
    val audioText: String
)

private val hiraganaPracticeChars = listOf(
    WritingCharItem("H_01", "Hiragana", "あ", "a", "Vokal dasar 'a' (seperti di あります)", 3, "1) Garis horizontal atas, 2) Garis vertikal melengkung, 3) Lengkungan memutar.", "あ"),
    WritingCharItem("H_02", "Hiragana", "い", "i", "Vokal dasar 'i' (seperti di いいえ)", 2, "1) Goresan kiri melengkung dengan kait kecil, 2) Goresan kanan lebih pendek.", "い"),
    WritingCharItem("H_03", "Hiragana", "う", "u", "Vokal dasar 'u'", 2, "1) Titik miring pendek di atas, 2) Lengkungan besar seperti telinga.", "う"),
    WritingCharItem("H_04", "Hiragana", "え", "e", "Vokal dasar 'e' (seperti di いいえ)", 2, "1) Titik atas, 2) Zigzag mirip huruf Z lalu melengkung ke kanan.", "え"),
    WritingCharItem("H_05", "Hiragana", "お", "o", "Vokal dasar 'o' (seperti di おわりましょう)", 3, "1) Garis horizontal, 2) Garis vertikal memutar ke kanan, 3) Titik kecil di kanan atas.", "お"),
    WritingCharItem("H_06", "Hiragana", "か", "ka", "Suku kata 'ka' (seperti di できましたか)", 3, "1) Garis miring lalu melengkung turun dengan kait, 2) Garis miring menembus, 3) Titik kanan.", "か"),
    WritingCharItem("H_07", "Hiragana", "き", "ki", "Suku kata 'ki' (seperti di きいてください)", 4, "1-2) Dua garis horizontal sejajar, 3) Garis miring turun, 4) Lengkungan bawah.", "き"),
    WritingCharItem("H_08", "Hiragana", "く", "ku", "Suku kata 'ku' (seperti di ください)", 1, "1) Satu goresan sudut tajam menghadap kiri seperti paruh burung.", "く"),
    WritingCharItem("H_09", "Hiragana", "さ", "sa", "Suku kata 'sa' (seperti di ください)", 3, "1) Garis horizontal, 2) Garis miring turun, 3) Lengkungan halus di bawah.", "さ"),
    WritingCharItem("H_10", "Hiragana", "し", "shi", "Suku kata 'shi' (seperti di しつもん)", 1, "1) Satu goresan vertikal turun lalu melengkung naik ke kanan seperti kail.", "し")
)

private val katakanaPracticeChars = listOf(
    WritingCharItem("K_01", "Katakana", "ト", "to", "Katakana 'to' (seperti di トイレ / トンさん)", 2, "1) Garis vertikal lurus dari atas ke bawah, 2) Garis miring pendek ke kanan bawah.", "ト"),
    WritingCharItem("K_02", "Katakana", "イ", "i", "Katakana 'i' (seperti di トイレ)", 2, "1) Garis miring kiri atas ke bawah, 2) Garis vertikal lurus di tengah.", "イ"),
    WritingCharItem("K_03", "Katakana", "レ", "re", "Katakana 're' (seperti di トイレ)", 1, "1) Satu goresan turun lurus lalu sapu miring naik ke kanan.", "レ"),
    WritingCharItem("K_04", "Katakana", "ン", "n", "Katakana 'n' (seperti di トンさん)", 2, "1) Titik pendek di kiri atas, 2) Sapuan panjang dari bawah naik ke kanan atas.", "ン"),
    WritingCharItem("K_05", "Katakana", "ペ", "pe", "Katakana 'pe' (seperti di ページ / ペア)", 2, "1) Lengkungan mirip gunung landai, 2) Lingkaran kecil (handakuten) di kanan atas.", "ペ"),
    WritingCharItem("K_06", "Katakana", "ア", "a", "Katakana 'a' (seperti di ペア / マルシアさん)", 2, "1) Garis horizontal lalu sudut miring masuk, 2) Garis melengkung turun di tengah.", "ア"),
    WritingCharItem("K_07", "Katakana", "ジ", "ji", "Katakana 'ji' (seperti di ページ)", 5, "1-2) Dua titik kiri, 3) Sapuan naik ke kanan atas, 4-5) Dua titik dakuten di kanan atas.", "ジ"),
    WritingCharItem("K_08", "Katakana", "マ", "ma", "Katakana 'ma' (seperti di マルシアさん)", 2, "1) Garis horizontal lalu miring masuk ke kiri bawah, 2) Titik pendek menyentuh ujung.", "マ"),
    WritingCharItem("K_09", "Katakana", "ル", "ru", "Katakana 'ru' (seperti di マルシアさん)", 2, "1) Garis miring melengkung ke kiri, 2) Garis vertikal turun lalu menyapu ke kanan atas.", "ル"),
    WritingCharItem("K_10", "Katakana", "シ", "shi", "Katakana 'shi' (seperti di マルシアさん)", 3, "1-2) Dua titik pendek di sisi kiri, 3) Sapuan panjang dari bawah naik ke kanan atas.", "シ")
)

private data class WritingFeedback(
    val score: Int,
    val title: String,
    val detail: String,
    val xpEarned: Int
)

/**
 * Interactive Japanese Calligraphy & Stroke Order Practice Canvas for Hiragana, Katakana, and Irodori Bab 0 Kanji.
 */
@Composable
fun WritingPracticeSection(
    kanjiPool: List<com.example.data.curriculum.KanjiCard> = IrodoriCatalog.kanjiCards,
    onPlayAudio: (String, Boolean) -> Unit,
    onPracticeCompleted: (charLabel: String, score: Int) -> Unit,
    scrollToTopTrigger: Int,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) scrollState.animateScrollTo(0)
    }

    var selectedCategory by remember { mutableIntStateOf(0) } // 0 = Hiragana, 1 = Katakana, 2 = Kanji Bab 0
    var selectedCharIndex by remember { mutableIntStateOf(0) }
    var showGuide by remember { mutableStateOf(true) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var feedback by remember { mutableStateOf<WritingFeedback?>(null) }

    val kanjiItems = remember(kanjiPool) {
        kanjiPool.map { card ->
            val label = if (card.lessonId == "L00") "Kanji Bab 0" else "Kanji ${card.lessonId}"
            val strokeInfo = if (card.strokes > 0) " (${card.strokes} goresan — tulis dari atas ke bawah, kiri ke kanan)." else " (tulis dari atas ke bawah, kiri ke kanan)."
            WritingCharItem(
                id = card.id,
                scriptLabel = label,
                character = card.character,
                reading = "${card.kunyomi} / ${card.onyomi}",
                meaningId = card.meaningId,
                targetStrokes = card.strokes.coerceAtLeast(3),
                strokeTipId = "Trik ingat: ${card.mnemonicId}$strokeInfo",
                audioText = card.sampleWordFurigana
            )
        }
    }

    val activeList = when (selectedCategory) {
        0 -> hiraganaPracticeChars
        1 -> katakanaPracticeChars
        else -> kanjiItems
    }
    val safeIndex = selectedCharIndex.coerceIn(0, activeList.lastIndex)
    val currentItem = activeList[safeIndex]

    val strokes = remember(currentItem.id) { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember(currentItem.id) { mutableStateOf<List<Offset>>(emptyList()) }

    fun resetCanvas() {
        strokes.clear()
        activeStroke = emptyList()
        feedback = null
    }

    Column(
        modifier = modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Script category selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Hiragana", "Katakana", "Kanji Irodori").forEachIndexed { idx, title ->
                FilterChip(
                    selected = selectedCategory == idx,
                    onClick = {
                        selectedCategory = idx
                        selectedCharIndex = 0
                        feedback = null
                    },
                    label = { Text(title) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ToriiOrangeSoft,
                        selectedLabelColor = ToriiOrangeDark
                    ),
                    modifier = Modifier.testTag("writing_cat_$idx")
                )
            }
        }

        // Character horizontal picker
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            itemsIndexed(activeList, key = { _, item -> item.id }) { idx, item ->
                val isSelected = idx == safeIndex
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) FujiIndigo else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.5.dp,
                        if (isSelected) FujiIndigoDark else MaterialTheme.colorScheme.outline
                    ),
                    onClick = {
                        selectedCharIndex = idx
                        feedback = null
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("writing_char_${item.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = item.character,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Target Character Info Header
        TactileCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = FujiIndigoSoft
                        ) {
                            Text(
                                text = "${currentItem.scriptLabel} • ${currentItem.targetStrokes} Goresan",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = FujiIndigo,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${currentItem.character}  •  ${currentItem.reading}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = currentItem.meaningId,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { onPlayAudio(currentItem.audioText, false) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SoraBlue)
                        .testTag("writing_play_audio")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Dengarkan bunyi huruf",
                        tint = Color.White
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = currentItem.strokeTipId,
                style = MaterialTheme.typography.bodySmall,
                color = ToriiOrangeDark
            )
        }

        // Interactive Calligraphy Square Canvas
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, ToriiOrange.copy(alpha = 0.55f)),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .testTag("writing_canvas_box")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it },
                contentAlignment = Alignment.Center
            ) {
                // Ghost guide character behind user's calligraphy strokes
                if (showGuide) {
                    Text(
                        text = currentItem.character,
                        fontSize = 196.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.13f),
                        textAlign = TextAlign.Center
                    )
                }

                val inkColor = MaterialTheme.colorScheme.onSurface
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentItem.id) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    feedback = null
                                    activeStroke = listOf(startOffset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pt = change.position
                                    if (pt.x in 0f..size.width.toFloat() && pt.y in 0f..size.height.toFloat()) {
                                        activeStroke = activeStroke + pt
                                    }
                                },
                                onDragEnd = {
                                    if (activeStroke.size >= 2) {
                                        strokes.add(activeStroke)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    activeStroke = emptyList()
                                },
                                onDragCancel = {
                                    activeStroke = emptyList()
                                }
                            )
                        }
                ) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                    // Traditional Japanese genko-yoshi crosshairs
                    drawLine(
                        color = gridColor,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 2f,
                        pathEffect = dash
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 2f,
                        pathEffect = dash
                    )

                    fun drawBrushStroke(points: List<Offset>, color: Color) {
                        if (points.size < 2) return
                        val path = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) {
                                val prev = points[i - 1]
                                val curr = points[i]
                                quadraticTo(
                                    prev.x,
                                    prev.y,
                                    (prev.x + curr.x) / 2f,
                                    (prev.y + curr.y) / 2f
                                )
                            }
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(
                                width = 18.dp.toPx().coerceAtMost(28f),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    strokes.forEach { stroke -> drawBrushStroke(stroke, inkColor) }
                    if (activeStroke.size >= 2) {
                        drawBrushStroke(activeStroke, ToriiOrange)
                    }
                }

                // Live stroke counter pill in top-left corner of canvas
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Goresan: ${strokes.size} / ${currentItem.targetStrokes}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (strokes.size == currentItem.targetStrokes) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Canvas Utility Controls (Guide toggle, Undo, Clear)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (showGuide) SoraBlueSoft else MaterialTheme.colorScheme.surfaceVariant,
                onClick = { showGuide = !showGuide },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("writing_toggle_guide")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = if (showGuide) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        tint = if (showGuide) SoraBlueDark else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (showGuide) "Panduan On" else "Panduan Off",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (showGuide) SoraBlueDark else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                onClick = {
                    if (strokes.isNotEmpty()) {
                        strokes.removeAt(strokes.lastIndex)
                        feedback = null
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("writing_undo_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Urungkan goresan", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Undo", style = MaterialTheme.typography.labelMedium)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                onClick = { resetCanvas() },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("writing_clear_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Bersihkan kanvas", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Evaluate & Next Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Tactile3DButton(
                text = "Cek Goresan",
                onClick = {
                    val eval = evaluateWritingStrokes(
                        strokes = strokes.toList(),
                        targetStrokes = currentItem.targetStrokes,
                        canvasSize = canvasSize,
                        usedGuide = showGuide
                    )
                    feedback = eval
                    if (eval.score >= 70) {
                        onPracticeCompleted(currentItem.character, eval.score)
                    }
                },
                enabled = strokes.isNotEmpty(),
                leadingIcon = Icons.Filled.Check,
                containerColor = MatchaGreen,
                shadowColor = MatchaGreenDark,
                modifier = Modifier.weight(1f),
                testTag = "writing_check_button"
            )
            Tactile3DButton(
                text = "Berikutnya",
                onClick = {
                    selectedCharIndex = (safeIndex + 1) % activeList.size
                    feedback = null
                },
                leadingIcon = Icons.Filled.NavigateNext,
                containerColor = ToriiOrange,
                shadowColor = ToriiOrangeDark,
                modifier = Modifier.weight(1f),
                testTag = "writing_next_button"
            )
        }

        // Evaluation Result Card
        val result = feedback
        if (result != null) {
            TactileCard(
                containerColor = if (result.score >= 80) MatchaGreenSoft else ToriiOrangeSoft,
                borderColor = if (result.score >= 80) MatchaGreen else ToriiOrange
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (result.score >= 80) MatchaGreenDark else ToriiOrangeDark,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = result.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    ScoreBadge(score = result.score)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = result.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(
            Modifier
                .navigationBarsPadding()
                .height(LiquidGlassBarContentClearance)
        )
    }
}

private fun evaluateWritingStrokes(
    strokes: List<List<Offset>>,
    targetStrokes: Int,
    canvasSize: IntSize,
    usedGuide: Boolean
): WritingFeedback {
    if (strokes.isEmpty()) {
        return WritingFeedback(0, "Belum ada goresan", "Tulis huruf di kanvas dulu ya!", 0)
    }

    val allPoints = strokes.flatten()
    var totalLength = 0f
    strokes.forEach { pts ->
        for (i in 1 until pts.size) {
            totalLength += hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y)
        }
    }

    val minX = allPoints.minOf { it.x }
    val maxX = allPoints.maxOf { it.x }
    val minY = allPoints.minOf { it.y }
    val maxY = allPoints.maxOf { it.y }
    val w = canvasSize.width.coerceAtLeast(1).toFloat()
    val h = canvasSize.height.coerceAtLeast(1).toFloat()

    val spanRatio = ((maxX - minX) / w + (maxY - minY) / h) / 2f
    val centerX = (minX + maxX) / 2f / w
    val centerY = (minY + maxY) / 2f / h
    val centerOffset = hypot(centerX - 0.5f, centerY - 0.5f)

    // Score components: stroke count accuracy, proportional size, centering, and ink length
    val strokeDiff = abs(strokes.size - targetStrokes)
    val strokeScore = when {
        strokeDiff == 0 -> 45
        strokeDiff == 1 -> 34
        strokeDiff == 2 -> 24
        else -> 14
    }
    val proportionScore = when {
        spanRatio in 0.25f..0.78f -> 30
        spanRatio in 0.14f..0.90f -> 20
        else -> 10
    }
    val centerScore = when {
        centerOffset <= 0.16f -> 20
        centerOffset <= 0.28f -> 14
        else -> 8
    }
    val inkBonus = if (totalLength > w * 0.45f) 5 else 0
    val memoryBonus = if (!usedGuide && strokeDiff <= 1) 4 else 0

    val finalScore = (strokeScore + proportionScore + centerScore + inkBonus + memoryBonus)
        .coerceIn(50, 100)

    return when {
        finalScore >= 90 -> WritingFeedback(
            score = finalScore,
            title = "Goresan Sangat Rapi! (+10 XP)",
            detail = "Jumlah goresan (${strokes.size}/$targetStrokes) dan proporsi huruf sudah sangat seimbang di tengah kotak. Keren!",
            xpEarned = 10
        )

        finalScore >= 75 -> WritingFeedback(
            score = finalScore,
            title = "Bagus Sekali! (+10 XP)",
            detail = "Tulisanmu mudah dikenali (${strokes.size}/$targetStrokes goresan). Coba matikan 'Panduan' untuk tantangan hafalan!",
            xpEarned = 10
        )

        else -> WritingFeedback(
            score = finalScore,
            title = "Hampir Tepat — Coba Lagi!",
            detail = "Target huruf ini $targetStrokes goresan (kamu menulis ${strokes.size}). Perhatikan garis bantu tengah agar proporsinya pas.",
            xpEarned = 0
        )
    }
}
