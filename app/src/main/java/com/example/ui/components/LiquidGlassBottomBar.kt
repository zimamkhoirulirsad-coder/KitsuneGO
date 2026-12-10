package com.example.ui.components

import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Recommended bottom content clearance so scrollable screens glide smoothly
 * behind the Liquid Glass capsule while keeping their last item fully accessible.
 */
val LiquidGlassBarContentClearance: Dp = 96.dp

@Immutable
data class GlassNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private fun isReducedMotionEnabled(context: Context): Boolean {
    return try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }
}

/**
 * Wraps the scrollable app content so the Liquid Glass navbar can sample
 * live, real-time pixels underneath the floating capsule via GPU GraphicsLayer.
 */
@Composable
fun LiquidGlassBackdropSource(
    backdropLayer: GraphicsLayer,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.drawWithContent {
            if (size.width >= 1f && size.height >= 1f) {
                backdropLayer.record {
                    this@drawWithContent.drawContent()
                }
                drawLayer(backdropLayer)
            } else {
                drawContent()
            }
        }
    ) {
        content()
    }
}

/**
 * Premium iOS 26 Apple Music / BitChord-inspired Liquid Glass floating bottom navigation bar.
 *
 * Features:
 * - True GPU backdrop blur (18dp) + saturation (1.5x) on API 31+ sampling live scrolling content,
 *   with a crisp translucent fallback on older Android versions.
 * - Independent spring-driven selection pill (dampingRatio = 0.72f, stiffness = 320f) with
 *   horizontal stretch and vertical squash during motion, centered on its own axis.
 * - Equal-width tabs, 28dp icons with 1.08x spring scale, 10sp labels, adaptive black/white contrast.
 * - Swipe-to-scrub tab switching, subtle haptics, active-tab tap to scroll-to-top, and reduced-motion support.
 */
