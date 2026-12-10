package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = ToriiOrange,
    onPrimary = Color.White,
    primaryContainer = ToriiOrangeSoft,
    onPrimaryContainer = ToriiOrangeDark,
    secondary = MatchaGreen,
    onSecondary = Color.White,
    secondaryContainer = MatchaGreenSoft,
    onSecondaryContainer = MatchaGreenDark,
    tertiary = SoraBlue,
    onTertiary = Color.White,
    tertiaryContainer = SoraBlueSoft,
    onTertiaryContainer = SoraBlueDark,
    error = SakuraCoral,
    onError = Color.White,
    errorContainer = SakuraCoralSoft,
    onErrorContainer = SakuraCoralDark,
    background = WashiCream,
    onBackground = InkCharcoal,
    surface = WashiSurface,
    onSurface = InkCharcoal,
    surfaceVariant = WashiSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = WashiOutline,
    outlineVariant = WashiOutline,
)

private val DarkColorScheme = darkColorScheme(
    primary = ToriiOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A2516),
    onPrimaryContainer = Color(0xFFFFD8C7),
    secondary = MatchaGreen,
    onSecondary = Color(0xFF0E2900),
    secondaryContainer = Color(0xFF1F3D08),
    onSecondaryContainer = MatchaGreenSoft,
    tertiary = SoraBlue,
    onTertiary = Color(0xFF002438),
    tertiaryContainer = Color(0xFF10344A),
    onTertiaryContainer = SoraBlueSoft,
    error = SakuraCoral,
    onError = Color.White,
    errorContainer = Color(0xFF4A1818),
    onErrorContainer = SakuraCoralSoft,
    background = NightCanvas,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkMuted,
    outline = NightOutline,
    outlineVariant = NightOutline,
)

val KitsuneShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KitsuneGoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = KitsuneShapes,
        content = content
    )
}
