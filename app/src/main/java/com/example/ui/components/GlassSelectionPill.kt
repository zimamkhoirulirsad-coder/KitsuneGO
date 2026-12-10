package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.ui.components.backdrop.Backdrop
import com.example.ui.components.backdrop.backdrops.LayerBackdrop
import com.example.ui.components.backdrop.drawBackdrop
import com.example.ui.components.backdrop.effects.lens
import com.example.ui.components.backdrop.highlight.Highlight
import com.example.ui.components.backdrop.shadow.Shadow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Spring shared between the travelling selection pill and the active tab glyph
 * (dampingRatio = 0.72f, stiffness = 320f) matching BitChord's iOS 26 motion.
 */
internal val GlassPillSpring = spring<Float>(
    dampingRatio = 0.72f,
    stiffness = 320f
)

private val LiftSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

/**
 * Drives the position, lift/lens presence, and velocity-based squash & stretch
 * of the floating navigation selection pill.
 */
@Stable
internal class GlassPillMotion(
    initialIndex: Int,
    private val scope: CoroutineScope,
    private val reducedMotion: Boolean
) {
    private val positionAnim = Animatable(initialIndex.toFloat())
    private val liftAnim = Animatable(0f)

    private var settleJob: Job? = null
    private var liftJob: Job? = null

    var isDragging by mutableStateOf(false)
        private set

    var targetIndex by mutableStateOf(initialIndex)
        private set

    private var prevPosition = initialIndex.toFloat()
    private var smoothedVelocity by mutableFloatStateOf(0f)

    val position: Float
        get() = positionAnim.value

    /** 0f when resting flat in the bar, 1f when lifted as a refractive lens. */
    val glassPresence: Float
        get() = if (reducedMotion) 0f else liftAnim.value.coerceIn(0f, 1f)

    /** Smoothly eases the optical lens material in/out during lift. */
    val material: Float
        get() = (glassPresence * 1.25f).coerceIn(0f, 1f)

    val isFlat: Boolean
        get() = !isDragging && glassPresence <= 0.005f

    fun snapTo(index: Int) {
        targetIndex = index
        settleJob?.cancel()
        liftJob?.cancel()
        isDragging = false
        scope.launch {
            positionAnim.snapTo(index.toFloat())
            liftAnim.snapTo(0f)
        }
    }

    fun animateTo(index: Int) {
        if (targetIndex == index && !isDragging) return
        targetIndex = index
        if (reducedMotion) {
            snapTo(index)
            return
        }
        settleJob?.cancel()
        liftJob?.cancel()
        settleJob = scope.launch {
            liftJob = launch {
                liftAnim.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 600f))
            }
            positionAnim.animateTo(index.toFloat(), GlassPillSpring)
            liftJob?.cancel()
            liftAnim.animateTo(0f, LiftSpring)
        }
    }

    fun startDrag() {
        isDragging = true
        settleJob?.cancel()
        liftJob?.cancel()
        if (!reducedMotion) {
            liftJob = scope.launch {
                liftAnim.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 520f))
            }
        }
    }

    fun dragTo(indexFloat: Float) {
        val delta = indexFloat - prevPosition
        prevPosition = indexFloat
        smoothedVelocity = smoothedVelocity * 0.7f + delta * 0.3f
        scope.launch {
            positionAnim.snapTo(indexFloat)
        }
    }

    fun release(index: Int) {
        isDragging = false
        targetIndex = index
        smoothedVelocity = 0f
        if (reducedMotion) {
            snapTo(index)
            return
        }
        settleJob?.cancel()
        settleJob = scope.launch {
            positionAnim.animateTo(index.toFloat(), GlassPillSpring)
            liftJob?.cancel()
            liftAnim.animateTo(0f, LiftSpring)
        }
    }

    fun liveSize(restSize: Size, liftedSize: Size): Size {
        val p = glassPresence
        val baseW = restSize.width + (liftedSize.width - restSize.width) * p
        val baseH = restSize.height + (liftedSize.height - restSize.height) * p

        val lag = abs(targetIndex.toFloat() - position).coerceIn(0f, 1f)
        val deform = (lag * 0.16f + abs(smoothedVelocity).coerceIn(0f, 0.25f) * 0.25f)
            .coerceAtMost(0.16f)

        val sx = 1f + deform
        val sy = 1f - deform * 0.5f
        return Size(baseW * sx, baseH * sy)
    }
}

