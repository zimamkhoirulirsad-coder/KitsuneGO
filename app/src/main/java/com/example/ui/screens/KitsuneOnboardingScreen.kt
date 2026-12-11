package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.anki.DeckCategory
import com.example.data.local.JapaneseLevel
import com.example.data.local.LearningGoal
import com.example.data.local.UserOnboardingProfile
import com.example.ui.components.Tactile3DButton
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.ToriiOrangeSoft
import com.example.ui.theme.computeResponsiveMetrics

private const val TOTAL_ONBOARDING_STEPS = 6

private data class StepCopy(
    val eyebrow: String,
    val title: String,
    val subtitle: String
)

private fun stepCopyFor(step: Int): StepCopy = when (step) {
    0 -> StepCopy(
        eyebrow = "SELAMAT DATANG DI KITSUNEGO",
        title = "Hafalan Jepang lebih cepat & terarah",
        subtitle = "Coba ketuk kartu di bawah ini, lalu beri tahu sedikit tentang kebutuhan belajarmu agar deck & target harian langsung pas."
    )
    1 -> StepCopy(
        eyebrow = "LANGKAH 2 • TUJUAN BELAJAR",
        title = "Apa tujuan utama belajarmu?",
        subtitle = "Kami akan menyesuaikan rekomendasi deck awal sesuai fokus yang paling kamu butuhkan."
    )
    2 -> StepCopy(
        eyebrow = "LANGKAH 3 • LEVEL SAAT INI",
        title = "Seberapa jauh kemampuan Jepangmu sekarang?",
        subtitle = "Pilihan ini otomatis mengatur bantuan Furigana dan Romaji di bagian depan flashcard."
    )
    3 -> StepCopy(
        eyebrow = "LANGKAH 4 • FOKUS MATERI",
        title = "Materi apa saja yang ingin kamu prioritaskan?",
        subtitle = "Bisa pilih lebih dari satu. Kamu tetap punya akses penuh ke seluruh 25 deck kapan saja."
    )
    4 -> StepCopy(
        eyebrow = "LANGKAH 5 • TARGET & KEBIASAAN",
        title = "Atur ritme belajar harianmu",
        subtitle = "Konsisten sedikit setiap hari jauh lebih efektif daripada menumpuk banyak kartu sekaligus."
    )
    else -> StepCopy(
        eyebrow = "RENCANA PERSONAL SIAP",
        title = "Profil belajarmu sudah kami siapkan!",
        subtitle = "Semua pengaturan di bawah ini langsung diterapkan dan bisa diubah kapan saja di tab Statistik."
    )
}

/**
 * Complete, interactive, multi-device responsive onboarding flow to discover
 * user learning goals, Japanese proficiency level, focus categories, daily pace,
 * reading aids, and reminder preferences.
 */
