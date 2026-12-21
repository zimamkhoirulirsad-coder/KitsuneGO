package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.audio.KitsuneSoundEffect
import com.example.data.audio.LocalCelebrationSoundPlayer
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class CelebrationType {
    QUIZ_SUCCESS,
    STREAK_MAINTAINED,
    TRYOUT_VICTORY,
    SESSION_COMPLETE,
    QUEST_CLAIMED
}

@Immutable
data class CelebrationEvent(
    val id: Long = System.nanoTime(),
    val type: CelebrationType,
    val title: String,
    val subtitle: String,
    val streakDays: Int = 0
)

private enum class ParticleShape {
    CONFETTI_RIBBON,
    SAKURA_PETAL,
    STAR_SPARK,
    FLAME_DROP,
    GOLD_CIRCLE
}

private data class CelebrationParticle(
    val startXFraction: Float,
    val startYFraction: Float,
    val vxFraction: Float,
    val vyFraction: Float,
    val gravityFraction: Float,
    val drag: Float,
    val sizeDp: Float,
    val aspect: Float,
    val initialAngleDeg: Float,
    val spinSpeedDeg: Float,
    val swayAmplitudeDp: Float,
    val swayFrequency: Float,
    val swayPhase: Float,
    val delaySec: Float,
    val lifeSec: Float,
    val color: Color,
    val shape: ParticleShape
)

private const val CELEBRATION_TOTAL_DURATION_SEC = 3.1f

/**
 * Full-screen non-blocking particle burst + spring-animated celebration badge.
 * Plays procedural Japanese fanfare audio + subtle haptics automatically on each new event.
 */