/**
 * Places the pill centered at [center] with [size] without triggering parent
 * re-measurement on every animation frame.
 */
internal fun Modifier.pillPlacement(
    center: () -> Offset,
    size: () -> Size
): Modifier = layout { measurable, constraints ->
    val s = size()
    val w = s.width.roundToInt().coerceAtLeast(1)
    val h = s.height.roundToInt().coerceAtLeast(1)
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout(constraints.minWidth, constraints.minHeight) {
        val c = center()
        placeable.place((c.x - w / 2f).roundToInt(), (c.y - h / 2f).roundToInt())
    }
}

@Composable
internal fun FlatSelectionPill(
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = remember { RoundedCornerShape(percent = 50) }
    Box(modifier.background(color, shape))
}

/**
 * Lifted liquid glass lens pill that refracts the page, the navbar's own
 * exported glass surface, the selection fill, and the tab row icons/labels
 * above it during motion and horizontal scrubbing.
 */
@Composable
internal fun GlassSelectionPill(
    motion: GlassPillMotion,
    fillColor: Color,
    barGlass: LayerBackdrop,
    tabRow: LayerBackdrop,
    modifier: Modifier = Modifier
) {
    val page = LocalAppBackdrop.current
    val shape = remember { RoundedCornerShape(percent = 50) }
    val backdrop = remember(page, barGlass, tabRow, fillColor) {
        SelectionPillBackdrop(page, barGlass, tabRow) {
            fillColor.copy(alpha = fillColor.alpha * (1f - motion.material))
        }
    }

    Box(
        modifier = modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lens(
                        refractionHeight = PILL_LENS_HEIGHT.toPx() * motion.glassPresence,
                        refractionAmount = PILL_LENS_AMOUNT.toPx() * motion.material,
                        depthEffect = true,
                        chromaticAberration = true,
                    )
                }
            },
            highlight = {
                val alpha = motion.material * rimAlpha(motion.glassPresence)
                if (alpha > 0f) Highlight.Default.copy(alpha = alpha) else null
            },
            shadow = {
                val alpha = motion.material * rimAlpha(motion.glassPresence)
                if (alpha > 0f) PILL_SHADOW.copy(alpha = alpha) else null
            }
        )
    )
}

private fun rimAlpha(presence: Float): Float =
    ((presence - 0.45f) / 0.55f).coerceIn(0f, 1f)

private val PILL_LENS_HEIGHT = 12.dp
private val PILL_LENS_AMOUNT = 14.dp

private val PILL_SHADOW = Shadow(
    radius = 12.dp,
    offset = DpOffset(0.dp, 2.dp),
    color = Color.Black.copy(alpha = 0.30f)
)

/**
 * Composite backdrop for the lifted selection pill, bottom-to-top:
 * 1. Page content behind the navbar
 * 2. The navbar's own exported glass surface
 * 3. Selection fill (fades out as lens material engages)
 * 4. The tab row glyphs and labels
 */
private class SelectionPillBackdrop(
    private val page: Backdrop,
    private val bar: Backdrop,
    private val tabs: Backdrop,
    private val fill: () -> Color
) : Backdrop {

    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        with(page) { drawBackdrop(density, coordinates, layerBlock) }
        with(bar) { drawBackdrop(density, coordinates, layerBlock) }
        val color = fill()
        if (color.alpha > 0f) {
            drawRect(
                color = color,
                topLeft = Offset(-size.width, -size.height),
                size = Size(size.width * 3f, size.height * 3f)
            )
        }
        with(tabs) { drawBackdrop(density, coordinates, layerBlock) }
    }
}