@Composable
fun KitsuneOnboardingScreen(
    initialProfile: UserOnboardingProfile,
    isEditingExisting: Boolean = false,
    onComplete: (UserOnboardingProfile) -> Unit,
    onCancelEdit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var draftProfile by remember(initialProfile) { mutableStateOf(initialProfile) }

    BackHandler(enabled = currentStep > 0 || (isEditingExisting && onCancelEdit != null)) {
        if (currentStep > 0) {
            currentStep -= 1
        } else {
            onCancelEdit?.invoke()
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (currentStep + 1f) / TOTAL_ONBOARDING_STEPS.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "onboarding_step_progress"
    )
    val copy = stepCopyFor(currentStep)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("kitsune_onboarding_screen")
    ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val metrics = computeResponsiveMetrics(screenWidth, screenHeight)
        val useTwoPane = screenWidth >= 720.dp || (screenWidth >= 600.dp && screenHeight < 520.dp)
        val isCompactHeight = screenHeight < 560.dp

        val topBar: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding, vertical = if (isCompactHeight) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep > 0 || (isEditingExisting && onCancelEdit != null)) {
                    IconButton(
                        onClick = {
                            if (currentStep > 0) currentStep -= 1 else onCancelEdit?.invoke()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = ToriiOrange,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Spacer(Modifier.width(10.dp))

                Text(
                    text = "${currentStep + 1}/$TOTAL_ONBOARDING_STEPS",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (currentStep < TOTAL_ONBOARDING_STEPS - 1) {
                    TextButton(
                        onClick = {
                            if (isEditingExisting && onCancelEdit != null) {
                                onCancelEdit()
                            } else {
                                onComplete(draftProfile)
                            }
                        },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = if (isEditingExisting) "Batal" else "Lewati",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        val stepBody: @Composable (Modifier) -> Unit = { bodyMod ->
            val scrollState = rememberScrollState()
            Column(
                modifier = bodyMod
                    .verticalScroll(scrollState)
                    .padding(horizontal = metrics.horizontalPadding, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!useTwoPane) {
                    OnboardingStepHeader(
                        eyebrow = copy.eyebrow,
                        title = copy.title,
                        subtitle = copy.subtitle,
                        compact = isCompactHeight
                    )
                }

                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        val enterSlide = slideInHorizontally(animationSpec = tween(220)) { width ->
                            if (forward) width / 5 else -width / 5
                        } + fadeIn(tween(200))
                        val exitSlide = slideOutHorizontally(animationSpec = tween(180)) { width ->
                            if (forward) -width / 6 else width / 6
                        } + fadeOut(tween(160))
                        enterSlide togetherWith exitSlide
                    },
                    label = "onboarding_step_transition"
                ) { step ->
                    when (step) {
                        0 -> WelcomeDemoStep(
                            nickname = draftProfile.nickname,
                            onNicknameChange = { draftProfile = draftProfile.copy(nickname = it.take(30)) },
                            compact = isCompactHeight
                        )
                        1 -> LearningGoalStep(
                            selectedGoal = draftProfile.goal,
                            onSelectGoal = { goal ->
                                val smartFocus = when (goal) {
                                    LearningGoal.WORK_IRODORI -> setOf(DeckCategory.IRODORI, DeckCategory.KOTOBA)
                                    LearningGoal.JLPT_PREP -> setOf(DeckCategory.KANJI, DeckCategory.KOTOBA, DeckCategory.BUNPOU)
                                    LearningGoal.FROM_ZERO -> setOf(DeckCategory.KANA, DeckCategory.IRODORI)
                                    LearningGoal.HOBBY_TRAVEL -> setOf(DeckCategory.KOTOBA, DeckCategory.IRODORI)
                                }
                                draftProfile = draftProfile.copy(goal = goal, focusCategories = smartFocus)
                            }
                        )
                        2 -> JapaneseLevelStep(
                            selectedLevel = draftProfile.level,
                            onSelectLevel = { level ->
                                draftProfile = draftProfile.copy(
                                    level = level,
                                    preferFurigana = level.defaultFurigana,
                                    preferRomaji = level.defaultRomaji
                                )
                            }
                        )
                        3 -> FocusCategoriesStep(
                            selected = draftProfile.focusCategories,
                            onToggle = { cat ->
                                val next = draftProfile.focusCategories.toMutableSet()
                                if (cat in next) {
                                    if (next.size > 1) next.remove(cat)
                                } else {
                                    next.add(cat)
                                }
                                draftProfile = draftProfile.copy(focusCategories = next)
                            }
                        )
                        4 -> DailyPaceAndAssistStep(
                            profile = draftProfile,
                            onUpdate = { updated -> draftProfile = updated }
                        )
                        else -> PersonalizedSummaryStep(
                            profile = draftProfile,
                            onEditStep = { targetStep -> currentStep = targetStep }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }

        val bottomCtaBar: @Composable () -> Unit = {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding, vertical = if (isCompactHeight) 8.dp else 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isFinal = currentStep == TOTAL_ONBOARDING_STEPS - 1
                    Tactile3DButton(
                        text = when {
                            isFinal && isEditingExisting -> "Simpan Perubahan"
                            isFinal -> "Mulai Belajar Sekarang"
                            currentStep == 0 -> "Kenali Kebutuhanku"
                            else -> "Lanjut"
                        },
                        onClick = {
                            if (isFinal) {
                                onComplete(draftProfile)
                            } else {
                                currentStep += 1
                            }
                        },
                        leadingIcon = if (isFinal) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                        containerColor = if (isFinal) MatchaGreen else ToriiOrange,
                        shadowColor = if (isFinal) MatchaGreenDark else ToriiOrangeDark,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = if (isFinal) "onboarding_finish_button" else "onboarding_next_button"
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.widthIn(max = metrics.contentMaxWidth).fillMaxWidth()) {
                topBar()
            }

            if (useTwoPane) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = metrics.contentMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left visual & contextual pane
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.5.dp, ToriiOrange.copy(alpha = 0.35f)),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(if (screenHeight < 520.dp) 112.dp else 164.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_kitsune_splash_1796948249298),
                                contentDescription = "Ilustrasi KitsuneGo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        OnboardingStepHeader(
                            eyebrow = copy.eyebrow,
                            title = copy.title,
                            subtitle = copy.subtitle,
                            compact = screenHeight < 520.dp
                        )
                        Spacer(Modifier.height(16.dp))
                        StepDotsRow(currentStep = currentStep, total = TOTAL_ONBOARDING_STEPS)
                    }

                    // Right interactive controls + CTA pane
                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    ) {
                        stepBody(Modifier.weight(1f).fillMaxWidth())
                        bottomCtaBar()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                ) {
                    stepBody(Modifier.weight(1f).fillMaxWidth())
                    bottomCtaBar()
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    compact: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = ToriiOrangeSoft
        ) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ToriiOrangeDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Text(
            text = title,
            style = if (compact) {
                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            } else {
                MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
            },
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StepDotsRow(currentStep: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { index ->
            val active = index == currentStep
            val completed = index < currentStep
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(if (active) 24.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            active -> ToriiOrange
                            completed -> MatchaGreen
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        }
                    )
            )
        }
    }
}

@Composable
private fun WelcomeDemoStep(
    nickname: String,
    onNicknameChange: (String) -> Unit,
    compact: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        InteractiveOnboardingDemoCard(compact = compact)

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Siapa nama panggilanmu? (Opsional)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = onNicknameChange,
                    placeholder = { Text("Contoh: Raka, Nadia, Kenji...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_nickname_input")
                )
            }
        }
    }
}

@Composable
private fun LearningGoalStep(
    selectedGoal: LearningGoal,
    onSelectGoal: (LearningGoal) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LearningGoal.entries.forEach { goal ->
            val (icon, accent) = when (goal) {
                LearningGoal.WORK_IRODORI -> Icons.Filled.WorkOutline to ToriiOrange
                LearningGoal.JLPT_PREP -> Icons.Filled.School to FujiIndigo
                LearningGoal.FROM_ZERO -> Icons.Filled.MenuBook to MatchaGreen
                LearningGoal.HOBBY_TRAVEL -> Icons.Filled.FlightTakeoff to SoraBlue
            }
            OnboardingChoiceCard(
                title = goal.title,
                subtitle = goal.subtitle,
                badge = goal.badge,
                icon = icon,
                accentColor = accent,
                selected = selectedGoal == goal,
                onClick = { onSelectGoal(goal) },
                testTag = "onboarding_goal_${goal.name.lowercase()}"
            )
        }
    }
}

@Composable
private fun JapaneseLevelStep(
    selectedLevel: JapaneseLevel,
    onSelectLevel: (JapaneseLevel) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        JapaneseLevel.entries.forEach { level ->
            val accent = when (level) {
                JapaneseLevel.ABSOLUTE_BEGINNER -> MatchaGreen
                JapaneseLevel.BASIC_KANA -> SoraBlue
                JapaneseLevel.JLPT_N5 -> ToriiOrange
                JapaneseLevel.INTERMEDIATE_N4 -> FujiIndigo
            }
            val badge = when {
                level.defaultFurigana && level.defaultRomaji -> "Furigana + Romaji"
                level.defaultFurigana -> "Furigana saja"
                else -> "Tanpa bantuan"
            }
            OnboardingChoiceCard(
                title = level.title,
                subtitle = level.subtitle,
                badge = badge,
                icon = if (level == JapaneseLevel.INTERMEDIATE_N4) Icons.Filled.AutoAwesome else Icons.Filled.MenuBook,
                accentColor = accent,
                selected = selectedLevel == level,
                onClick = { onSelectLevel(level) },
                testTag = "onboarding_level_${level.name.lowercase()}"
            )
        }
    }
}