@Composable
fun CelebrationOverlay(
    event: CelebrationEvent?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (event == null) return

    val soundPlayer = LocalCelebrationSoundPlayer.current
    val haptic = LocalHapticFeedback.current

    val particles = remember(event.id) { generateParticles(event.type, event.id) }
    var elapsedSec by remember(event.id) { mutableFloatStateOf(0f) }
    var showBanner by remember(event.id) { mutableStateOf(false) }

    // Trigger sound effect, haptics, and banner visibility once per event
    LaunchedEffect(event.id) {
        val sound = when (event.type) {
            CelebrationType.STREAK_MAINTAINED -> KitsuneSoundEffect.STREAK_MAINTAINED
            CelebrationType.TRYOUT_VICTORY -> KitsuneSoundEffect.TRYOUT_VICTORY
            CelebrationType.QUEST_CLAIMED -> KitsuneSoundEffect.QUEST_CLAIMED
            CelebrationType.QUIZ_SUCCESS,
            CelebrationType.SESSION_COMPLETE -> KitsuneSoundEffect.QUIZ_COMPLETE
        }
        soundPlayer?.play(sound)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        showBanner = true
        delay(2450L)
        showBanner = false
    }

    // 60fps physics ticker via withFrameNanos
    LaunchedEffect(event.id) {
        var firstFrameNanos = -1L
        while (elapsedSec < CELEBRATION_TOTAL_DURATION_SEC) {
            withFrameNanos { frameNanos ->
                if (firstFrameNanos < 0L) {
                    firstFrameNanos = frameNanos
                }
                elapsedSec = ((frameNanos - firstFrameNanos) / 1_000_000_000f)
                    .coerceAtLeast(0f)
            }
        }
        onFinished()
    }

    val accentColor = when (event.type) {
        CelebrationType.STREAK_MAINTAINED -> ToriiOrange
        CelebrationType.TRYOUT_VICTORY -> KobanGold
        CelebrationType.QUEST_CLAIMED -> KobanGold
        CelebrationType.SESSION_COMPLETE -> MatchaGreen
        CelebrationType.QUIZ_SUCCESS -> SakuraCoral
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("celebration_overlay")
    ) {
        // 1. Hardware-accelerated particle & shockwave layer (non-blocking for taps)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // Subtle expanding celebratory halo ring near top-center during first 0.85s
            if (elapsedSec < 0.85f) {
                val p = (elapsedSec / 0.85f).coerceIn(0f, 1f)
                val eased = 1f - (1f - p) * (1f - p)
                val ringRadius = (w * 0.08f) + (w * 0.42f * eased)
                val ringAlpha = (1f - p) * 0.34f
                drawCircle(
                    color = accentColor.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = Offset(w * 0.5f, h * 0.16f),
                    style = Stroke(width = (6.dp.toPx() * (1f - p * 0.65f)).coerceAtLeast(1.5f))
                )
            }

            val densityPx = density
            for (i in particles.indices) {
                val pt = particles[i]
                val localT = elapsedSec - pt.delaySec
                if (localT <= 0f || localT >= pt.lifeSec) continue

                val norm = (localT / pt.lifeSec).coerceIn(0f, 1f)
                val fadeIn = (norm / 0.08f).coerceIn(0f, 1f)
                val fadeOut = ((1f - norm) / 0.32f).coerceIn(0f, 1f)
                val alpha = (fadeIn * fadeOut).coerceIn(0f, 1f)
                if (alpha <= 0.01f) continue

                // Exponential drag integration for natural burst deceleration
                val damp = (1f - kotlin.math.exp(-pt.drag * localT)) / pt.drag
                val swayPx = sin(localT * pt.swayFrequency + pt.swayPhase) * pt.swayAmplitudeDp * densityPx

                val x = (pt.startXFraction * w) + (pt.vxFraction * w * damp) + swayPx
                val y = (pt.startYFraction * h) +
                    (pt.vyFraction * h * damp) +
                    (0.5f * pt.gravityFraction * h * localT * localT)

                if (x < -60f || x > w + 60f || y < -80f || y > h + 80f) continue

                val radiusPx = pt.sizeDp * densityPx * (0.85f + 0.2f * fadeIn)
                val angle = pt.initialAngleDeg + pt.spinSpeedDeg * localT
                val shimmerScaleX = if (pt.shape == ParticleShape.CONFETTI_RIBBON || pt.shape == ParticleShape.SAKURA_PETAL) {
                    (0.35f + 0.65f * kotlin.math.abs(cos(localT * 5.5f + pt.swayPhase)))
                } else {
                    1f
                }

                drawParticle(
                    shape = pt.shape,
                    center = Offset(x, y),
                    sizePx = radiusPx,
                    aspect = pt.aspect,
                    angleDeg = angle,
                    scaleX = shimmerScaleX,
                    color = pt.color.copy(alpha = alpha)
                )
            }
        }

        // 2. Floating spring-animated celebration pill banner (safe-area aware, tappable to dismiss)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            AnimatedVisibility(
                visible = showBanner,
                enter = slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + scaleIn(
                    initialScale = 0.86f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut()
            ) {
                CelebrationBannerPill(
                    event = event,
                    accentColor = accentColor,
                    onClick = {
                        showBanner = false
                        onFinished()
                    }
                )
            }
        }
    }
}

