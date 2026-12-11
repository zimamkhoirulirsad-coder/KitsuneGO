package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.backdrop.backdrops.LayerBackdrop
import com.example.ui.components.backdrop.backdrops.layerBackdrop
import com.example.ui.components.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt

/**
 * Recommended bottom content clearance so scrollable screens glide smoothly
 * behind the Liquid Glass capsule while keeping their last item fully accessible.
 */
val LiquidGlassBarContentClearance: Dp = 96.dp

/**
 * Active bottom clearance provided by the adaptive app shell:
 * 96.dp when floating Liquid Glass bottom bar is visible, 12.dp when side NavigationRail is used.
 */
val LocalBottomBarClearance = androidx.compose.runtime.compositionLocalOf { LiquidGlassBarContentClearance }

private val PILL_INSET = 4.dp
private val NAV_BAR_GUTTER = 19.dp
private val NAV_BAR_LIFT = 6.dp
private val GESTURE_BAR_FLOOR = 15.dp
private val TAB_VERTICAL_PADDING = 6.5.dp
private val TAB_ICON_LABEL_GAP = 1.dp
private val TAB_ICON_SIZE = 28.dp

internal val floatingBarInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars.union(WindowInsets(bottom = GESTURE_BAR_FLOOR))

@Immutable
data class GlassNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

internal fun isReducedMotionEnabled(context: Context): Boolean {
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
 * Wraps the scrollable app content so every [liquidGlass] surface can sample
 * live, real-time pixels underneath via [LayerBackdrop].
 */
@Composable
fun LiquidGlassBackdropSource(
    backdrop: LayerBackdrop,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = if (enabled) modifier.layerBackdrop(backdrop) else modifier
    ) {
        content()
    }
}

/**
 * BitChord-parity Liquid Glass floating bottom navigation bar powered by Kyant0/backdrop.
 *
 * Features:
 * - Real-time GPU backdrop sampling (0.33x resolution scale), 1.5x saturation,
 *   8dp blur, 24dp/24dp AGSL lens refraction with chromatic aberration & depth effect,
 *   directional specular rim highlight, and soft drop shadow.
 * - Travelling [GlassSelectionPill] that lifts off the bar on tap or horizontal drag,
 *   refracts the navbar's own exported glass surface + tab glyphs + page, and settles
 *   back into a crisp flat indicator on arrival.
 * - Exact BitChord geometry (19dp side gutter, 6dp lift, 4dp inner inset, 28dp icons,
 *   10sp labels, 6.5dp vertical tab padding).
 */