@Composable
fun LiquidGlassFloatingBottomBar(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    backdropLayer: GraphicsLayer,
    onSelectTab: (Int) -> Unit,
    onReselectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    if (items.isEmpty()) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    val supportsRealtimeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurRadiusPx = with(density) { 18.dp.toPx() }

    val glassRenderEffect = remember(blurRadiusPx, supportsRealtimeBlur) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blur = RenderEffect.createBlurEffect(
                blurRadiusPx,
                blurRadiusPx,
                Shader.TileMode.CLAMP
            )
            val satMatrix = ColorMatrix().apply { setSaturation(1.5f) }
            val saturate = RenderEffect.createColorFilterEffect(
                ColorMatrixColorFilter(satMatrix)
            )
            RenderEffect.createChainEffect(saturate, blur).asComposeRenderEffect()
        } else {
            null
        }
    }

    // Real glass material tokens
    val glassFillColor = when {
        darkTheme && supportsRealtimeBlur -> Color(0x66121212)   // rgba(18, 18, 18, 0.40)
        !darkTheme && supportsRealtimeBlur -> Color(0x66FAFAFA)  // rgba(250, 250, 250, 0.40)
        darkTheme -> Color(0xDF121212)                           // API < 31 frosted fallback
        else -> Color(0xE8FAFAFA)                                // API < 31 frosted fallback
    }
    val glassOuterBorder = if (darkTheme) {
        Color.White.copy(alpha = 0.20f)
    } else {
        Color.White.copy(alpha = 0.62f)
    }
    val glassSubtleDarkRim = if (darkTheme) {
        Color.Black.copy(alpha = 0.25f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    // Adaptive black/white contrast based on glass luminance
    val isDarkGlass = glassFillColor.luminance() < 0.45f
    val activeContentColor by animateColorAsState(
        targetValue = if (isDarkGlass) Color.White else Color(0xFF0E1015),
        animationSpec = tween(durationMillis = 180),
        label = "glass_active_contrast"
    )
    val selectedPillFill = if (isDarkGlass) {
        Color.White.copy(alpha = 0.14f)  // rgba(255, 255, 255, 0.14)
    } else {
        Color.Black.copy(alpha = 0.08f)  // rgba(0, 0, 0, 0.08)
    }
    val selectedPillTopHighlight = if (isDarkGlass) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color.White.copy(alpha = 0.55f)
    }

    val liquidSpring = remember {
        spring<Float>(
            dampingRatio = 0.72f,
            stiffness = 320f
        )
    }

    // Geometry measurements in pixels (read in draw/graphicsLayer phase -> zero layout churn)
    var capsuleRootOffset by remember { mutableStateOf(Offset.Zero) }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val itemCount = items.size
    val tabWidthPx = if (itemCount > 0) trackWidthPx / itemCount.toFloat() else 0f

    val pillX = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragPreviewIndex by remember { mutableIntStateOf(selectedIndex) }
    var hasInitializedPill by remember { mutableStateOf(false) }
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestReducedMotion by rememberUpdatedState(reducedMotion)

    val targetX = if (tabWidthPx > 0f) selectedIndex * tabWidthPx else 0f

    // Sync pill to tab selection with spring physics (or instant snap on first measure / reduced motion)
    LaunchedEffect(selectedIndex, tabWidthPx, isDragging) {
        if (tabWidthPx <= 0f || isDragging) return@LaunchedEffect
        dragPreviewIndex = selectedIndex
        if (!hasInitializedPill || reducedMotion) {
            pillX.snapTo(targetX)
            hasInitializedPill = true
        } else {
            pillX.animateTo(targetValue = targetX, animationSpec = liquidSpring)
        }
    }

    val activeVisualIndex = if (isDragging) dragPreviewIndex else selectedIndex

    // Floating capsule outer positioning: 19dp horizontal margins, 6dp above bottom safe area
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 19.dp)
            .padding(bottom = 6.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val capsuleHeight = 62.dp
        val innerPadding = 4.dp

        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(capsuleHeight)
                .shadow(
                    elevation = 18.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.25f)
                )
                .onGloballyPositioned { coords ->
                    capsuleRootOffset = coords.positionInRoot()
                }
                .clip(CircleShape)
                .testTag("liquid_glass_bottom_bar")
        ) {
            // LAYER 1: Real-time blurred & saturated backdrop sampling content behind the capsule
            if (supportsRealtimeBlur && glassRenderEffect != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            renderEffect = glassRenderEffect
                            clip = true
                            shape = CircleShape
                        }
                        .drawBehind {
                            if (backdropLayer.size.width > 0 && backdropLayer.size.height > 0) {
                                translate(
                                    left = -capsuleRootOffset.x,
                                    top = -capsuleRootOffset.y
                                ) {
                                    drawLayer(backdropLayer)
                                }
                            }
                        }
                )
            }

            // LAYER 2: Translucent glass tint, subtle optical refraction sheen, 1dp border & inset highlights
            Canvas(modifier = Modifier.matchParentSize()) {
                val radius = size.height / 2f
                val corner = CornerRadius(radius, radius)

                // Base translucent glass fill
                drawRoundRect(
                    color = glassFillColor,
                    cornerRadius = corner
                )

                // Subtle restrained optical top-edge reflection (no metallic/neon glow)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (isDarkGlass) 0.11f else 0.28f),
                        0.32f to Color.White.copy(alpha = if (isDarkGlass) 0.02f else 0.06f),
                        1.0f to Color.Transparent
                    ),
                    cornerRadius = corner
                )

                val strokePx = 1.dp.toPx()
                val insetHalf = strokePx / 2f

                // Outer 1px translucent border
                drawRoundRect(
                    color = glassSubtleDarkRim,
                    topLeft = Offset(insetHalf, insetHalf),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(radius - insetHalf, radius - insetHalf),
                    style = Stroke(width = strokePx)
                )
                drawRoundRect(
                    color = glassOuterBorder,
                    topLeft = Offset(insetHalf, insetHalf),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(radius - insetHalf, radius - insetHalf),
                    style = Stroke(width = strokePx)
                )

                // Inset top highlight: inset 0 1px 0 rgba(255,255,255,0.35)
                // Inset bottom highlight: inset 0 -1px 0 rgba(255,255,255,0.08)
                val innerInset = strokePx * 1.5f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.35f),
                        0.18f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1.0f to Color.White.copy(alpha = 0.08f)
                    ),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                    cornerRadius = CornerRadius(radius - innerInset, radius - innerInset),
                    style = Stroke(width = strokePx)
                )
            }

            // LAYER 3: Inner track (4dp inner padding) containing independent liquid pill + equal-width tabs
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .onSizeChanged { size ->
                        trackWidthPx = size.width.toFloat()
                    }
                    .pointerInput(itemCount, tabWidthPx) {
                        if (itemCount <= 1 || tabWidthPx <= 0f) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val clamped = (offset.x - tabWidthPx / 2f)
                                    .coerceIn(0f, (itemCount - 1) * tabWidthPx)
                                scope.launch { pillX.snapTo(clamped) }
                                dragPreviewIndex = (offset.x / tabWidthPx)
                                    .toInt()
                                    .coerceIn(0, itemCount - 1)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val maxX = (itemCount - 1) * tabWidthPx
                                val nextX = (pillX.value + dragAmount).coerceIn(0f, maxX)
                                scope.launch { pillX.snapTo(nextX) }
                                val hoveredIndex = ((nextX + tabWidthPx / 2f) / tabWidthPx)
                                    .toInt()
                                    .coerceIn(0, itemCount - 1)
                                if (hoveredIndex != dragPreviewIndex) {
                                    dragPreviewIndex = hoveredIndex
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = {
                                val finalIndex = (pillX.value / tabWidthPx)
                                    .roundToInt()
                                    .coerceIn(0, itemCount - 1)
                                isDragging = false
                                if (finalIndex != latestSelectedIndex) {
                                    latestOnSelectTab(finalIndex)
                                } else {
                                    scope.launch {
                                        if (latestReducedMotion) {
                                            pillX.snapTo(finalIndex * tabWidthPx)
                                        } else {
                                            pillX.animateTo(finalIndex * tabWidthPx, liquidSpring)
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                scope.launch {
                                    if (latestReducedMotion) {
                                        pillX.snapTo(latestSelectedIndex * tabWidthPx)
                                    } else {
                                        pillX.animateTo(latestSelectedIndex * tabWidthPx, liquidSpring)
                                    }
                                }
                            }
                        )
                    }
            ) {
                // Independent selection pill behind active tab (GPU transform-only)
                if (tabWidthPx > 0f) {
                    val pillWidthDp = with(density) { tabWidthPx.toDp() }
                    Box(
                        modifier = Modifier
                            .width(pillWidthDp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                val currentX = pillX.value
                                val activeTargetX = if (isDragging) {
                                    dragPreviewIndex * tabWidthPx
                                } else {
                                    selectedIndex * tabWidthPx
                                }
                                val lag = if (reducedMotion || tabWidthPx <= 0f) {
                                    0f
                                } else {
                                    min(abs(activeTargetX - currentX) / tabWidthPx, 1f)
                                }
                                translationX = currentX
                                scaleX = 1f + lag * 0.16f
                                scaleY = 1f - lag * 0.16f * 0.5f
                                transformOrigin = TransformOrigin.Center
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.height / 2f
                            val corner = CornerRadius(r, r)
                            drawRoundRect(
                                color = selectedPillFill,
                                cornerRadius = corner
                            )
                            val strokePx = 1.dp.toPx()
                            val half = strokePx / 2f
                            // Subtle inset top highlight on the selection pill
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to selectedPillTopHighlight,
                                    0.35f to Color.Transparent,
                                    1.0f to Color.White.copy(alpha = if (isDarkGlass) 0.04f else 0.10f)
                                ),
                                topLeft = Offset(half, half),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                cornerRadius = CornerRadius(r - half, r - half),
                                style = Stroke(width = strokePx)
                            )
                        }
                    }
                }

                // Equal-width tab items row
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == activeVisualIndex
                        GlassTabButton(
                            item = item,
                            isSelected = isSelected,
                            activeColor = activeContentColor,
                            reducedMotion = reducedMotion,
                            onTap = {
                                if (index == selectedIndex) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onReselectTab(index)
                                } else {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(index)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassTabButton(
    item: GlassNavItem,
    isSelected: Boolean,
    activeColor: Color,
    reducedMotion: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1.0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.72f, stiffness = 320f)
        },
        label = "glass_icon_scale_${item.label}"
    )

    val itemAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1.0f else 0.65f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 160),
        label = "glass_item_alpha_${item.label}"
    )

    val latestOnTap by rememberUpdatedState(onTap)

    Column(
        modifier = modifier
            .clip(CircleShape)
            .semantics {
                role = Role.Tab
                selected = isSelected
                contentDescription = item.label
            }
            .pointerInput(item.testTag) {
                detectTapGestures(onTap = { latestOnTap() })
            }
            .testTag(item.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
            contentDescription = null,
            tint = activeColor,
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                    alpha = itemAlpha
                }
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp
            ),
            color = activeColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer {
                alpha = itemAlpha
            }
        )
    }
}
