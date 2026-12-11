package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.anki.DeckCategory
import com.example.data.local.UserOnboardingProfile
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.ToriiOrangeSoft

private data class DemoSampleCard(
    val front: String,
    val reading: String,
    val romaji: String,
    val meaning: String,
    val exampleJp: String,
    val exampleId: String,
    val tag: String
)

private val demoSampleCards = listOf(
    DemoSampleCard(
        front = "日本語",
        reading = "にほんご",
        romaji = "nihongo",
        meaning = "Bahasa Jepang",
        exampleJp = "日本語を勉強します。",
        exampleId = "Saya belajar bahasa Jepang.",
        tag = "Kotoba N5"
    ),
    DemoSampleCard(
        front = "おはよう",
        reading = "おはよう",
        romaji = "ohayou",
        meaning = "Selamat pagi",
        exampleJp = "おはようございます！",
        exampleId = "Selamat pagi! (Sopan)",
        tag = "Irodori Bab 1"
    ),
    DemoSampleCard(
        front = "駅",
        reading = "えき",
        romaji = "eki",
        meaning = "Stasiun kereta",
        exampleJp = "駅はどこですか。",
        exampleId = "Di mana stasiunnya?",
        tag = "Kanji N5"
    )
)

/**
 * Interactive 3D-flipping mini flashcard inside Step 1 so the user experiences
 * the core flashcard interaction right on the welcome screen.
 */
