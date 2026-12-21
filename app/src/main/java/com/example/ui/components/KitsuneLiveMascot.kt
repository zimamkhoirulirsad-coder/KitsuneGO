package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.data.ai.LiveKaiwaStatus
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// Original palette for Kitsune Sensei (elegant adult female kitsune in traditional kimono)
private val HairIvory = Color(0xFFFFF8EE)
private val HairCreamMid = Color(0xFFF3E2CC)
private val HairWarmShadow = Color(0xFFD9C1A7)
private val HairTipCoral = Color(0xFFE07A5F)
private val HairLine = Color(0xFF8B6C58)

private val SkinBase = Color(0xFFFFEADF)
private val SkinShadow = Color(0xFFF2CCB9)
private val SkinLine = Color(0xFFA97561)
private val BlushPink = Color(0xFFFF9B9B)

private val EarInnerPink = Color(0xFFF29C8E)
private val EarInnerDeep = Color(0xFFD87467)

private val IrisTop = Color(0xFF6B231B)
private val IrisMid = Color(0xFFD16036)
private val IrisGold = Color(0xFFFFC86B)
private val LashColor = Color(0xFF2B1C22)

private val KimonoNavy = Color(0xFF202A4F)
private val KimonoIndigoMid = Color(0xFF2E3B6B)
private val KimonoHighlight = Color(0xFF42528C)
private val KimonoCollarWhite = Color(0xFFFAF6F0)
private val KimonoCollarRed = Color(0xFFC9493E)
private val ObiGold = Color(0xFFD8A94E)
private val ObiGoldDark = Color(0xFF9F7128)
private val LipColor = Color(0xFFD96E6C)
private val MouthInside = Color(0xFF7D2E35)
private val MouthTongue = Color(0xFFE07E82)
private val SakuraAccent = Color(0xFFFFBAC0)

/**
 * Original Live2D-style adult elegant female kitsune mascot rendered purely in Compose Canvas.
 * Performance-conscious: infinite animations and blink loops run ONLY when [isSessionActive] is true.
 * Animated values are read inside the Canvas draw lambda to avoid excessive recomposition.
 */
