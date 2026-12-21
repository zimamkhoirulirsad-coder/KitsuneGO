package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.ui.components.backdrop.Backdrop
import com.example.ui.components.backdrop.backdrops.LayerBackdrop
import com.example.ui.components.backdrop.backdrops.emptyBackdrop
import com.example.ui.components.backdrop.drawBackdrop
import com.example.ui.components.backdrop.effects.blur
import com.example.ui.components.backdrop.effects.colorControls
import com.example.ui.components.backdrop.effects.lens
import com.example.ui.components.backdrop.highlight.Highlight
import com.example.ui.components.backdrop.highlight.HighlightElement
import com.example.ui.components.backdrop.internal.ShapeProvider
import com.example.ui.components.backdrop.shadow.Shadow

/**
 * Shared real-time backdrop source (the scrollable app content) that all
 * Liquid Glass surfaces sample from.
 */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }

/**
 * Optional exported glass surface layer (blurred + refracted + tinted bar
 * without its rim or shadow) so a floating selection pill above it can refract
 * the navbar's own glass surface rather than only the page behind it.
 */
internal val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

/**
 * Whether real-time RenderEffect backdrop blur is supported (Android 12 / API 31+).
 */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.S

/**
 * Whether AGSL RuntimeShader lens refraction + chromatic aberration is supported
 * (Android 13 / API 33+).
 */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
fun isLensSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.TIRAMISU

/**
 * Automatically disables heavy offscreen RenderEffect/AGSL passes on low-RAM devices
 * or while Android Battery Saver is active so every device maintains smooth 60+ fps.
 */
fun shouldUseRealtimeGlass(context: Context): Boolean {
    if (!isGlassSupported()) return false
    return try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am?.isLowRamDevice == true) return false
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm?.isPowerSaveMode == true) return false
        true
    } catch (_: Exception) {
        true
    }
}

/** BitChord / Apple-matched Liquid Glass optical baseline parameters */
internal object LiquidGlassTokens {
    const val BLUR_RADIUS_DP = 8f
    const val REFRACTION_HEIGHT_DP = 24f
    const val REFRACTION_AMOUNT_DP = 24f
    const val SATURATION = 1.5f
    const val SURFACE_OPACITY = 0.4f
    const val RESOLUTION_SCALE = 0.33f
    const val CHROMATIC_ABERRATION = true
    const val DEPTH_EFFECT = true

    val LightTint = Color(0xFFFAFAFA)
    val DarkTint = Color(0xFF121212)

    val EdgeWidth = 0.5.dp
    val EdgeColor = Color.White.copy(alpha = 0.10f)
    const val DarkIndicatorOpacity = 0.14f
    const val LightIndicatorOpacity = 0.50f
}

/**
 * Adaptive high-contrast foreground color (pure black or white) based on
 * the active theme surface luminance, ensuring legibility over arbitrary
 * refracted/blurred content behind the glass.
 */
@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

/**
 * Adaptive selection indicator fill color:
 * - Light theme: bright white lift (`0.50f` alpha) behind dark glyphs
 * - Dark theme: subtle white lift (`0.14f` alpha) over dark glass
 */
@Composable
fun glassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = LiquidGlassTokens.LightIndicatorOpacity)
    } else {
        Color.White.copy(alpha = LiquidGlassTokens.DarkIndicatorOpacity)
    }

