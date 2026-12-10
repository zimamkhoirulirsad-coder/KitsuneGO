package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.ExerciseType
import com.example.data.curriculum.QuizExercise
import com.example.ui.components.AnimatedSpringProgressBar
import com.example.ui.components.JapaneseAudioRow
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.MatchaGreenSoft
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SakuraCoralDark
import com.example.ui.theme.SakuraCoralSoft
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueDark
import com.example.ui.theme.SoraBlueSoft
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.ActiveQuizState

@Composable
fun QuizSessionScreen(
    quizState: ActiveQuizState,
    showFurigana: Boolean,
    showRomaji: Boolean,
    onSelectOption: (String) -> Unit,
    onToggleWordToken: (Int) -> Unit,
    onSelectMatchPair: (String, Boolean) -> Unit,
    onSubmitAnswer: () -> Unit,
    onContinue: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    if (quizState.isFinished) {
        LessonCompleteCelebration(
            quizState = quizState,
            onDone = onClose
        )
        return
    }

    val exercise = quizState.unit.exercises[quizState.currentIndex]
    val progress = (quizState.currentIndex.toFloat() + if (quizState.answeredCorrectly != null) 1f else 0.15f) /
        quizState.unit.exercises.size.coerceAtLeast(1).toFloat()

    // Automatically speak audio on Listen & Choose questions
    LaunchedEffect(exercise.id) {
        if (exercise.type == ExerciseType.LISTEN_AND_CHOOSE && exercise.audioJapanese.isNotBlank()) {
            onPlayAudio(exercise.audioJapanese, false)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = computeResponsiveMetrics(maxWidth, maxHeight)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quiz Top Bar
            Row(
                modifier = Modifier
                    .widthIn(max = metrics.contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("quiz_close_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Keluar latihan",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedSpringProgressBar(
                targetProgress = progress.coerceIn(0f, 1f),
                modifier = Modifier.weight(1f),
                color = MatchaGreen,
                height = 14.dp
            )
            Spacer(Modifier.width(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = "Hati tersisa ${quizState.sessionHearts}",
                    tint = SakuraCoral,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${quizState.sessionHearts}",
                    style = MaterialTheme.typography.titleMedium,
                    color = SakuraCoral
                )
            }
        }

        // Scrollable Exercise Body with smooth slide+fade transitions between questions
        AnimatedContent(
            targetState = exercise.id,
            transitionSpec = {
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 4 } + fadeOut())
            },
            modifier = Modifier
                .widthIn(max = metrics.contentMaxWidth)
                .weight(1f),
            label = "quiz_question_transition"
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (quizState.comboCount >= 2) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = KobanGold.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = "COMBO ${quizState.comboCount}x BERUNTUN!",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = KobanGoldDark,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                Text(
                    text = exercise.promptId,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )

                when (exercise.type) {
                    ExerciseType.MULTIPLE_CHOICE_MEANING -> MultipleChoiceContent(
                        exercise = exercise,
                        selectedOption = quizState.selectedOption,
                        locked = quizState.answeredCorrectly != null,
                        showFurigana = showFurigana,
                        showRomaji = showRomaji,
                        onSelect = onSelectOption,
                        onPlayAudio = onPlayAudio
                    )

                    ExerciseType.LISTEN_AND_CHOOSE -> ListenAndChooseContent(
                        exercise = exercise,
                        selectedOption = quizState.selectedOption,
                        locked = quizState.answeredCorrectly != null,
                        onSelect = onSelectOption,
                        onPlayAudio = onPlayAudio
                    )

                    ExerciseType.WORD_BANK_BUILD -> WordBankContent(
                        exercise = exercise,
                        selectedIndices = quizState.selectedWordTokens,
                        locked = quizState.answeredCorrectly != null,
                        onToggleToken = onToggleWordToken,
                        onPlayAudio = onPlayAudio
                    )

                    ExerciseType.MATCH_PAIRS -> MatchPairsContent(
                        exercise = exercise,
                        matchedIds = quizState.matchedPairIds,
                        selectedJpId = quizState.selectedJpPairId,
                        wrongId = quizState.wrongPairFlashId,
                        showFurigana = showFurigana,
                        onSelectPair = onSelectMatchPair
                    )
                }
            }
        }

        // Bottom Action / Feedback Area
        val answered = quizState.answeredCorrectly
        if (quizState.outOfHearts) {
            FeedbackFooter(
                isCorrect = false,
                title = "Hati kamu habis!",
                explanation = "Jangan khawatir, kamu bisa isi ulang Hati di tab Profil pakai Koban lalu coba lagi.",
                buttonText = "Kembali ke Peta",
                onContinue = onContinue
            )
        } else if (answered != null) {
            AnimatedVisibility(
                visible = true,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn()
            ) {
                FeedbackFooter(
                    isCorrect = answered,
                    title = if (answered) "Luar Biasa! Hebat sekali!" else "Hampir tepat!",
                    explanation = exercise.explanationId,
                    buttonText = "Lanjut",
                    onContinue = onContinue
                )
            }
        } else if (exercise.type != ExerciseType.MATCH_PAIRS) {
            val canCheck = when (exercise.type) {
                ExerciseType.WORD_BANK_BUILD -> quizState.selectedWordTokens.isNotEmpty()
                else -> quizState.selectedOption != null
            }
            Box(
                modifier = Modifier
                    .widthIn(max = metrics.contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding, vertical = 14.dp)
            ) {
                Tactile3DButton(
                    text = "Periksa Jawaban",
                    onClick = onSubmitAnswer,
                    enabled = canCheck,
                    containerColor = MatchaGreen,
                    shadowColor = MatchaGreenDark,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "quiz_check_answer_button"
                )
            }
        }
    }
    }
}

