package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.audio.rememberJapaneseTtsPlayer
import com.example.data.firebase.TryoutLog
import com.example.data.tryout.TryoutExamBank
import com.example.data.tryout.TryoutExamType
import com.example.data.tryout.TryoutQuestion
import com.example.data.tryout.TryoutSection
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.computeResponsiveMetrics
import kotlinx.coroutines.delay
import java.util.Locale

private enum class TryoutPhase {
    PICKER,
    RUNNING,
    RESULTS,
    OFFICIAL_SAMPLES
}

private data class TryoutResultSummary(
    val examType: TryoutExamType,
    val correctCount: Int,
    val totalQuestions: Int,
    val scorePercent: Int,
    val passed: Boolean,
    val durationSeconds: Int,
    val vocabPercent: Int,
    val grammarPercent: Int,
    val listeningPercent: Int,
    val hasListening: Boolean,
    val weakestSection: String
)

@Composable
fun TryoutExamScreen(
    tryoutLogs: List<TryoutLog>,
    onRecordTryoutResult: (
        examType: String,
        scorePercent: Int,
        correctCount: Int,
        totalQuestions: Int,
        passed: Boolean,
        durationSeconds: Int,
        vocabPercent: Int,
        grammarPercent: Int,
        listeningPercent: Int,
        weakestSection: String
    ) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tts = rememberJapaneseTtsPlayer()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var phase by remember { mutableStateOf(TryoutPhase.PICKER) }
    var activeExamType by remember { mutableStateOf(TryoutExamType.JLPT_N5) }
    var questions by remember { mutableStateOf<List<TryoutQuestion>>(emptyList()) }
    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    var currentIndex by remember { mutableIntStateOf(0) }
    var remainingSeconds by remember { mutableIntStateOf(600) }
    var totalExamSeconds by remember { mutableIntStateOf(600) }
    var showQuitConfirm by remember { mutableStateOf(false) }
    var resultSummary by remember { mutableStateOf<TryoutResultSummary?>(null) }
    var showReviewList by remember { mutableStateOf(false) }

    fun submitExam() {
        tts.stop()
        val total = questions.size.coerceAtLeast(1)
        var correct = 0
        var vocabTotal = 0
        var vocabCorrect = 0
        var grammarTotal = 0
        var grammarCorrect = 0
        var listenTotal = 0
        var listenCorrect = 0

        questions.forEachIndexed { idx, q ->
            val picked = selectedAnswers[idx]
            val ok = picked == q.correctIndex
            if (ok) correct++
            when (q.section) {
                TryoutSection.VOCAB -> {
                    vocabTotal++
                    if (ok) vocabCorrect++
                }
                TryoutSection.GRAMMAR -> {
                    grammarTotal++
                    if (ok) grammarCorrect++
                }
                TryoutSection.LISTENING -> {
                    listenTotal++
                    if (ok) listenCorrect++
                }
            }
        }
        val scorePercent = (correct * 100) / total
        val vocabPct = if (vocabTotal > 0) (vocabCorrect * 100) / vocabTotal else 0
        val grammarPct = if (grammarTotal > 0) (grammarCorrect * 100) / grammarTotal else 0
        val listenPct = if (listenTotal > 0) (listenCorrect * 100) / listenTotal else 0
        val scoredSections = buildList {
            if (vocabTotal > 0) add(TryoutSection.VOCAB.labelId to vocabPct)
            if (grammarTotal > 0) add(TryoutSection.GRAMMAR.labelId to grammarPct)
            if (listenTotal > 0) add(TryoutSection.LISTENING.labelId to listenPct)
        }
        val weakest = scoredSections.minByOrNull { it.second }?.first ?: TryoutSection.GRAMMAR.labelId

        val passed = scorePercent >= activeExamType.passThresholdPercent
        val spent = (totalExamSeconds - remainingSeconds).coerceIn(1, totalExamSeconds)

        resultSummary = TryoutResultSummary(
            examType = activeExamType,
            correctCount = correct,
            totalQuestions = total,
            scorePercent = scorePercent,
            passed = passed,
            durationSeconds = spent,
            vocabPercent = vocabPct,
            grammarPercent = grammarPct,
            listeningPercent = listenPct,
            hasListening = listenTotal > 0,
            weakestSection = weakest
        )
        phase = TryoutPhase.RESULTS
        showReviewList = false

        onRecordTryoutResult(
            activeExamType.code,
            scorePercent,
            correct,
            total,
            passed,
            spent,
            vocabPct,
            grammarPct,
            listenPct,
            weakest
        )
    }

    fun startExam(type: TryoutExamType) {
        val built = TryoutExamBank.buildExamQuestions(type)
        if (built.isEmpty()) return
        activeExamType = type
        questions = built
        selectedAnswers.clear()
        currentIndex = 0
        totalExamSeconds = type.durationMinutes * 60
        remainingSeconds = totalExamSeconds
        resultSummary = null
        showReviewList = false
        phase = TryoutPhase.RUNNING
    }

    // Countdown timer while exam is active
    LaunchedEffect(phase) {
        if (phase == TryoutPhase.RUNNING) {
            while (remainingSeconds > 0 && phase == TryoutPhase.RUNNING) {
                delay(1_000L)
                remainingSeconds -= 1
            }
            if (phase == TryoutPhase.RUNNING && remainingSeconds <= 0) {
                submitExam()
            }
        }
    }

    // Auto-play audio on Listening questions when navigating to them
    LaunchedEffect(phase, currentIndex) {
        if (phase == TryoutPhase.RUNNING) {
            val q = questions.getOrNull(currentIndex)
            if (q != null && q.section == TryoutSection.LISTENING && q.audioScriptJp.isNotBlank()) {
                delay(350L)
                tts.speak(q.audioScriptJp)
            } else {
                tts.stop()
            }
        }
    }

    BackHandler {
        when (phase) {
            TryoutPhase.RUNNING -> showQuitConfirm = true
            TryoutPhase.RESULTS, TryoutPhase.OFFICIAL_SAMPLES -> {
                tts.stop()
                phase = TryoutPhase.PICKER
            }
            TryoutPhase.PICKER -> {
                tts.stop()
                onClose()
            }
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
                .padding(top = statusTop)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        when (phase) {
                            TryoutPhase.RUNNING -> showQuitConfirm = true
                            TryoutPhase.RESULTS, TryoutPhase.OFFICIAL_SAMPLES -> {
                                tts.stop()
                                phase = TryoutPhase.PICKER
                            }
                            TryoutPhase.PICKER -> {
                                tts.stop()
                                onClose()
                            }
                        }
                    },
                    modifier = Modifier.testTag("tryout_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (phase) {
                            TryoutPhase.PICKER -> "Simulasi Tryout"
                            TryoutPhase.RUNNING -> activeExamType.title
                            TryoutPhase.RESULTS -> "Hasil ${activeExamType.badge}"
                            TryoutPhase.OFFICIAL_SAMPLES -> "Contoh Resmi JFT-Basic"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (phase == TryoutPhase.RUNNING) {
                        Text(
                            text = "Soal ${currentIndex + 1} dari ${questions.size} • ${selectedAnswers.size} dijawab",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (phase == TryoutPhase.OFFICIAL_SAMPLES) {
                        Text(
                            text = "9 contoh resmi ©The Japan Foundation • Tanpa skor",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (phase == TryoutPhase.RUNNING) {
                    val urgent = remainingSeconds <= 60
                    val timerColor = if (urgent) SakuraCoral else ToriiOrange
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = timerColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.2.dp, timerColor.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = formatTimerSeconds(remainingSeconds),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = timerColor
                            )
                        }
                    }
                }
            }

            when (phase) {
                TryoutPhase.PICKER -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = metrics.horizontalPadding,
                                end = metrics.horizontalPadding,
                                top = 8.dp,
                                bottom = navBottom + 24.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Simulasi format resmi — soal latihan berwaktu untuk JLPT N5, N4, N3, dan JFT-Basic A2 dengan analisis kelemahan otomatis.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val examOptions = remember {
                            TryoutExamType.entries.map { type ->
                                val preview = TryoutExamBank.buildExamQuestions(type)
                                Triple(
                                    type,
                                    preview.size,
                                    preview.any { it.section == TryoutSection.LISTENING }
                                )
                            }.filter { it.second > 0 }
                        }
                        val officialJftSamples = remember { TryoutExamBank.jftContohResmi }

                        if (examOptions.isEmpty() && officialJftSamples.isEmpty()) {
                            TactileCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = null,
                                        tint = ToriiOrange,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(
                                        text = "Belum ada materi soal tryout",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Bank soal tryout sedang kosong. Materi ujian dapat ditambahkan kembali kapan saja.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            examOptions.forEach { (examType, questionCount, hasListening) ->
                                val (accentColor, shadowColor) = when (examType) {
                                    TryoutExamType.JLPT_N5 -> ToriiOrange to ToriiOrangeDark
                                    TryoutExamType.JLPT_N4 -> MatchaGreen to MatchaGreenDark
                                    TryoutExamType.JLPT_N3 -> FujiIndigo to SoraBlueDark
                                    TryoutExamType.JFT_BASIC -> SoraBlue to SoraBlueDark
                                }
                                ExamTypeCard(
                                    examType = examType,
                                    questionCount = questionCount,
                                    hasListening = hasListening,
                                    accentColor = accentColor,
                                    shadowColor = shadowColor,
                                    onStart = { startExam(examType) },
                                    testTag = "tryout_start_${examType.code.lowercase(Locale.US)}"
                                )
                            }

                            if (officialJftSamples.isNotEmpty()) {
                                TactileCard(borderColor = KobanGold.copy(alpha = 0.6f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = KobanGold.copy(alpha = 0.18f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = null,
                                                tint = KobanGold,
                                                modifier = Modifier
                                                    .padding(12.dp)
                                                    .size(26.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Contoh Soal Resmi JFT-Basic",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${officialJftSamples.size} Soal • ©The Japan Foundation • Mode Pelajari (Tanpa Skor)",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = KobanGold
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Contoh soal publikasi resmi Japan Foundation ditampilkan terpisah di luar simulasi berskor untuk mengenal format asli JFT-Basic.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = { phase = TryoutPhase.OFFICIAL_SAMPLES },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tryout_open_jft_official_samples")
                                    ) {
                                        Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Pelajari ${officialJftSamples.size} Contoh Resmi JFT-Basic")
                                    }
                                }
                            }
                        }

                        if (tryoutLogs.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.History, contentDescription = null, tint = FujiIndigo, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Riwayat Tryout Kamu (${tryoutLogs.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            tryoutLogs.take(8).forEach { log ->
                                TryoutHistoryRow(log)
                            }
                        }
                    }
                }

                TryoutPhase.RUNNING -> {
                    val currentQ = questions.getOrNull(currentIndex)
                    if (currentQ != null) {
                        val sectionColor = when (currentQ.section) {
                            TryoutSection.VOCAB -> ToriiOrange
                            TryoutSection.GRAMMAR -> FujiIndigo
                            TryoutSection.LISTENING -> SoraBlue
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = metrics.horizontalPadding,
                                    end = metrics.horizontalPadding,
                                    top = 6.dp,
                                    bottom = navBottom + 24.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { (currentIndex + 1f) / questions.size.coerceAtLeast(1).toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = sectionColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            // Section Badge
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = sectionColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Bagian: ${currentQ.section.labelId}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = sectionColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            // Question Card
                            TactileCard(borderColor = sectionColor.copy(alpha = 0.5f)) {
                                Text(
                                    text = currentQ.instruction,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))

                                if (currentQ.section == TryoutSection.LISTENING) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = SoraBlue.copy(alpha = 0.12f),
                                        border = BorderStroke(1.2.dp, SoraBlue.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Headphones,
                                                contentDescription = null,
                                                tint = SoraBlue,
                                                modifier = Modifier.size(34.dp)
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Button(
                                                    onClick = { tts.speak(currentQ.audioScriptJp, rateOverride = 0.95f) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = SoraBlue)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(if (tts.isSpeaking) "Memutar..." else "Putar Audio")
                                                }
                                                OutlinedButton(
                                                    onClick = { tts.speak(currentQ.audioScriptJp, rateOverride = 0.72f) }
                                                ) {
                                                    Icon(Icons.Filled.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Pelan")
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }

                                Text(
                                    text = currentQ.promptJp,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 32.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Options
                            val picked = selectedAnswers[currentIndex]
                            currentQ.options.forEachIndexed { optIndex, optText ->
                                val isPicked = picked == optIndex
                                val letter = ('A' + optIndex).toString()
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isPicked) sectionColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isPicked) 2.dp else 1.2.dp,
                                        color = if (isPicked) sectionColor else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedAnswers[currentIndex] = optIndex
                                        }
                                        .testTag("tryout_option_$optIndex")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(if (isPicked) sectionColor else MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = letter,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (isPicked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = optText,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            // Navigation Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { if (currentIndex > 0) currentIndex -= 1 },
                                    enabled = currentIndex > 0,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Sebelumnya")
                                }
                                if (currentIndex + 1 < questions.size) {
                                    Tactile3DButton(
                                        text = "Lanjut",
                                        onClick = { currentIndex += 1 },
                                        containerColor = ToriiOrange,
                                        shadowColor = ToriiOrangeDark,
                                        modifier = Modifier.weight(1.2f),
                                        testTag = "tryout_next_button"
                                    )
                                } else {
                                    Tactile3DButton(
                                        text = "Kumpulkan (${selectedAnswers.size}/${questions.size})",
                                        onClick = { submitExam() },
                                        containerColor = MatchaGreen,
                                        shadowColor = MatchaGreenDark,
                                        modifier = Modifier.weight(1.4f),
                                        testTag = "tryout_submit_button"
                                    )
                                }
                            }
                        }
                    }
                }

                TryoutPhase.RESULTS -> {
                    val summary = resultSummary
                    if (summary != null) {
                        val heroColor = if (summary.passed) MatchaGreen else SakuraCoral
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = metrics.horizontalPadding,
                                    end = metrics.horizontalPadding,
                                    top = 8.dp,
                                    bottom = navBottom + 24.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Hero Result Card
                            TactileCard(borderColor = heroColor) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (summary.passed) Icons.Filled.EmojiEvents else Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = if (summary.passed) KobanGold else SakuraCoral,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = heroColor.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = if (summary.passed) "LULUS STANDAR ${summary.examType.badge}" else "PERLU LATIHAN LAGI",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = heroColor,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                    Text(
                                        text = "${summary.scorePercent}%",
                                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${summary.correctCount} benar dari ${summary.totalQuestions} soal • Waktu ${formatTimerSeconds(summary.durationSeconds)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // Per-section breakdown & weakness tip
                            TactileCard {
                                Text(
                                    text = "Analisis Per Bagian",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(10.dp))
                                SectionScoreBar("Kanji & Kosakata", summary.vocabPercent, ToriiOrange)
                                Spacer(Modifier.height(8.dp))
                                SectionScoreBar("Tata Bahasa (Bunpou)", summary.grammarPercent, FujiIndigo)
                                if (summary.hasListening) {
                                    Spacer(Modifier.height(8.dp))
                                    SectionScoreBar("Listening Audio", summary.listeningPercent, SoraBlue)
                                } else {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Sesi ${summary.examType.badge} ini hanya berisi soal tertulis (tanpa audio Listening).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = KobanGold.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Saran fokus: Perkuat bagian ${summary.weakestSection} agar peluang lulus ujian makin tinggi!",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            // Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showReviewList = !showReviewList },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (showReviewList) "Tutup Pembahasan" else "Lihat Pembahasan")
                                }
                                Tactile3DButton(
                                    text = "Ulangi Tryout",
                                    onClick = { startExam(summary.examType) },
                                    leadingIcon = Icons.Filled.Refresh,
                                    containerColor = ToriiOrange,
                                    shadowColor = ToriiOrangeDark,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (showReviewList) {
                                questions.forEachIndexed { idx, q ->
                                    val picked = selectedAnswers[idx]
                                    val isRight = picked == q.correctIndex
                                    TactileCard(
                                        borderColor = (if (isRight) MatchaGreen else SakuraCoral).copy(alpha = 0.55f)
                                    ) {
                                        Text(
                                            text = "Soal ${idx + 1} • ${q.section.labelId} (${if (isRight) "Benar" else "Salah"})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (isRight) MatchaGreen else SakuraCoral
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = q.promptJp,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (q.audioScriptJp.isNotBlank()) {
                                            Text(
                                                text = "Transkrip: ${q.audioScriptJp}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SoraBlue
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Jawaban benar: ${q.options[q.correctIndex]}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = MatchaGreen
                                        )
                                        if (!isRight && picked != null) {
                                            Text(
                                                text = "Jawabanmu: ${q.options.getOrNull(picked) ?: "-"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SakuraCoral
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = q.explanationId,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                TryoutPhase.OFFICIAL_SAMPLES -> {
                    val sampleQuestions = remember { TryoutExamBank.jftContohResmi }
                    val sampleSelections = remember { mutableStateMapOf<String, Int>() }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = metrics.horizontalPadding,
                                end = metrics.horizontalPadding,
                                top = 8.dp,
                                bottom = navBottom + 24.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TactileCard(borderColor = KobanGold.copy(alpha = 0.55f)) {
                            Text(
                                text = "Contoh Soal Resmi Japan Foundation (©The Japan Foundation)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Pilih jawaban di tiap soal untuk langsung melihat kunci jawaban & pembahasan. Mode ini tidak memengaruhi skor tryout.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        sampleQuestions.forEachIndexed { idx, q ->
                            val picked = sampleSelections[q.id]
                            TactileCard {
                                Text(
                                    text = "Contoh ${idx + 1} • ${q.section.labelId}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SoraBlue
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = q.instruction,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = q.promptJp,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(10.dp))
                                q.options.forEachIndexed { optIndex, optText ->
                                    val isSelected = picked == optIndex
                                    val isCorrectOpt = optIndex == q.correctIndex
                                    val borderColor = when {
                                        picked == null -> MaterialTheme.colorScheme.outline
                                        isCorrectOpt -> MatchaGreen
                                        isSelected -> SakuraCoral
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    }
                                    val bgColor = when {
                                        picked == null -> MaterialTheme.colorScheme.surface
                                        isCorrectOpt -> MatchaGreen.copy(alpha = 0.14f)
                                        isSelected -> SakuraCoral.copy(alpha = 0.14f)
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = bgColor,
                                        border = BorderStroke(if (isSelected || (picked != null && isCorrectOpt)) 1.8.dp else 1.dp, borderColor),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                sampleSelections[q.id] = optIndex
                                            }
                                    ) {
                                        Text(
                                            text = "${'A' + optIndex}. $optText",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (picked != null && isCorrectOpt) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                                if (picked != null) {
                                    Spacer(Modifier.height(8.dp))
                                    val right = picked == q.correctIndex
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = (if (right) MatchaGreen else SakuraCoral).copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = if (right) "Benar! Jawaban: ${q.options[q.correctIndex]}" else "Jawaban benar: ${q.options[q.correctIndex]}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (right) MatchaGreen else SakuraCoral
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = q.explanationId,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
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
    }

    if (showQuitConfirm) {
        AlertDialog(
            onDismissRequest = { showQuitConfirm = false },
            title = { Text("Keluar dari Tryout?") },
            text = { Text("Progres ujian yang sedang berlangsung belum tersimpan jika kamu keluar sekarang.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showQuitConfirm = false
                        tts.stop()
                        phase = TryoutPhase.PICKER
                    }
                ) {
                    Text("Keluar", color = SakuraCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuitConfirm = false }) {
                    Text("Lanjut Ujian")
                }
            }
        )
    }
}

@Composable
private fun ExamTypeCard(
    examType: TryoutExamType,
    questionCount: Int,
    hasListening: Boolean,
    accentColor: Color,
    shadowColor: Color,
    onStart: () -> Unit,
    testTag: String
) {
    TactileCard(borderColor = accentColor.copy(alpha = 0.55f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accentColor.copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = Icons.Filled.School,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = examType.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                val modeTag = if (hasListening) "$questionCount Soal (+Listening)" else "$questionCount Soal Tertulis"
                Text(
                    text = "$modeTag • ${examType.durationMinutes} Menit • Lulus ≥ ${examType.passThresholdPercent}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = examType.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Tactile3DButton(
            text = "Mulai ${examType.badge}",
            onClick = onStart,
            leadingIcon = Icons.Filled.PlayArrow,
            containerColor = accentColor,
            shadowColor = shadowColor,
            modifier = Modifier.fillMaxWidth(),
            testTag = testTag
        )
    }
}

@Composable
private fun SectionScoreBar(label: String, percent: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text("$percent%", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold), color = color)
        }
        LinearProgressIndicator(
            progress = { (percent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun TryoutHistoryRow(log: TryoutLog) {
    val label = when (log.examType) {
        "JFT_BASIC" -> "JFT-Basic A2"
        "JLPT_N4" -> "JLPT N4"
        "JLPT_N3" -> "JLPT N3"
        else -> "JLPT N5"
    }
    val hasListening = log.examType != "JLPT_N4" && log.examType != "JLPT_N3"
    val badgeColor = if (log.passed) MatchaGreen else SakuraCoral
    TactileCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (log.passed) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$label • Skor ${log.scorePercent}% (${log.correctCount}/${log.totalQuestions})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (hasListening) {
                        "Kosakata ${log.vocabPercent}% • Bunpou ${log.grammarPercent}% • Listening ${log.listeningPercent}%"
                    } else {
                        "Kosakata ${log.vocabPercent}% • Bunpou ${log.grammarPercent}%"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = badgeColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = if (log.passed) "LULUS" else "ULANG",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun formatTimerSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