/**
 * Primary real-time Liquid Glass modifier powered by Kyant0/backdrop.
 *
 * Applies:
 * - Scaled backdrop recording (`0.33f` resolution scale)
 * - Color saturation boost (`1.5x`)
 * - Gaussian blur (`8.dp` scaled to backdrop resolution)
 * - AGSL lens refraction (`24.dp` height, `24.dp` amount, depth effect,
 *   chromatic aberration) on Android 13+ (API 33+)
 * - Directional specular rim [Highlight.Default] and [Shadow.Default]
 * - Theme-adaptive surface tint (`#FAFAFA` / `#121212` at `0.40f` opacity)
 *
 * On Android < 12 (API < 31), gracefully falls back to a crisp translucent
 * frosted fill with a `0.5.dp` hairline edge.
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    surfaceTint: Color? = null,
    exportedBackdrop: LayerBackdrop? = LocalGlassExport.current,
    reducedMotion: Boolean = false
): Modifier {
    val context = LocalContext.current
    val realtimeGlassEnabled = remember(context, reducedMotion) {
        !reducedMotion && shouldUseRealtimeGlass(context)
    }
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val themeTint = if (isLight) LiquidGlassTokens.LightTint else LiquidGlassTokens.DarkTint

    if (!realtimeGlassEnabled) {
        val fallbackAlpha = if (isLight) 0.92f else 0.88f
        val fallbackColor = surfaceTint ?: themeTint.copy(alpha = fallbackAlpha)
        return this
            .clip(shape)
            .background(fallbackColor, shape)
            .border(LiquidGlassTokens.EdgeWidth, LiquidGlassTokens.EdgeColor, shape)
    }

    val backdrop = LocalAppBackdrop.current
    val density = LocalDensity.current
    val scale = LiquidGlassTokens.RESOLUTION_SCALE
    val blurPx = remember(density, scale) { with(density) { LiquidGlassTokens.BLUR_RADIUS_DP.dp.toPx() } * scale }
    val lensHeightPx = remember(density, scale) { with(density) { LiquidGlassTokens.REFRACTION_HEIGHT_DP.dp.toPx() } * scale }
    val lensAmountPx = remember(density, scale) { with(density) { LiquidGlassTokens.REFRACTION_AMOUNT_DP.dp.toPx() } * scale }
    val surfaceTintColor = surfaceTint ?: themeTint.copy(alpha = LiquidGlassTokens.SURFACE_OPACITY)

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = LiquidGlassTokens.SATURATION)
            blur(blurPx)
            if (!reducedMotion && isLensSupported()) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = LiquidGlassTokens.DEPTH_EFFECT,
                    chromaticAberration = LiquidGlassTokens.CHROMATIC_ABERRATION,
                )
            }
        },
        highlight = { Highlight.Default },
        shadow = { Shadow.Default },
        onDrawSurface = {
            drawRect(color = surfaceTintColor, size = size)
        },
        exportedBackdrop = exportedBackdrop,
        backdropScale = scale,
    )
}

/**
 * Lightweight Liquid Glass for static or secondary surfaces (e.g., top badges,
 * search bar, static pills) over a stable background.
 *
 * Preserves the exact `#FAFAFA` / `#121212` (`0.40f` alpha) translucent tint,
 * directional [Highlight.Default] rim, and `0.5.dp` hairline edge with zero
 * backdrop capture, blur, or offscreen RenderEffect overhead.
 */
@Composable
fun Modifier.lightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
    tintOverride: Color? = null
): Modifier {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val glassTint = if (isLight) LiquidGlassTokens.LightTint else LiquidGlassTokens.DarkTint
    val supported = isGlassSupported()
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    val fill = when {
        tintOverride != null -> tintOverride
        supported -> glassTint.copy(alpha = LiquidGlassTokens.SURFACE_OPACITY)
        else -> fallbackColor
    }

    return this
        .clip(shape)
        .background(color = fill, shape = shape)
        .then(
            if (supported) {
                HighlightElement(
                    shapeProvider = shapeProvider,
                    highlight = { Highlight.Default },
                )
            } else {
                Modifier
            }
        )
        .border(LiquidGlassTokens.EdgeWidth, LiquidGlassTokens.EdgeColor, shape)
}

/**
 * Adds only the directional specular [Highlight.Default] glass rim to a control
 * that keeps its own branded fill color.
 */
@Composable
fun Modifier.liquidGlassRim(shape: CornerBasedShape): Modifier {
    if (!isGlassSupported()) return this
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    return this.then(
        HighlightElement(
            shapeProvider = shapeProvider,
            highlight = { Highlight.Default },
        )
    )
}