@Composable
fun KitsuneLiveMascot(
    status: LiveKaiwaStatus,
    senseiLevel: Float,
    micLevel: Float,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val isSessionActive = status == LiveKaiwaStatus.CONNECTING ||
        status == LiveKaiwaStatus.LISTENING ||
        status == LiveKaiwaStatus.SENSEI_SPEAKING

    val smoothSenseiLevel = animateFloatAsState(
        targetValue = if (status == LiveKaiwaStatus.SENSEI_SPEAKING) senseiLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing),
        label = "mascot_sensei_level"
    )
    val smoothMicLevel = animateFloatAsState(
        targetValue = if (status == LiveKaiwaStatus.LISTENING && !isMuted) micLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
        label = "mascot_mic_level"
    )

    val breathPhase: State<Float>
    val tailPhase: State<Float>
    val mouthWavePhase: State<Float>
    val auraPhase: State<Float>

    if (isSessionActive) {
        val infinite = rememberInfiniteTransition(label = "kitsune_live_motion")
        breathPhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "kitsune_breath"
        )
        tailPhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "kitsune_tail"
        )
        mouthWavePhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "kitsune_mouth_wave"
        )
        auraPhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "kitsune_aura"
        )
    } else {
        breathPhase = remember { mutableFloatStateOf(0f) }
        tailPhase = remember { mutableFloatStateOf(0f) }
        mouthWavePhase = remember { mutableFloatStateOf(0f) }
        auraPhase = remember { mutableFloatStateOf(0f) }
    }

    // Natural periodic blink — only active while session is running
    val blinkState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isSessionActive, status) {
        if (!isSessionActive) {
            blinkState.floatValue = 0f
            return@LaunchedEffect
        }
        while (true) {
            val waitMs = when (status) {
                LiveKaiwaStatus.CONNECTING -> 2100L
                LiveKaiwaStatus.SENSEI_SPEAKING -> 2900L
                else -> 3400L
            }
            delay(waitMs)
            // Close eyelid
            val steps = 4
            for (i in 1..steps) {
                blinkState.floatValue = i / steps.toFloat()
                delay(22L)
            }
            delay(55L)
            // Open eyelid
            for (i in steps - 1 downTo 0) {
                blinkState.floatValue = i / steps.toFloat()
                delay(24L)
            }
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val unit = minOf(w, h)
            val cx = w * 0.5f
            val cy = h * 0.5f

            val breath = sin(breathPhase.value)
            val tailWave = sin(tailPhase.value)
            val earTwitch = sin(tailPhase.value * 1.5f) * if (status == LiveKaiwaStatus.LISTENING) 1.3f else 0.7f
            val aura = auraPhase.value
            val blink = blinkState.floatValue
            val voiceAmp = smoothSenseiLevel.value
            val userAmp = smoothMicLevel.value

            val headBobY = breath * unit * 0.010f
            val bodyScale = 1f + breath * 0.008f
            val headTiltDeg = when (status) {
                LiveKaiwaStatus.CONNECTING -> breath * 2.2f
                LiveKaiwaStatus.LISTENING -> 2.4f + breath * 1.2f
                LiveKaiwaStatus.SENSEI_SPEAKING -> breath * 1.8f
                LiveKaiwaStatus.ERROR -> -2.5f
                LiveKaiwaStatus.IDLE -> 0f
            }

            // Soft circular aura behind the mascot
            val auraColor = when (status) {
                LiveKaiwaStatus.LISTENING -> if (isMuted) Color(0xFF94A3B8) else Color(0xFF34D399)
                LiveKaiwaStatus.SENSEI_SPEAKING -> Color(0xFF7C83FD)
                LiveKaiwaStatus.CONNECTING -> Color(0xFFF5B74C)
                LiveKaiwaStatus.ERROR -> Color(0xFFEF6C6C)
                LiveKaiwaStatus.IDLE -> Color(0xFF8C92B8)
            }
            val auraRadius = unit * (0.43f + aura * 0.03f + voiceAmp * 0.035f + userAmp * 0.025f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = if (isSessionActive) 0.24f + aura * 0.08f else 0.12f),
                        auraColor.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy - unit * 0.02f),
                    radius = auraRadius
                ),
                radius = auraRadius,
                center = Offset(cx, cy - unit * 0.02f)
            )

            // Decorative subtle outer ring when connecting or speaking
            if (isSessionActive) {
                val ringRadius = unit * (0.40f + voiceAmp * 0.025f + userAmp * 0.02f)
                drawCircle(
                    color = auraColor.copy(alpha = 0.22f + aura * 0.18f),
                    radius = ringRadius,
                    center = Offset(cx, cy - unit * 0.01f),
                    style = Stroke(width = unit * 0.0045f)
                )
            }

            // Subtle floating sakura/kitsune spark dots when speaking
            if (status == LiveKaiwaStatus.SENSEI_SPEAKING || status == LiveKaiwaStatus.LISTENING) {
                val sparkCount = 4
                for (i in 0 until sparkCount) {
                    val angle = tailPhase.value * 0.5f + i * (PI.toFloat() / 2f)
                    val sr = unit * (0.37f + 0.02f * sin(angle * 2f))
                    val sx = cx + cos(angle) * sr
                    val sy = cy - unit * 0.04f + sin(angle) * sr * 0.72f
                    drawCircle(
                        color = if (i % 2 == 0) SakuraAccent.copy(alpha = 0.45f) else IrisGold.copy(alpha = 0.4f),
                        radius = unit * (0.006f + 0.003f * aura),
                        center = Offset(sx, sy)
                    )
                }
            }

            // 1. Fluffy Fox Tail (behind body, gently swaying)
            drawFoxTail(
                cx = cx,
                cy = cy,
                unit = unit,
                swayDeg = tailWave * (if (status == LiveKaiwaStatus.SENSEI_SPEAKING) 5.5f else 3.2f)
            )

            // 2. Back Long Flowing Hair
            withTransform({
                translate(left = 0f, top = headBobY * 0.65f)
                rotate(degrees = headTiltDeg * 0.35f, pivot = Offset(cx, cy + unit * 0.05f))
            }) {
                drawBackHair(cx = cx, cy = cy, unit = unit, sway = tailWave)
            }

            // 3. Elegant Kimono Bust / Shoulders (modest, traditional left-over-right collar)
            withTransform({
                scale(scaleX = bodyScale, scaleY = bodyScale, pivot = Offset(cx, cy + unit * 0.42f))
            }) {
                drawKimonoBust(cx = cx, cy = cy, unit = unit)
            }

            // 4. Neck, Fox Ears, Head, Hair Bangs, Face, Eyes, Mouth, Kanzashi
            withTransform({
                translate(left = 0f, top = headBobY)
                rotate(degrees = headTiltDeg, pivot = Offset(cx, cy + unit * 0.14f))
            }) {
                // Fox Ears (behind top hair strands)
                drawFoxEars(cx = cx, cy = cy, unit = unit, twitch = earTwitch, status = status)

                // Slender Neck & Soft Chin Shadow
                drawNeck(cx = cx, cy = cy, unit = unit)

                // Oval Adult Face
                drawFace(cx = cx, cy = cy, unit = unit)

                // Eyebrows, Eyes, Nose, Blush, Animated Mouth
                val effectiveMouthOpen = when (status) {
                    LiveKaiwaStatus.SENSEI_SPEAKING -> {
                        val waveFallback = 0.28f + 0.28f * abs(sin(mouthWavePhase.value))
                        maxOf(voiceAmp * 1.15f, waveFallback).coerceIn(0.08f, 1f)
                    }
                    else -> 0f
                }
                drawFacialFeatures(
                    cx = cx,
                    cy = cy,
                    unit = unit,
                    blink = blink,
                    mouthOpen = effectiveMouthOpen,
                    status = status,
                    isMuted = isMuted
                )

                // Side framing hair locks & soft elegant bangs
                drawFrontHairAndBangs(cx = cx, cy = cy, unit = unit, sway = tailWave)

                // Sakura & gold kanzashi hair ornament
                drawKanzashiOrnament(cx = cx, cy = cy, unit = unit)
            }
        }
    }
}