@Composable
private fun MultipleChoiceContent(
    exercise: QuizExercise,
    selectedOption: String?,
    locked: Boolean,
    showFurigana: Boolean,
    showRomaji: Boolean,
    onSelect: (String) -> Unit,
    onPlayAudio: (String, Boolean) -> Unit
) {
    TactileCard {
        JapaneseAudioRow(
            japanese = exercise.japaneseText,
            furigana = exercise.furiganaText,
            romaji = exercise.romajiText,
            showFurigana = showFurigana,
            showRomaji = showRomaji,
            onPlayNormal = { onPlayAudio(exercise.audioJapanese.ifBlank { exercise.japaneseText }, false) },
            onPlaySlow = { onPlayAudio(exercise.audioJapanese.ifBlank { exercise.japaneseText }, true) }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        exercise.options.forEachIndexed { idx, option ->
            OptionCard(
                text = option,
                selected = selectedOption == option,
                enabled = !locked,
                onClick = { onSelect(option) },
                testTag = "quiz_option_$idx"
            )
        }
    }
}

@Composable
private fun ListenAndChooseContent(
    exercise: QuizExercise,
    selectedOption: String?,
    locked: Boolean,
    onSelect: (String) -> Unit,
    onPlayAudio: (String, Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = { onPlayAudio(exercise.audioJapanese, false) },
            shape = RoundedCornerShape(24.dp),
            color = SoraBlue,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(96.dp)
                .testTag("listen_normal_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Putar audio pertanyaan",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Surface(
            onClick = { onPlayAudio(exercise.audioJapanese, true) },
            shape = RoundedCornerShape(20.dp),
            color = SoraBlueSoft,
            border = BorderStroke(2.dp, SoraBlue),
            modifier = Modifier
                .size(72.dp)
                .testTag("listen_slow_button")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SlowMotionVideo,
                    contentDescription = "Putar audio lambat",
                    tint = SoraBlueDark,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Pelan",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoraBlueDark
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        exercise.options.forEachIndexed { idx, option ->
            OptionCard(
                text = option,
                selected = selectedOption == option,
                enabled = !locked,
                onClick = { onSelect(option) },
                testTag = "listen_option_$idx"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordBankContent(
    exercise: QuizExercise,
    selectedIndices: List<Int>,
    locked: Boolean,
    onToggleToken: (Int) -> Unit,
    onPlayAudio: (String, Boolean) -> Unit
) {
    TactileCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = { onPlayAudio(exercise.audioJapanese, false) },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SoraBlue)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Putar contoh kalimat",
                    tint = Color.White
                )
            }
            Column {
                Text(
                    text = "Terjemahan target:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = exercise.japaneseText,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    // Assembled Sentence Tray
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        if (selectedIndices.isEmpty()) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "Ketuk potongan kata di bawah untuk menyusun kalimat...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            FlowRow(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selectedIndices.forEach { tokenIdx ->
                    val token = exercise.wordBankTokens.getOrNull(tokenIdx).orEmpty()
                    WordTokenChip(
                        text = token,
                        highlighted = true,
                        onClick = { if (!locked) onToggleToken(tokenIdx) }
                    )
                }
            }
        }
    }

    // Available Word Bank Chips
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        exercise.wordBankTokens.forEachIndexed { idx, token ->
            val used = idx in selectedIndices
            WordTokenChip(
                text = token,
                highlighted = false,
                dimmed = used,
                onClick = { if (!locked && !used) onToggleToken(idx) }
            )
        }
    }
}

@Composable
private fun WordTokenChip(
    text: String,
    highlighted: Boolean,
    dimmed: Boolean = false,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !dimmed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 750f),
        label = "token_scale"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            dimmed -> MaterialTheme.colorScheme.surfaceVariant
            highlighted -> SoraBlueSoft
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.5.dp,
            color = when {
                dimmed -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                highlighted -> SoraBlue
                else -> MaterialTheme.colorScheme.outline
            }
        ),
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                enabled = !dimmed,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = if (dimmed) Color.Transparent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun MatchPairsContent(
    exercise: QuizExercise,
    matchedIds: Set<String>,
    selectedJpId: String?,
    wrongId: String?,
    showFurigana: Boolean,
    onSelectPair: (String, Boolean) -> Unit
) {
    val shuffledIndo = remember(exercise.id) { exercise.matchPairs.shuffled() }

    Text(
        text = "Ketuk kartu Jepang di kiri, lalu ketuk artinya di kanan.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            exercise.matchPairs.forEach { pair ->
                val isMatched = pair.id in matchedIds
                val isSelected = selectedJpId == pair.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isMatched -> MatchaGreenSoft
                        isSelected -> SoraBlueSoft
                        else -> MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.5.dp,
                        color = when {
                            isMatched -> MatchaGreen
                            isSelected -> SoraBlue
                            else -> MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isMatched) { onSelectPair(pair.id, true) }
                        .testTag("match_jp_${pair.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showFurigana && pair.reading != pair.japanese) {
                            Text(
                                text = pair.reading,
                                style = MaterialTheme.typography.labelSmall,
                                color = ToriiOrange,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = pair.japanese,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isMatched) MatchaGreenDark else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            shuffledIndo.forEach { pair ->
                val isMatched = pair.id in matchedIds
                val isWrong = wrongId == pair.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isMatched -> MatchaGreenSoft
                        isWrong -> SakuraCoralSoft
                        else -> MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isWrong) 2.dp else 1.5.dp,
                        color = when {
                            isMatched -> MatchaGreen
                            isWrong -> SakuraCoral
                            else -> MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isMatched) { onSelectPair(pair.id, false) }
                        .testTag("match_id_${pair.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pair.indonesian,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isMatched) MatchaGreenDark else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionCard(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 750f),
        label = "option_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) SoraBlueSoft else MaterialTheme.colorScheme.surface,
        label = "option_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) SoraBlue else MaterialTheme.colorScheme.outline,
        label = "option_border"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.5.dp,
            color = borderColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .testTag(testTag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) SoraBlueDark else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
        )
    }
}

@Composable
private fun FeedbackFooter(
    isCorrect: Boolean,
    title: String,
    explanation: String,
    buttonText: String,
    onContinue: () -> Unit
) {
    val bgColor = if (isCorrect) MatchaGreenSoft else SakuraCoralSoft
    val accent = if (isCorrect) MatchaGreenDark else SakuraCoralDark
    val btnColor = if (isCorrect) MatchaGreen else SakuraCoral
    val btnShadow = if (isCorrect) MatchaGreenDark else SakuraCoralDark

    Surface(
        color = bgColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Error,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = accent
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(14.dp))
            Tactile3DButton(
                text = buttonText,
                onClick = onContinue,
                containerColor = btnColor,
                shadowColor = btnShadow,
                modifier = Modifier.fillMaxWidth(),
                testTag = "quiz_continue_button"
            )
        }
    }
}

