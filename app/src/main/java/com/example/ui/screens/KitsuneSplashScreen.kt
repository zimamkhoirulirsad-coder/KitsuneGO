package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.KobanGold
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark
import com.example.ui.theme.ToriiOrangeSoft
import com.example.ui.theme.computeResponsiveMetrics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lightweight, GPU-accelerated animated splash screen for KitsuneGo.
 * Automatically transitions after ~1.35s, or immediately on tap.
 * Adapts cleanly across narrow phones, landscape phones, foldables, and tablets.
 */
@Composable
fun KitsuneSplashScreen(
    isReturningUser: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var hasFinished by remember { mutableStateOf(false) }
    val finishOnce: () -> Unit = remember(onFinished) {
        {
            if (!hasFinished) {
                hasFinished = true
                onFinished()
            }
        }
    }

    val emblemScale = remember { Animatable(0.74f) }
    val emblemAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(24f) }
    val progress = remember { Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "splash_glow_pulse")
    val glowScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    LaunchedEffect(Unit) {
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            emblemAlpha.animateTo(1f, animationSpec = tween(320))
        }
        launch {
            delay(140)
            launch { textAlpha.animateTo(1f, animationSpec = tween(320)) }
            launch {
                textOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
            )
        }
        delay(1350)
        finishOnce()
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryTint = ToriiOrange.copy(alpha = 0.14f)
    val indigoTint = FujiIndigo.copy(alpha = 0.10f)
    val interactionSource = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = finishOnce
            )
            .testTag("kitsune_splash_screen")
    ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val metrics = computeResponsiveMetrics(screenWidth, screenHeight)
        val useSideBySide = screenWidth >= 560.dp && screenHeight < 520.dp
        val artworkSize: Dp = when {
            useSideBySide -> (screenHeight * 0.56f).coerceIn(128.dp, 200.dp)
            metrics.isWide -> 216.dp
            screenWidth < 360.dp -> 148.dp
            else -> 184.dp
        }

        // Subtle atmospheric radial aura + geometric decorative rings (pure GPU Canvas)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.44f)
            val maxRadius = size.minDimension * 0.62f * glowScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryTint, Color.Transparent),
                    center = center,
                    radius = maxRadius
                ),
                radius = maxRadius,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(indigoTint, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.18f),
                    radius = size.minDimension * 0.42f
                ),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.85f, size.height * 0.18f)
            )
        }

        // Subtle decorative Japanese character stamps
        if (!useSideBySide) {
            Text(
                text = "あ",
                fontSize = 68.sp,
                fontWeight = FontWeight.Black,
                color = ToriiOrange.copy(alpha = 0.06f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 24.dp, top = 28.dp)
            )
            Text(
                text = "語",
                fontSize = 78.sp,
                fontWeight = FontWeight.Black,
                color = FujiIndigo.copy(alpha = 0.06f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 24.dp, bottom = 52.dp)
            )
        }

        val emblemSlot: @Composable () -> Unit = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.graphicsLayer {
                    scaleX = emblemScale.value
                    scaleY = emblemScale.value
                    alpha = emblemAlpha.value
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(artworkSize + 24.dp)
                        .graphicsLayer {
                            scaleX = glowScale
                            scaleY = glowScale
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    ToriiOrange.copy(alpha = 0.24f),
                                    KobanGold.copy(alpha = 0.08f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(32.dp),
                    shadowElevation = 10.dp,
                    border = BorderStroke(2.5.dp, ToriiOrange.copy(alpha = 0.55f)),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(artworkSize)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kitsune_splash_1796948249298),
                        contentDescription = "Maskot rubah KitsuneGo bersama kartu flashcard Jepang",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        val copySlot: @Composable (Alignment.Horizontal, TextAlign) -> Unit = { align, textAlign ->
            Column(
                horizontalAlignment = align,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                }
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ToriiOrangeSoft
                ) {
                    Text(
                        text = "SRS FLASHCARD • IRODORI & JLPT",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ToriiOrangeDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "KitsuneGo",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = if (screenWidth < 360.dp) 32.sp else 38.sp
                    ),
                    color = ToriiOrange,
                    textAlign = textAlign
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "Hafalan Kanji, Kotoba & Kana lebih cepat dengan jadwal pintar ala Anki",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = textAlign,
                    modifier = Modifier.widthIn(max = 320.dp)
                )

                Spacer(Modifier.height(20.dp))

                LinearProgressIndicator(
                    progress = { progress.value },
                    color = ToriiOrange,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .width(176.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = if (isReturningUser) "Menyiapkan deck hafalanmu..." else "Ketuk layar untuk langsung mulai",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = metrics.horizontalPadding, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (useSideBySide) {
                Row(
                    modifier = Modifier.widthIn(max = 760.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    emblemSlot()
                    copySlot(Alignment.Start, TextAlign.Start)
                }
            } else {
                Column(
                    modifier = Modifier.widthIn(max = 460.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    emblemSlot()
                    Spacer(Modifier.height(24.dp))
                    copySlot(Alignment.CenterHorizontally, TextAlign.Center)
                }
            }
        }

        // Bottom subtle stat strip
        if (!useSideBySide) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SplashPillDot("1.198 Kartu", ToriiOrange)
                SplashPillDot("25 Deck", MatchaGreen)
                SplashPillDot("SM-2 SRS", FujiIndigo)
            }
        }
    }
}

@Composable
private fun SplashPillDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
