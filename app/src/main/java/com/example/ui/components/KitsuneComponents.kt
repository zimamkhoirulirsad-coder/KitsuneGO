package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.firebase.UserProfile
import com.example.ui.theme.KobanGold
import com.example.ui.theme.KobanGoldDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.SoraBlueSoft
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark

/**
 * Duolingo-inspired chunky 3D-beveled tactile button with spring press depth,
 * micro-scale squash, and subtle haptic feedback.
 */
@Composable
fun Tactile3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ToriiOrange,
    shadowColor: Color = ToriiOrangeDark,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    testTag: String = "tactile_button"
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val depth = 5.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) depth else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 750f),
        label = "button_press_offset"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "button_press_scale"
    )
    val effectiveContainer = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant
    val effectiveShadow = if (enabled) shadowColor else MaterialTheme.colorScheme.outline
    val effectiveContent = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .heightIn(min = 54.dp)
            .testTag(testTag)
    ) {
        // Bottom 3D bevel lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = depth)
                .clip(RoundedCornerShape(18.dp))
                .background(effectiveShadow)
        )
        // Top interactive face (GPU translationY avoids relayout on every animation frame)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depth)
                .graphicsLayer { translationY = pressOffset.toPx() }
                .heightIn(min = 49.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(effectiveContainer)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = effectiveContent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
                    color = effectiveContent,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Tactile Washi card with crisp border, bottom bevel shadow, and responsive spring press feel
 * whenever [onClick] is provided. Static cards (onClick == null) skip animation/interaction overhead.
 */
@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    if (onClick == null) {
        Box(modifier = modifier) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 4.dp)
                    .clip(shape)
                    .background(borderColor)
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                shape = shape,
                color = containerColor,
                border = BorderStroke(1.5.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    content = content
                )
            }
        }
        return
    }

    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 750f),
        label = "card_press_offset"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1.0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 700f),
        label = "card_press_scale"
    )

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(borderColor)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .graphicsLayer { translationY = pressOffset.toPx() }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                ),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.5.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                content = content
            )
        }
    }
}

/**
 * Spring-animated progress bar for smooth, responsive progress fills across screens.
 */
@Composable
fun AnimatedSpringProgressBar(
    targetProgress: Float,
    modifier: Modifier = Modifier,
    color: Color = MatchaGreen,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    height: Dp = 12.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "spring_progress"
    )
    LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp)),
        color = color,
        trackColor = trackColor
    )
}

/**
 * Signature Duolingo-style top gamification HUD (Streak, Koban Gems, Hearts, XP)
 * with smooth counter animations and responsive width constraint for tablets/foldables.
 */
@Composable
fun GamificationTopBar(
    profile: UserProfile,
    onHeartsClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = false,
    onToggleTheme: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatPill(
                    icon = Icons.Filled.LocalFireDepartment,
                    value = "${profile.streakCount}",
                    tint = ToriiOrange,
                    contentDesc = "Streak harian ${profile.streakCount} hari"
                )
                StatPill(
                    icon = Icons.Filled.Diamond,
                    value = "${profile.gems}",
                    tint = SoraBlue,
                    contentDesc = "Koban ${profile.gems}"
                )
                StatPill(
                    icon = Icons.Filled.Bolt,
                    value = "${profile.xp} XP",
                    tint = KobanGoldDark,
                    contentDesc = "Total ${profile.xp} XP"
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onHeartsClick()
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("hud_hearts_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Hati tersisa ${profile.hearts} dari 5",
                        tint = SakuraCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    AnimatedStatText(
                        text = "${profile.hearts}",
                        color = SakuraCoral
                    )
                }
                if (onToggleTheme != null) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleTheme()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                            .testTag("hud_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = if (isDarkTheme) "Ganti ke Mode Terang" else "Ganti ke Mode Gelap",
                            tint = if (isDarkTheme) KobanGold else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    icon: ImageVector,
    value: String,
    tint: Color,
    contentDesc: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(4.dp))
        AnimatedStatText(text = value, color = tint)
    }
}

@Composable
private fun AnimatedStatText(
    text: String,
    color: Color
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                (slideOutVertically { it / 2 } + fadeOut())
        },
        label = "hud_stat_change"
    ) { target ->
        Text(
            text = target,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = color
        )
    }
}

/**
 * Reusable Japanese phrase card content with Furigana, Romaji, and normal/slow audio buttons
 * with tactile haptic feedback.
 */
@Composable
fun JapaneseAudioRow(
    japanese: String,
    furigana: String,
    romaji: String,
    showFurigana: Boolean,
    showRomaji: Boolean,
    onPlayNormal: () -> Unit,
    onPlaySlow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayNormal()
            },
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SoraBlue)
                .testTag("play_audio_normal")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "Putar audio pelafalan Jepang",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            if (showFurigana && furigana.isNotBlank() && furigana != japanese) {
                Text(
                    text = furigana,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = japanese,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (showRomaji && romaji.isNotBlank()) {
                Text(
                    text = romaji,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlaySlow()
            },
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(SoraBlueSoft)
                .border(1.dp, SoraBlue.copy(alpha = 0.4f), CircleShape)
                .testTag("play_audio_slow")
        ) {
            Icon(
                imageVector = Icons.Filled.SlowMotionVideo,
                contentDescription = "Putar pelafalan lambat",
                tint = SoraBlue,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun ScoreBadge(score: Int, modifier: Modifier = Modifier) {
    val bgColor = when {
        score >= 85 -> MatchaGreen
        score >= 65 -> KobanGold
        else -> SakuraCoral
    }
    val textColor = if (score in 65..84) Color(0xFF3E2900) else Color.White
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bgColor
    ) {
        Text(
            text = "$score%",
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