private fun DrawScope.drawFoxTail(
    cx: Float,
    cy: Float,
    unit: Float,
    swayDeg: Float
) {
    val pivot = Offset(cx + unit * 0.08f, cy + unit * 0.28f)
    rotate(degrees = swayDeg, pivot = pivot) {
        val tailPath = Path().apply {
            moveTo(cx + unit * 0.07f, cy + unit * 0.26f)
            cubicTo(
                cx + unit * 0.24f, cy + unit * 0.22f,
                cx + unit * 0.37f, cy + unit * 0.07f,
                cx + unit * 0.33f, cy - unit * 0.08f
            )
            cubicTo(
                cx + unit * 0.30f, cy - unit * 0.14f,
                cx + unit * 0.26f, cy - unit * 0.10f,
                cx + unit * 0.25f, cy - unit * 0.02f
            )
            cubicTo(
                cx + unit * 0.23f, cy + unit * 0.08f,
                cx + unit * 0.14f, cy + unit * 0.17f,
                cx + unit * 0.05f, cy + unit * 0.22f
            )
            close()
        }
        drawPath(
            path = tailPath,
            brush = Brush.linearGradient(
                colors = listOf(HairIvory, HairCreamMid, HairTipCoral),
                start = Offset(cx + unit * 0.10f, cy + unit * 0.24f),
                end = Offset(cx + unit * 0.34f, cy - unit * 0.10f)
            )
        )
        drawPath(
            path = tailPath,
            color = HairLine.copy(alpha = 0.45f),
            style = Stroke(width = unit * 0.0045f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Warm white fluffy highlight on the tail tip
        val tipPath = Path().apply {
            moveTo(cx + unit * 0.27f, cy + unit * 0.01f)
            cubicTo(
                cx + unit * 0.31f, cy - unit * 0.02f,
                cx + unit * 0.33f, cy - unit * 0.08f,
                cx + unit * 0.31f, cy - unit * 0.11f
            )
            cubicTo(
                cx + unit * 0.28f, cy - unit * 0.09f,
                cx + unit * 0.25f, cy - unit * 0.03f,
                cx + unit * 0.27f, cy + unit * 0.01f
            )
            close()
        }
        drawPath(
            path = tipPath,
            color = HairIvory.copy(alpha = 0.85f)
        )
    }
}

private fun DrawScope.drawBackHair(
    cx: Float,
    cy: Float,
    unit: Float,
    sway: Float
) {
    val sw = sway * unit * 0.008f
    val backHair = Path().apply {
        moveTo(cx - unit * 0.145f, cy - unit * 0.13f)
        cubicTo(
            cx - unit * 0.22f, cy - unit * 0.02f,
            cx - unit * 0.245f + sw, cy + unit * 0.16f,
            cx - unit * 0.19f + sw, cy + unit * 0.32f
        )
        quadraticTo(
            cx - unit * 0.10f, cy + unit * 0.37f,
            cx, cy + unit * 0.36f
        )
        quadraticTo(
            cx + unit * 0.10f, cy + unit * 0.37f,
            cx + unit * 0.19f + sw, cy + unit * 0.32f
        )
        cubicTo(
            cx + unit * 0.245f + sw, cy + unit * 0.16f,
            cx + unit * 0.22f, cy - unit * 0.02f,
            cx + unit * 0.145f, cy - unit * 0.13f
        )
        cubicTo(
            cx + unit * 0.10f, cy - unit * 0.25f,
            cx - unit * 0.10f, cy - unit * 0.25f,
            cx - unit * 0.145f, cy - unit * 0.13f
        )
        close()
    }
    drawPath(
        path = backHair,
        brush = Brush.verticalGradient(
            colors = listOf(HairIvory, HairCreamMid, HairWarmShadow, HairTipCoral.copy(alpha = 0.55f)),
            startY = cy - unit * 0.22f,
            endY = cy + unit * 0.37f
        )
    )
    drawPath(
        path = backHair,
        color = HairLine.copy(alpha = 0.42f),
        style = Stroke(width = unit * 0.0045f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawFoxEars(
    cx: Float,
    cy: Float,
    unit: Float,
    twitch: Float,
    status: LiveKaiwaStatus
) {
    val perkDeg = if (status == LiveKaiwaStatus.LISTENING) -3f else 0f
    // Left Ear
    drawSingleFoxEar(
        cx = cx,
        cy = cy,
        unit = unit,
        isLeft = true,
        rotateDeg = -14f + perkDeg + twitch * 1.6f
    )
    // Right Ear
    drawSingleFoxEar(
        cx = cx,
        cy = cy,
        unit = unit,
        isLeft = false,
        rotateDeg = 14f - perkDeg - twitch * 1.2f
    )
}

private fun DrawScope.drawSingleFoxEar(
    cx: Float,
    cy: Float,
    unit: Float,
    isLeft: Boolean,
    rotateDeg: Float
) {
    val sign = if (isLeft) -1f else 1f
    val pivot = Offset(cx + sign * unit * 0.095f, cy - unit * 0.185f)
    rotate(degrees = rotateDeg, pivot = pivot) {
        val outer = Path().apply {
            moveTo(cx + sign * unit * 0.045f, cy - unit * 0.195f)
            cubicTo(
                cx + sign * unit * 0.065f, cy - unit * 0.295f,
                cx + sign * unit * 0.125f, cy - unit * 0.345f,
                cx + sign * unit * 0.145f, cy - unit * 0.352f
            )
            cubicTo(
                cx + sign * unit * 0.175f, cy - unit * 0.275f,
                cx + sign * unit * 0.170f, cy - unit * 0.195f,
                cx + sign * unit * 0.140f, cy - unit * 0.155f
            )
            close()
        }
        drawPath(
            path = outer,
            brush = Brush.verticalGradient(
                colors = listOf(HairTipCoral.copy(alpha = 0.85f), HairIvory, HairCreamMid),
                startY = cy - unit * 0.355f,
                endY = cy - unit * 0.155f
            )
        )
        drawPath(
            path = outer,
            color = HairLine.copy(alpha = 0.55f),
            style = Stroke(width = unit * 0.0045f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Inner soft coral ear
        val inner = Path().apply {
            moveTo(cx + sign * unit * 0.072f, cy - unit * 0.192f)
            cubicTo(
                cx + sign * unit * 0.088f, cy - unit * 0.268f,
                cx + sign * unit * 0.122f, cy - unit * 0.305f,
                cx + sign * unit * 0.132f, cy - unit * 0.312f
            )
            cubicTo(
                cx + sign * unit * 0.148f, cy - unit * 0.255f,
                cx + sign * unit * 0.146f, cy - unit * 0.198f,
                cx + sign * unit * 0.124f, cy - unit * 0.168f
            )
            close()
        }
        drawPath(
            path = inner,
            brush = Brush.verticalGradient(
                colors = listOf(EarInnerDeep, EarInnerPink),
                startY = cy - unit * 0.315f,
                endY = cy - unit * 0.168f
            )
        )

        // Soft white fluff tufts inside lower ear
        val tuft = Path().apply {
            moveTo(cx + sign * unit * 0.072f, cy - unit * 0.185f)
            quadraticTo(cx + sign * unit * 0.105f, cy - unit * 0.215f, cx + sign * unit * 0.095f, cy - unit * 0.172f)
            quadraticTo(cx + sign * unit * 0.118f, cy - unit * 0.198f, cx + sign * unit * 0.125f, cy - unit * 0.165f)
            close()
        }
        drawPath(path = tuft, color = HairIvory.copy(alpha = 0.92f))
    }
}

private fun DrawScope.drawKimonoBust(
    cx: Float,
    cy: Float,
    unit: Float
) {
    val bodyPath = Path().apply {
        moveTo(cx - unit * 0.068f, cy + unit * 0.125f)
        cubicTo(
            cx - unit * 0.17f, cy + unit * 0.155f,
            cx - unit * 0.25f, cy + unit * 0.225f,
            cx - unit * 0.275f, cy + unit * 0.39f
        )
        quadraticTo(
            cx, cy + unit * 0.44f,
            cx + unit * 0.275f, cy + unit * 0.39f
        )
        cubicTo(
            cx + unit * 0.25f, cy + unit * 0.225f,
            cx + unit * 0.17f, cy + unit * 0.155f,
            cx + unit * 0.068f, cy + unit * 0.125f
        )
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(KimonoHighlight, KimonoIndigoMid, KimonoNavy),
            startY = cy + unit * 0.12f,
            endY = cy + unit * 0.42f
        )
    )
    drawPath(
        path = bodyPath,
        color = Color(0xFF141B36).copy(alpha = 0.65f),
        style = Stroke(width = unit * 0.005f, join = StrokeJoin.Round)
    )

    // Subtle delicate kimono floral/cloud fold highlights on sleeves
    val leftFold = Path().apply {
        moveTo(cx - unit * 0.175f, cy + unit * 0.19f)
        quadraticTo(cx - unit * 0.195f, cy + unit * 0.28f, cx - unit * 0.21f, cy + unit * 0.39f)
    }
    val rightFold = Path().apply {
        moveTo(cx + unit * 0.175f, cy + unit * 0.19f)
        quadraticTo(cx + unit * 0.195f, cy + unit * 0.28f, cx + unit * 0.21f, cy + unit * 0.39f)
    }
    drawPath(leftFold, color = Color(0xFF141B36).copy(alpha = 0.45f), style = Stroke(unit * 0.0045f, cap = StrokeCap.Round))
    drawPath(rightFold, color = Color(0xFF141B36).copy(alpha = 0.45f), style = Stroke(unit * 0.0045f, cap = StrokeCap.Round))

    // Gold decorative dot accents on kimono shoulders
    drawCircle(ObiGold.copy(alpha = 0.45f), radius = unit * 0.009f, center = Offset(cx - unit * 0.155f, cy + unit * 0.25f))
    drawCircle(ObiGold.copy(alpha = 0.35f), radius = unit * 0.006f, center = Offset(cx - unit * 0.18f, cy + unit * 0.285f))
    drawCircle(ObiGold.copy(alpha = 0.45f), radius = unit * 0.009f, center = Offset(cx + unit * 0.155f, cy + unit * 0.25f))
    drawCircle(ObiGold.copy(alpha = 0.35f), radius = unit * 0.006f, center = Offset(cx + unit * 0.18f, cy + unit * 0.285f))

    // Inner white juban collar (modest high wrap)
    val innerCollarLeft = Path().apply {
        moveTo(cx - unit * 0.056f, cy + unit * 0.122f)
        lineTo(cx + unit * 0.012f, cy + unit * 0.235f)
        lineTo(cx - unit * 0.018f, cy + unit * 0.246f)
        lineTo(cx - unit * 0.075f, cy + unit * 0.132f)
        close()
    }
    val innerCollarRight = Path().apply {
        moveTo(cx + unit * 0.056f, cy + unit * 0.122f)
        lineTo(cx - unit * 0.012f, cy + unit * 0.235f)
        lineTo(cx + unit * 0.018f, cy + unit * 0.246f)
        lineTo(cx + unit * 0.075f, cy + unit * 0.132f)
        close()
    }
    // Traditional left-over-right (right side under, left side over)
    drawPath(innerCollarRight, color = KimonoCollarWhite)
    drawPath(innerCollarRight, color = HairLine.copy(alpha = 0.28f), style = Stroke(unit * 0.003f))
    drawPath(innerCollarLeft, color = KimonoCollarWhite)
    drawPath(innerCollarLeft, color = HairLine.copy(alpha = 0.28f), style = Stroke(unit * 0.003f))

    // Coral-red trim eri over collar
    val redTrimRight = Path().apply {
        moveTo(cx + unit * 0.076f, cy + unit * 0.131f)
        lineTo(cx + unit * 0.018f, cy + unit * 0.246f)
        lineTo(cx + unit * 0.036f, cy + unit * 0.258f)
        lineTo(cx + unit * 0.098f, cy + unit * 0.142f)
        close()
    }
    val redTrimLeft = Path().apply {
        moveTo(cx - unit * 0.076f, cy + unit * 0.131f)
        lineTo(cx + unit * 0.014f, cy + unit * 0.275f)
        lineTo(cx - unit * 0.010f, cy + unit * 0.286f)
        lineTo(cx - unit * 0.100f, cy + unit * 0.142f)
        close()
    }
    drawPath(redTrimRight, color = KimonoCollarRed)
    drawPath(redTrimLeft, color = KimonoCollarRed)

    // Gold Obi sash band across the lower torso
    val obiTop = cy + unit * 0.305f
    val obiHeight = unit * 0.095f
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(ObiGoldDark, ObiGold, Color(0xFFF0CB7B), ObiGold, ObiGoldDark),
            startX = cx - unit * 0.20f,
            endX = cx + unit * 0.20f
        ),
        topLeft = Offset(cx - unit * 0.205f, obiTop),
        size = Size(unit * 0.41f, obiHeight),
        cornerRadius = CornerRadius(unit * 0.018f, unit * 0.018f)
    )
    // Obijime thin coral cord + small gold clasp
    drawLine(
        color = KimonoCollarRed,
        start = Offset(cx - unit * 0.20f, obiTop + obiHeight * 0.48f),
        end = Offset(cx + unit * 0.20f, obiTop + obiHeight * 0.48f),
        strokeWidth = unit * 0.012f
    )
    drawCircle(
        color = HairIvory,
        radius = unit * 0.018f,
        center = Offset(cx, obiTop + obiHeight * 0.48f)
    )
    drawCircle(
        color = ObiGoldDark,
        radius = unit * 0.018f,
        center = Offset(cx, obiTop + obiHeight * 0.48f),
        style = Stroke(width = unit * 0.004f)
    )
}

private fun DrawScope.drawNeck(
    cx: Float,
    cy: Float,
    unit: Float
) {
    val neckPath = Path().apply {
        moveTo(cx - unit * 0.042f, cy + unit * 0.072f)
        lineTo(cx + unit * 0.042f, cy + unit * 0.072f)
        lineTo(cx + unit * 0.056f, cy + unit * 0.145f)
        quadraticTo(cx, cy + unit * 0.185f, cx - unit * 0.056f, cy + unit * 0.145f)
        close()
    }
    drawPath(neckPath, color = SkinBase)
    // Soft chin shadow
    val shadow = Path().apply {
        moveTo(cx - unit * 0.042f, cy + unit * 0.072f)
        lineTo(cx + unit * 0.042f, cy + unit * 0.072f)
        lineTo(cx + unit * 0.044f, cy + unit * 0.115f)
        quadraticTo(cx, cy + unit * 0.135f, cx - unit * 0.044f, cy + unit * 0.115f)
        close()
    }
    drawPath(shadow, color = SkinShadow.copy(alpha = 0.7f))
}

private fun DrawScope.drawFace(
    cx: Float,
    cy: Float,
    unit: Float
) {
    val facePath = Path().apply {
        moveTo(cx - unit * 0.128f, cy - unit * 0.068f)
        cubicTo(
            cx - unit * 0.130f, cy + unit * 0.015f,
            cx - unit * 0.095f, cy + unit * 0.078f,
            cx - unit * 0.025f, cy + unit * 0.104f
        )
        quadraticTo(cx, cy + unit * 0.114f, cx + unit * 0.025f, cy + unit * 0.104f)
        cubicTo(
            cx + unit * 0.095f, cy + unit * 0.078f,
            cx + unit * 0.130f, cy + unit * 0.015f,
            cx + unit * 0.128f, cy - unit * 0.068f
        )
        cubicTo(
            cx + unit * 0.124f, cy - unit * 0.175f,
            cx - unit * 0.124f, cy - unit * 0.175f,
            cx - unit * 0.128f, cy - unit * 0.068f
        )
        close()
    }
    drawPath(
        path = facePath,
        brush = Brush.verticalGradient(
            colors = listOf(SkinBase, SkinBase, SkinShadow.copy(alpha = 0.45f)),
            startY = cy - unit * 0.16f,
            endY = cy + unit * 0.12f
        )
    )
    drawPath(
        path = facePath,
        color = SkinLine.copy(alpha = 0.42f),
        style = Stroke(width = unit * 0.0042f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawFacialFeatures(
    cx: Float,
    cy: Float,
    unit: Float,
    blink: Float,
    mouthOpen: Float,
    status: LiveKaiwaStatus,
    isMuted: Boolean
) {
    // Soft cheek blush
    val blushAlpha = when (status) {
        LiveKaiwaStatus.SENSEI_SPEAKING -> 0.30f
        LiveKaiwaStatus.LISTENING -> 0.25f
        else -> 0.18f
    }
    drawOval(
        color = BlushPink.copy(alpha = blushAlpha),
        topLeft = Offset(cx - unit * 0.095f, cy + unit * 0.005f),
        size = Size(unit * 0.044f, unit * 0.022f)
    )
    drawOval(
        color = BlushPink.copy(alpha = blushAlpha),
        topLeft = Offset(cx + unit * 0.051f, cy + unit * 0.005f),
        size = Size(unit * 0.044f, unit * 0.022f)
    )

    // Eyebrows (expressive per status)
    val browLift = when (status) {
        LiveKaiwaStatus.SENSEI_SPEAKING -> -unit * 0.005f
        LiveKaiwaStatus.LISTENING -> -unit * 0.002f
        LiveKaiwaStatus.ERROR -> unit * 0.004f
        else -> 0f
    }
    val leftBrow = Path().apply {
        moveTo(cx - unit * 0.092f, cy - unit * 0.072f + browLift)
        quadraticTo(cx - unit * 0.062f, cy - unit * 0.084f + browLift, cx - unit * 0.030f, cy - unit * 0.071f + browLift)
    }
    val rightBrow = Path().apply {
        moveTo(cx + unit * 0.092f, cy - unit * 0.072f + browLift)
        quadraticTo(cx + unit * 0.062f, cy - unit * 0.084f + browLift, cx + unit * 0.030f, cy - unit * 0.071f + browLift)
    }
    drawPath(leftBrow, color = HairLine.copy(alpha = 0.8f), style = Stroke(unit * 0.0045f, cap = StrokeCap.Round))
    drawPath(rightBrow, color = HairLine.copy(alpha = 0.8f), style = Stroke(unit * 0.0045f, cap = StrokeCap.Round))

    // Eyes (with natural blink + serene connecting look)
    val eyeOpenFactor = when {
        status == LiveKaiwaStatus.CONNECTING -> (1f - blink).coerceAtMost(0.72f)
        else -> (1f - blink).coerceIn(0f, 1f)
    }
    drawKitsuneEye(cx - unit * 0.058f, cy - unit * 0.026f, unit, isLeft = true, openFactor = eyeOpenFactor, isSpeaking = status == LiveKaiwaStatus.SENSEI_SPEAKING)
    drawKitsuneEye(cx + unit * 0.058f, cy - unit * 0.026f, unit, isLeft = false, openFactor = eyeOpenFactor, isSpeaking = status == LiveKaiwaStatus.SENSEI_SPEAKING)

    // Delicate small nose shadow
    drawLine(
        color = SkinLine.copy(alpha = 0.45f),
        start = Offset(cx, cy + unit * 0.012f),
        end = Offset(cx - unit * 0.004f, cy + unit * 0.025f),
        strokeWidth = unit * 0.0032f,
        cap = StrokeCap.Round
    )

    // Animated Mouth
    val mouthY = cy + unit * 0.060f
    if (mouthOpen > 0.07f) {
        val mw = unit * (0.024f + mouthOpen * 0.014f)
        val mh = unit * (0.010f + mouthOpen * 0.024f)
        val mouthPath = Path().apply {
            moveTo(cx - mw, mouthY - mh * 0.25f)
            quadraticTo(cx, mouthY - mh * 0.52f, cx + mw, mouthY - mh * 0.25f)
            quadraticTo(cx + mw * 0.72f, mouthY + mh * 0.85f, cx, mouthY + mh * 0.90f)
            quadraticTo(cx - mw * 0.72f, mouthY + mh * 0.85f, cx - mw, mouthY - mh * 0.25f)
            close()
        }
        drawPath(mouthPath, color = MouthInside)
        // Soft tongue highlight
        drawOval(
            color = MouthTongue.copy(alpha = 0.85f),
            topLeft = Offset(cx - mw * 0.52f, mouthY + mh * 0.16f),
            size = Size(mw * 1.04f, mh * 0.58f)
        )
        // Crisp upper lip curve
        val upperLip = Path().apply {
            moveTo(cx - mw * 1.05f, mouthY - mh * 0.22f)
            quadraticTo(cx, mouthY - mh * 0.55f, cx + mw * 1.05f, mouthY - mh * 0.22f)
        }
        drawPath(upperLip, color = LipColor, style = Stroke(unit * 0.0045f, cap = StrokeCap.Round))
    } else {
        // Closed expressive smile
        val smileDrop = when {
            status == LiveKaiwaStatus.ERROR -> -unit * 0.006f
            status == LiveKaiwaStatus.LISTENING && !isMuted -> unit * 0.012f
            else -> unit * 0.009f
        }
        val smileWidth = unit * 0.024f
        val smilePath = Path().apply {
            moveTo(cx - smileWidth, mouthY)
            quadraticTo(cx, mouthY + smileDrop, cx + smileWidth, mouthY)
        }
        drawPath(
            path = smilePath,
            color = LipColor,
            style = Stroke(width = unit * 0.005f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawKitsuneEye(
    ex: Float,
    ey: Float,
    unit: Float,
    isLeft: Boolean,
    openFactor: Float,
    isSpeaking: Boolean
) {
    val sign = if (isLeft) -1f else 1f
    val eyeW = unit * 0.056f
    val eyeH = unit * 0.044f

    if (openFactor < 0.16f) {
        // Graceful closed / blinking eyelash arc
        val closed = Path().apply {
            moveTo(ex - eyeW * 0.52f, ey + eyeH * 0.06f)
            quadraticTo(ex, ey + eyeH * 0.24f, ex + eyeW * 0.52f, ey + eyeH * 0.06f)
        }
        drawPath(
            path = closed,
            color = LashColor,
            style = Stroke(width = unit * 0.007f, cap = StrokeCap.Round)
        )
        return
    }

    val scaledH = eyeH * openFactor
    // Sclera (white)
    drawOval(
        color = Color(0xFFFFFBF8),
        topLeft = Offset(ex - eyeW * 0.48f, ey - scaledH * 0.48f),
        size = Size(eyeW * 0.96f, scaledH * 0.94f)
    )

    // Amber-ruby kitsune iris
    val irisW = unit * 0.036f
    val irisH = (unit * 0.038f).coerceAtMost(scaledH * 0.92f)
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(IrisTop, IrisMid, IrisGold),
            startY = ey - irisH * 0.5f,
            endY = ey + irisH * 0.5f
        ),
        topLeft = Offset(ex - irisW * 0.5f, ey - irisH * 0.48f),
        size = Size(irisW, irisH)
    )

    // Dark pupil
    drawOval(
        color = Color(0xFF281016),
        topLeft = Offset(ex - irisW * 0.22f, ey - irisH * 0.22f),
        size = Size(irisW * 0.44f, irisH * 0.46f)
    )

    // Catchlight highlights
    drawCircle(
        color = Color.White,
        radius = unit * (if (isSpeaking) 0.0075f else 0.0062f),
        center = Offset(ex - sign * irisW * 0.16f, ey - irisH * 0.20f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = unit * 0.0032f,
        center = Offset(ex + sign * irisW * 0.20f, ey + irisH * 0.18f)
    )

    // Upper winged eyelash (refined adult look)
    val lash = Path().apply {
        moveTo(ex - sign * eyeW * 0.48f, ey + scaledH * 0.05f)
        quadraticTo(ex, ey - scaledH * 0.56f, ex + sign * eyeW * 0.56f, ey - scaledH * 0.14f)
    }
    drawPath(
        path = lash,
        color = LashColor,
        style = Stroke(width = unit * 0.0085f, cap = StrokeCap.Round)
    )
    // Vermilion kitsune eye-corner accent
    drawLine(
        color = KimonoCollarRed.copy(alpha = 0.72f),
        start = Offset(ex + sign * eyeW * 0.42f, ey - scaledH * 0.10f),
        end = Offset(ex + sign * eyeW * 0.62f, ey - scaledH * 0.22f),
        strokeWidth = unit * 0.0045f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawFrontHairAndBangs(
    cx: Float,
    cy: Float,
    unit: Float,
    sway: Float
) {
    val sw = sway * unit * 0.004f
    // Top crown & flowing bangs
    val bangs = Path().apply {
        moveTo(cx - unit * 0.142f, cy - unit * 0.048f)
        cubicTo(
            cx - unit * 0.155f, cy - unit * 0.21f,
            cx + unit * 0.155f, cy - unit * 0.21f,
            cx + unit * 0.142f, cy - unit * 0.048f
        )
        // Soft curved bangs tips
        quadraticTo(cx + unit * 0.105f, cy - unit * 0.095f, cx + unit * 0.068f, cy - unit * 0.042f)
        quadraticTo(cx + unit * 0.048f, cy - unit * 0.095f, cx + unit * 0.015f, cy - unit * 0.036f)
        quadraticTo(cx - unit * 0.008f, cy - unit * 0.092f, cx - unit * 0.042f, cy - unit * 0.038f)
        quadraticTo(cx - unit * 0.068f, cy - unit * 0.096f, cx - unit * 0.102f, cy - unit * 0.044f)
        quadraticTo(cx - unit * 0.125f, cy - unit * 0.076f, cx - unit * 0.142f, cy - unit * 0.048f)
        close()
    }
    drawPath(
        path = bangs,
        brush = Brush.verticalGradient(
            colors = listOf(HairIvory, HairIvory, HairCreamMid),
            startY = cy - unit * 0.21f,
            endY = cy - unit * 0.035f
        )
    )
    drawPath(
        path = bangs,
        color = HairLine.copy(alpha = 0.44f),
        style = Stroke(width = unit * 0.004f, join = StrokeJoin.Round)
    )

    // Left graceful cheek-framing hair lock
    val leftLock = Path().apply {
        moveTo(cx - unit * 0.128f, cy - unit * 0.095f)
        cubicTo(
            cx - unit * 0.165f, cy + unit * 0.015f,
            cx - unit * 0.160f + sw, cy + unit * 0.145f,
            cx - unit * 0.108f + sw, cy + unit * 0.228f
        )
        cubicTo(
            cx - unit * 0.122f + sw, cy + unit * 0.140f,
            cx - unit * 0.125f, cy + unit * 0.025f,
            cx - unit * 0.104f, cy - unit * 0.065f
        )
        close()
    }
    // Right graceful cheek-framing hair lock
    val rightLock = Path().apply {
        moveTo(cx + unit * 0.128f, cy - unit * 0.095f)
        cubicTo(
            cx + unit * 0.165f, cy + unit * 0.015f,
            cx + unit * 0.160f + sw, cy + unit * 0.145f,
            cx + unit * 0.108f + sw, cy + unit * 0.228f
        )
        cubicTo(
            cx + unit * 0.122f + sw, cy + unit * 0.140f,
            cx + unit * 0.125f, cy + unit * 0.025f,
            cx + unit * 0.104f, cy - unit * 0.065f
        )
        close()
    }
    val lockBrush = Brush.verticalGradient(
        colors = listOf(HairIvory, HairCreamMid, HairTipCoral.copy(alpha = 0.72f)),
        startY = cy - unit * 0.095f,
        endY = cy + unit * 0.23f
    )
    drawPath(leftLock, brush = lockBrush)
    drawPath(leftLock, color = HairLine.copy(alpha = 0.42f), style = Stroke(unit * 0.0038f, join = StrokeJoin.Round))
    drawPath(rightLock, brush = lockBrush)
    drawPath(rightLock, color = HairLine.copy(alpha = 0.42f), style = Stroke(unit * 0.0038f, join = StrokeJoin.Round))

    // Subtle soft glossy hair halo highlight
    val gloss = Path().apply {
        moveTo(cx - unit * 0.088f, cy - unit * 0.132f)
        quadraticTo(cx, cy - unit * 0.165f, cx + unit * 0.088f, cy - unit * 0.132f)
    }
    drawPath(gloss, color = Color.White.copy(alpha = 0.7f), style = Stroke(unit * 0.010f, cap = StrokeCap.Round))
}

private fun DrawScope.drawKanzashiOrnament(
    cx: Float,
    cy: Float,
    unit: Float
) {
    val ox = cx - unit * 0.118f
    val oy = cy - unit * 0.125f
    // Subtle trailing coral ribbon
    val ribbon = Path().apply {
        moveTo(ox, oy)
        quadraticTo(ox - unit * 0.032f, oy + unit * 0.045f, ox - unit * 0.026f, oy + unit * 0.095f)
    }
    drawPath(ribbon, color = KimonoCollarRed, style = Stroke(unit * 0.008f, cap = StrokeCap.Round))

    // 5-petal sakura blossom
    val petalR = unit * 0.018f
    for (i in 0 until 5) {
        val angle = (i * 72f - 90f) * (PI.toFloat() / 180f)
        val px = ox + cos(angle) * petalR
        val py = oy + sin(angle) * petalR
        drawCircle(
            color = SakuraAccent,
            radius = unit * 0.013f,
            center = Offset(px, py)
        )
    }
    drawCircle(color = ObiGold, radius = unit * 0.008f, center = Offset(ox, oy))
}