@Composable
fun LiquidGlassFloatingBottomBar(
    items: List<GlassNavItem>,
    selectedIndex: Int,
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
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    val realtimeGlass = remember(context, reducedMotion) {
        !reducedMotion && shouldUseRealtimeGlass(context)
    }
    val lensEnabled = realtimeGlass && isLensSupported()

    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val barGlass = rememberLayerBackdrop()
    val tabRowBackdrop = rememberLayerBackdrop()

    val contentColor = glassContentColor()
    val indicatorColor = glassIndicatorColor()

    val pill = remember(scope, reducedMotion) {
        GlassPillMotion(
            initialIndex = selectedIndex,
            scope = scope,
            reducedMotion = reducedMotion
        )
    }

    LaunchedEffect(selectedIndex) {
        if (!pill.isDragging) {
            pill.animateTo(selectedIndex)
        }
    }

    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    val itemCount = items.size
    val tabWidthPx = if (rowSize.width > 0 && itemCount > 0) {
        rowSize.width.toFloat() / itemCount.toFloat()
    } else 0f

    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestTabWidthPx by rememberUpdatedState(tabWidthPx)
    val latestIsRtl by rememberUpdatedState(isRtl)

    val restSize = remember(tabWidthPx, rowSize.height) {
        Size(tabWidthPx, rowSize.height.toFloat())
    }
    val liftExtraPx = with(density) { 8.dp.toPx() }
    val liftedSize = remember(restSize, liftExtraPx) {
        Size(
            width = (restSize.width + liftExtraPx).coerceAtLeast(1f),
            height = (restSize.height + liftExtraPx * 0.75f).coerceAtLeast(1f)
        )
    }

    fun pillCenterInRow(pos: Float): Offset {
        val visualPos = if (isRtl) (itemCount - 1 - pos) else pos
        val cx = (visualPos + 0.5f) * tabWidthPx
        val cy = rowSize.height / 2f
        return Offset(cx, cy)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .liquidGlass(
                    shape = pillShape,
                    exportedBackdrop = barGlass,
                    reducedMotion = reducedMotion
                )
                .border(LiquidGlassTokens.EdgeWidth, LiquidGlassTokens.EdgeColor, pillShape)
                .padding(PILL_INSET)
                .testTag("liquid_glass_bottom_bar")
        ) {
            // Resting flat indicator behind the tab row
            if (tabWidthPx > 0f && rowSize.height > 0 && (pill.isFlat || !lensEnabled)) {
                FlatSelectionPill(
                    color = indicatorColor,
                    modifier = Modifier
                        .matchParentSize()
                        .pillPlacement(
                            center = { pillCenterInRow(pill.position) },
                            size = {
                                if (reducedMotion || lensEnabled) restSize
                                else pill.liveSize(restSize, liftedSize)
                            }
                        )
                )
            }

            // Tab row recorded into tabRowBackdrop so the lifted GlassSelectionPill refracts it
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (lensEnabled) {
                            Modifier.layerBackdrop(tabRowBackdrop)
                        } else {
                            Modifier
                        }
                    )
                    .onSizeChanged { rowSize = it }
                    .pointerInput(itemCount) {
                        if (itemCount <= 1) return@pointerInput
                        var totalDrag = 0f
                        var dragStartIndex = latestSelectedIndex
                        var direction = 1f
                        var step = 0f
                        var holding = false
                        var lastHapticTab = latestSelectedIndex

                        detectHorizontalDragGestures(
                            onDragStart = {
                                step = latestTabWidthPx
                                holding = step > 0f
                                if (!holding) return@detectHorizontalDragGestures
                                direction = if (latestIsRtl) -1f else 1f
                                totalDrag = 0f
                                dragStartIndex = latestSelectedIndex
                                lastHapticTab = latestSelectedIndex
                                pill.startDrag()
                            },
                            onDragCancel = {
                                if (holding) pill.release(latestSelectedIndex)
                                holding = false
                            },
                            onDragEnd = {
                                if (!holding) return@detectHorizontalDragGestures
                                holding = false
                                val absoluteFloat = (dragStartIndex + totalDrag / step)
                                    .coerceIn(0f, (itemCount - 1).toFloat())
                                val newIndex = absoluteFloat.roundToInt()
                                pill.release(newIndex)
                                if (newIndex != latestSelectedIndex) {
                                    latestOnSelectTab(newIndex)
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (!holding) return@detectHorizontalDragGestures
                                change.consume()
                                totalDrag += dragAmount * direction
                                val absoluteFloat = (dragStartIndex + totalDrag / step)
                                    .coerceIn(0f, (itemCount - 1).toFloat())
                                pill.dragTo(absoluteFloat)
                                val approxTab = absoluteFloat.roundToInt()
                                if (approxTab != lastHapticTab) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    lastHapticTab = approxTab
                                }
                            }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeVisualIndex = if (pill.isDragging) {
                    pill.position.roundToInt().coerceIn(0, itemCount - 1)
                } else {
                    selectedIndex
                }

                items.forEachIndexed { index, item ->
                    val isSelected = index == activeVisualIndex
                    GlassTabButton(
                        item = item,
                        isSelected = isSelected,
                        activeColor = contentColor,
                        reducedMotion = reducedMotion,
                        onTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (index == selectedIndex) {
                                onReselectTab(index)
                            } else {
                                onSelectTab(index)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Lifted refractive glass lens pill during motion/drag (API 33+ capable devices)
            if (tabWidthPx > 0f && rowSize.height > 0 && lensEnabled && !pill.isFlat) {
                GlassSelectionPill(
                    motion = pill,
                    fillColor = indicatorColor,
                    barGlass = barGlass,
                    tabRow = tabRowBackdrop,
                    modifier = Modifier
                        .matchParentSize()
                        .pillPlacement(
                            center = { pillCenterInRow(pill.position) },
                            size = { pill.liveSize(restSize, liftedSize) }
                        )
                )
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
        animationSpec = if (reducedMotion) snap() else GlassPillSpring,
        label = "glass_icon_scale_${item.label}"
    )

    val tint by animateColorAsState(
        targetValue = if (isSelected) activeColor else activeColor.copy(alpha = 0.65f),
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 200),
        label = "glass_tab_tint_${item.label}"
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
            .padding(vertical = TAB_VERTICAL_PADDING)
            .testTag(item.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(TAB_ICON_SIZE)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(Modifier.height(TAB_ICON_LABEL_GAP))
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