@Composable
private fun LessonCompleteCelebration(
    quizState: ActiveQuizState,
    onDone: () -> Unit
) {
    val total = quizState.unit.exercises.size.coerceAtLeast(1)
    val accuracy = ((quizState.correctCount * 100) / total).coerceIn(0, 100)
    val stars = when {
        accuracy >= 90 -> 3
        accuracy >= 70 -> 2
        else -> 1
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_kitsune_celebrate_1796776863150),
            contentDescription = "Kitsune merayakan kelulusan unit",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(28.dp))
        )

        Spacer(Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { idx ->
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = if (idx < stars) KobanGold else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Unit Selesai!",
            style = MaterialTheme.typography.displaySmall,
            color = ToriiOrange
        )
        Text(
            text = "${quizState.unit.titleJp} • ${quizState.unit.titleId}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RewardStatBox(
                label = "TOTAL XP",
                value = "+${quizState.earnedXp}",
                icon = Icons.Filled.Bolt,
                accent = KobanGoldDark,
                modifier = Modifier.weight(1f)
            )
            RewardStatBox(
                label = "KOBAN",
                value = "+${quizState.earnedGems}",
                icon = Icons.Filled.Diamond,
                accent = SoraBlue,
                modifier = Modifier.weight(1f)
            )
            RewardStatBox(
                label = "AKURASI",
                value = "$accuracy%",
                icon = Icons.Filled.CheckCircle,
                accent = MatchaGreen,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(28.dp))

        Tactile3DButton(
            text = "Kembali ke Peta Belajar",
            onClick = onDone,
            containerColor = ToriiOrange,
            shadowColor = ToriiOrangeDark,
            modifier = Modifier.fillMaxWidth(),
            testTag = "lesson_complete_done_button"
        )
    }
}

@Composable
private fun RewardStatBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, accent),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accent
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    color = accent
                )
            }
        }
    }
}