@Composable
internal fun InteractiveOnboardingDemoCard(compact: Boolean) {
    var cardIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    val sample = demoSampleCards[cardIndex]

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "demo_card_flip"
    )
    val density = LocalDensity.current.density
    val showBack = rotation > 90f

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (showBack) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 2.dp,
                color = if (showBack) MatchaGreen.copy(alpha = 0.7f) else ToriiOrange.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 168.dp else 198.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14f * density
                }
                .clip(RoundedCornerShape(24.dp))
                .clickable { isFlipped = !isFlipped }
                .testTag("onboarding_demo_flashcard")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .graphicsLayer {
                        if (showBack) rotationY = 180f
                    },
                contentAlignment = Alignment.Center
            ) {
                if (!showBack) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ToriiOrangeSoft
                        ) {
                            Text(
                                text = "COBA KETUK KARTU • ${sample.tag}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ToriiOrangeDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = sample.front,
                            fontSize = if (compact) 38.sp else 46.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${sample.reading} • ${sample.romaji}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ToriiOrange
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Ketuk untuk balik & lihat arti",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MatchaGreen.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "JAWABAN TERBUKA",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MatchaGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = sample.meaning,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = sample.exampleJp,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ToriiOrange,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = sample.exampleId,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = {
                    isFlipped = false
                    cardIndex = (cardIndex + 1) % demoSampleCards.size
                },
                modifier = Modifier.testTag("onboarding_demo_next_card")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Ganti Contoh Kartu (${cardIndex + 1}/${demoSampleCards.size})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
internal fun OnboardingChoiceCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "choice_card_scale"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accentColor.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = if (selected) 0.22f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) accentColor else Color.Transparent)
                    .then(
                        if (!selected) {
                            Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Dipilih",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun FocusCategoriesStep(
    selected: Set<DeckCategory>,
    onToggle: (DeckCategory) -> Unit
) {
    val options = listOf(
        Triple(DeckCategory.IRODORI, "18 Bab • 841 kartu kosakata kerja & harian", ToriiOrange),
        Triple(DeckCategory.KANJI, "105 Kanji inti JLPT N5 & N4 + On/Kunyomi", FujiIndigo),
        Triple(DeckCategory.KOTOBA, "120 Kotoba esensial N5–N4 + contoh kalimat", SoraBlue),
        Triple(DeckCategory.KANA, "92 huruf Hiragana & Katakana lengkap", SakuraCoral),
        Triple(DeckCategory.BUNPOU, "40 pola tata bahasa inti N5–N4", KobanGold)
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { (category, desc, accent) ->
            val isSelected = category in selected
            OnboardingChoiceCard(
                title = category.labelId,
                subtitle = desc,
                badge = if (isSelected) "Diprioritaskan" else "Ketuk untuk tambah",
                icon = when (category) {
                    DeckCategory.IRODORI -> Icons.Filled.Style
                    DeckCategory.KANJI -> Icons.Filled.Translate
                    DeckCategory.KOTOBA -> Icons.Filled.MenuBook
                    DeckCategory.KANA -> Icons.Filled.Edit
                    else -> Icons.Filled.AutoAwesome
                },
                accentColor = accent,
                selected = isSelected,
                onClick = { onToggle(category) },
                testTag = "onboarding_focus_${category.name.lowercase()}"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DailyPaceAndAssistStep(
    profile: UserOnboardingProfile,
    onUpdate: (UserOnboardingProfile) -> Unit
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled cleanly when finalizing onboarding */ }

    val paces = listOf(
        Triple(10, "Santai", "~3 menit / hari"),
        Triple(20, "Reguler", "~7 menit / hari • Disarankan"),
        Triple(35, "Serius", "~12 menit / hari"),
        Triple(50, "Intensif", "~18 menit / hari")
    )

    val reminderPresets = listOf(
        Triple(false, 20 to 0, "Nanti saja"),
        Triple(true, 7 to 30, "Pagi 07:30"),
        Triple(true, 12 to 30, "Siang 12:30"),
        Triple(true, 17 to 0, "Sore 17:00"),
        Triple(true, 20 to 0, "Malam 20:00")
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Daily Card Pace Grid (2x2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Target Kartu Harian",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            paces.chunked(2).forEach { rowPaces ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPaces.forEach { (goal, title, hint) ->
                        val active = profile.dailyCardGoal == goal
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) ToriiOrange.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) ToriiOrange else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onUpdate(profile.copy(dailyCardGoal = goal)) }
                                .testTag("onboarding_goal_cards_$goal")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "$goal kartu",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (active) ToriiOrange else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = hint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Live Reading Aid Preview + Toggles
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Pratinjau Tampilan Depan Kartu",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Live mini preview box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (profile.preferFurigana) {
                            Text(
                                text = "べんきょう",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ToriiOrange
                            )
                        }
                        Text(
                            text = "勉強",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (profile.preferRomaji) {
                            Text(
                                text = "benkyou",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = SoraBlue
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tampilkan Furigana (ひらがな)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = profile.preferFurigana,
                        onCheckedChange = { onUpdate(profile.copy(preferFurigana = it)) },
                        modifier = Modifier.testTag("onboarding_furigana_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tampilkan Romaji (Alfabet)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = profile.preferRomaji,
                        onCheckedChange = { onUpdate(profile.copy(preferRomaji = it)) },
                        modifier = Modifier.testTag("onboarding_romaji_switch")
                    )
                }
            }
        }

        // 3. Quick Study Reminder Selector
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = KobanGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Waktu Nyaman Belajar Harian",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    reminderPresets.forEach { (enabled, timePair, label) ->
                        val isSelected = if (!enabled) {
                            !profile.wantsReminder
                        } else {
                            profile.wantsReminder &&
                                profile.reminderHour == timePair.first &&
                                profile.reminderMinute == timePair.second
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                                    PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onUpdate(
                                    profile.copy(
                                        wantsReminder = enabled,
                                        reminderHour = timePair.first,
                                        reminderMinute = timePair.second
                                    )
                                )
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ToriiOrange.copy(alpha = 0.16f),
                                selectedLabelColor = ToriiOrange
                            )
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalizedSummaryStep(
    profile: UserOnboardingProfile,
    onEditStep: (Int) -> Unit
) {
    val greetingName = profile.nickname.trim().ifEmpty { "Pelajar Kitsune" }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Highlighted Recommended Starter Deck Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ToriiOrange.copy(alpha = 0.12f),
            border = BorderStroke(2.dp, ToriiOrange.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = ToriiOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "REKOMENDASI DECK PERTAMA UNTUK $greetingName".uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ToriiOrangeDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = profile.recommendedDeckLabel,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Dipilih khusus untuk tujuan \"${profile.goal.title}\" dan level \"${profile.level.shortLabel}\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Personalization summary breakdown (each row tappable to jump back & tweak!)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryEditableRow(
                    label = "Tujuan Belajar",
                    value = profile.goal.title,
                    onEdit = { onEditStep(1) }
                )
                SummaryEditableRow(
                    label = "Level Saat Ini",
                    value = profile.level.title,
                    onEdit = { onEditStep(2) }
                )
                SummaryEditableRow(
                    label = "Fokus Materi",
                    value = profile.focusCategories.joinToString(", ") { it.labelId },
                    onEdit = { onEditStep(3) }
                )
                SummaryEditableRow(
                    label = "Target Harian",
                    value = "${profile.dailyCardGoal} kartu / hari (${profile.estimatedMinutesLabel})",
                    onEdit = { onEditStep(4) }
                )
                SummaryEditableRow(
                    label = "Bantuan Baca & Pengingat",
                    value = buildString {
                        append(
                            when {
                                profile.preferFurigana && profile.preferRomaji -> "Furigana + Romaji"
                                profile.preferFurigana -> "Furigana saja"
                                profile.preferRomaji -> "Romaji saja"
                                else -> "Mode Tantangan (Tanpa bantuan)"
                            }
                        )
                        append(" • ")
                        if (profile.wantsReminder) {
                            append(String.format("Pengingat %02d:%02d", profile.reminderHour, profile.reminderMinute))
                        } else {
                            append("Pengingat nonaktif")
                        }
                    },
                    onEdit = { onEditStep(4) }
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SummaryBadgeChip(Icons.Filled.Style, "1.198 Kartu Siap", MatchaGreen)
            SummaryBadgeChip(Icons.Filled.Schedule, "Algoritma SRS SM-2", FujiIndigo)
        }
    }
}

@Composable
private fun SummaryEditableRow(
    label: String,
    value: String,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onEdit)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = "Ubah $label",
            tint = ToriiOrange,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SummaryBadgeChip(
    icon: ImageVector,
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.13f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}