@Composable
private fun CelebrationBannerPill(
    event: CelebrationEvent,
    accentColor: Color,
    onClick: () -> Unit
) {
    val icon = when (event.type) {
        CelebrationType.STREAK_MAINTAINED -> Icons.Filled.LocalFireDepartment
        CelebrationType.TRYOUT_VICTORY -> Icons.Filled.EmojiEvents
        CelebrationType.QUEST_CLAIMED -> Icons.Filled.Stars
        CelebrationType.QUIZ_SUCCESS,
        CelebrationType.SESSION_COMPLETE -> Icons.Filled.AutoAwesome
    }

    val secondaryAccent = when (event.type) {
        CelebrationType.STREAK_MAINTAINED -> KobanGold
        CelebrationType.TRYOUT_VICTORY -> ToriiOrange
        CelebrationType.QUEST_CLAIMED -> MatchaGreen
        CelebrationType.SESSION_COMPLETE -> SoraBlue
        CelebrationType.QUIZ_SUCCESS -> KobanGold
    }

    val badgeTag = when (event.type) {
        CelebrationType.STREAK_MAINTAINED ->
            if (event.streakDays > 0) "🔥 ${event.streakDays} HARI" else "🔥 STREAK"
        CelebrationType.TRYOUT_VICTORY -> "LULUS"
        CelebrationType.QUEST_CLAIMED -> "MISI"
        CelebrationType.SESSION_COMPLETE -> "SELESAI"
        CelebrationType.QUIZ_SUCCESS -> "KUIS"
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    accentColor.copy(alpha = 0.85f),
                    secondaryAccent.copy(alpha = 0.85f)
                )
            )
        ),
        modifier = Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("celebration_banner_pill")
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.14f),
                            secondaryAccent.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(accentColor, secondaryAccent))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = event.title,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = badgeTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawParticle(
    shape: ParticleShape,
    center: Offset,
    sizePx: Float,
    aspect: Float,
    angleDeg: Float,
    scaleX: Float,
    color: Color
) {
    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = angleDeg, pivot = Offset.Zero)
        if (scaleX != 1f) {
            scale(scaleX = scaleX, scaleY = 1f, pivot = Offset.Zero)
        }
    }) {
        when (shape) {
            ParticleShape.CONFETTI_RIBBON -> {
                val rw = sizePx * aspect
                val rh = sizePx * 0.55f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(-rw / 2f, -rh / 2f),
                    size = Size(rw, rh),
                    cornerRadius = CornerRadius(rh * 0.35f, rh * 0.35f)
                )
            }

            ParticleShape.SAKURA_PETAL -> {
                // Organic notched Japanese sakura petal
                val r = sizePx * 0.72f
                val path = Path().apply {
                    moveTo(0f, r)
                    cubicTo(-r * 0.95f, r * 0.35f, -r * 0.85f, -r * 0.75f, -r * 0.18f, -r * 0.92f)
                    lineTo(0f, -r * 0.56f)
                    lineTo(r * 0.18f, -r * 0.92f)
                    cubicTo(r * 0.85f, -r * 0.75f, r * 0.95f, r * 0.35f, 0f, r)
                    close()
                }
                drawPath(path = path, color = color)
            }

            ParticleShape.STAR_SPARK -> {
                // Crisp 4-point golden star sparkle
                val outer = sizePx * 0.82f
                val inner = outer * 0.32f
                val path = Path().apply {
                    for (k in 0 until 8) {
                        val rad = (k * PI / 4.0)
                        val dist = if (k % 2 == 0) outer else inner
                        val px = (cos(rad) * dist).toFloat()
                        val py = (sin(rad) * dist).toFloat()
                        if (k == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(path = path, color = color)
            }

            ParticleShape.FLAME_DROP -> {
                // Teardrop Torii ember flame
                val r = sizePx * 0.7f
                val path = Path().apply {
                    moveTo(0f, -r * 1.15f)
                    cubicTo(r * 0.85f, -r * 0.25f, r * 0.82f, r * 0.82f, 0f, r * 0.88f)
                    cubicTo(-r * 0.82f, r * 0.82f, -r * 0.85f, -r * 0.25f, 0f, -r * 1.15f)
                    close()
                }
                drawPath(path = path, color = color)
            }

            ParticleShape.GOLD_CIRCLE -> {
                drawCircle(
                    color = color,
                    radius = sizePx * 0.45f,
                    center = Offset.Zero
                )
            }
        }
    }
}

private fun generateParticles(type: CelebrationType, seed: Long): List<CelebrationParticle> {
    val rng = Random(seed)
    val sakuraLight = Color(0xFFFFB7C5)
    val warmFlame = Color(0xFFFF7A2F)
    val brightGold = Color(0xFFFFD54F)

    val palette = when (type) {
        CelebrationType.STREAK_MAINTAINED -> listOf(
            ToriiOrange,
            KobanGold,
            brightGold,
            warmFlame,
            SakuraCoral,
            sakuraLight
        )

        CelebrationType.TRYOUT_VICTORY -> listOf(
            KobanGold,
            brightGold,
            ToriiOrange,
            MatchaGreen,
            SoraBlue,
            SakuraCoral
        )

        CelebrationType.QUEST_CLAIMED -> listOf(
            KobanGold,
            brightGold,
            MatchaGreen,
            ToriiOrange,
            sakuraLight
        )

        CelebrationType.QUIZ_SUCCESS,
        CelebrationType.SESSION_COMPLETE -> listOf(
            ToriiOrange,
            MatchaGreen,
            KobanGold,
            SoraBlue,
            SakuraCoral,
            sakuraLight,
            FujiIndigo
        )
    }

    val count = if (type == CelebrationType.STREAK_MAINTAINED || type == CelebrationType.TRYOUT_VICTORY) {
        72
    } else {
        64
    }

    return List(count) { idx ->
        val isStreak = type == CelebrationType.STREAK_MAINTAINED
        val emitter = idx % 3 // 0 = left cannon, 1 = right cannon, 2 = top sakura/sparkle shower

        val startX: Float
        val startY: Float
        val vx: Float
        val vy: Float
        val gravity: Float

        when {
            isStreak && emitter == 2 -> {
                // Burst directly around the top streak badge
                startX = 0.5f + rng.nextFloat() * 0.26f - 0.13f
                startY = 0.16f + rng.nextFloat() * 0.06f - 0.03f
                val angle = rng.nextFloat() * (2f * PI.toFloat())
                val speed = 0.35f + rng.nextFloat() * 0.75f
                vx = cos(angle) * speed
                vy = sin(angle) * speed - 0.22f
                gravity = 0.55f + rng.nextFloat() * 0.35f
            }

            emitter == 0 -> {
                // Bottom-left upward festive cannon
                startX = 0.08f + rng.nextFloat() * 0.14f
                startY = 0.82f + rng.nextFloat() * 0.12f
                vx = 0.25f + rng.nextFloat() * 0.65f
                vy = -(1.15f + rng.nextFloat() * 0.75f)
                gravity = 0.82f + rng.nextFloat() * 0.36f
            }

            emitter == 1 -> {
                // Bottom-right upward festive cannon
                startX = 0.78f + rng.nextFloat() * 0.14f
                startY = 0.82f + rng.nextFloat() * 0.12f
                vx = -(0.25f + rng.nextFloat() * 0.65f)
                vy = -(1.15f + rng.nextFloat() * 0.75f)
                gravity = 0.82f + rng.nextFloat() * 0.36f
            }

            else -> {
                // Gentle top canopy Sakura & Koban shower
                startX = 0.08f + rng.nextFloat() * 0.84f
                startY = -0.04f - rng.nextFloat() * 0.10f
                vx = (rng.nextFloat() - 0.5f) * 0.32f
                vy = 0.18f + rng.nextFloat() * 0.35f
                gravity = 0.28f + rng.nextFloat() * 0.24f
            }
        }

        val shape = when {
            isStreak -> when (idx % 5) {
                0, 1 -> ParticleShape.FLAME_DROP
                2 -> ParticleShape.STAR_SPARK
                3 -> ParticleShape.SAKURA_PETAL
                else -> ParticleShape.GOLD_CIRCLE
            }

            else -> when (idx % 5) {
                0, 1 -> ParticleShape.CONFETTI_RIBBON
                2 -> ParticleShape.SAKURA_PETAL
                3 -> ParticleShape.STAR_SPARK
                else -> ParticleShape.GOLD_CIRCLE
            }
        }

        CelebrationParticle(
            startXFraction = startX,
            startYFraction = startY,
            vxFraction = vx,
            vyFraction = vy,
            gravityFraction = gravity,
            drag = 1.35f + rng.nextFloat() * 0.85f,
            sizeDp = 7.5f + rng.nextFloat() * 7.5f,
            aspect = 1.15f + rng.nextFloat() * 0.75f,
            initialAngleDeg = rng.nextFloat() * 360f,
            spinSpeedDeg = (rng.nextFloat() - 0.5f) * 340f,
            swayAmplitudeDp = 6f + rng.nextFloat() * 14f,
            swayFrequency = 3.2f + rng.nextFloat() * 3.8f,
            swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
            delaySec = rng.nextFloat() * 0.28f,
            lifeSec = 1.85f + rng.nextFloat() * 0.95f,
            color = palette[rng.nextInt(palette.size)],
            shape = shape
        )
    }
}
