package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class PulseWavePalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val textPrimary: Color = GlassWhiteHigh,
    val textSecondary: Color = GlassWhiteMid,
    val textMuted: Color = GlassWhiteLow,
)

val LocalPulseWavePalette = staticCompositionLocalOf {
    val p = MusicThemePresets.first()
    PulseWavePalette(
        background = p.background,
        surface = p.surface,
        surfaceElevated = p.surfaceHigh,
        primary = p.primary,
        secondary = p.secondary,
        tertiary = p.tertiary,
    )
}

private val PulseWaveShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun PulseWaveTheme(
    preferences: ThemePreferences = ThemePreferences(),
    content: @Composable () -> Unit,
) {
    val preset = preferences.activePreset
    val primary = preferences.effectivePrimary
    val secondary = preferences.effectiveSecondary

    val palette = PulseWavePalette(
        background = preset.background,
        surface = preset.surface,
        surfaceElevated = preset.surfaceHigh,
        primary = primary,
        secondary = secondary,
        tertiary = preset.tertiary,
    )

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF0A0612),
        primaryContainer = primary.copy(alpha = 0.22f),
        onPrimaryContainer = GlassWhiteHigh,
        secondary = secondary,
        onSecondary = Color(0xFF051115),
        secondaryContainer = secondary.copy(alpha = 0.20f),
        onSecondaryContainer = GlassWhiteHigh,
        tertiary = preset.tertiary,
        onTertiary = Color(0xFF14060A),
        tertiaryContainer = preset.tertiary.copy(alpha = 0.20f),
        onTertiaryContainer = GlassWhiteHigh,
        background = preset.background,
        onBackground = GlassWhiteHigh,
        surface = preset.surface,
        onSurface = GlassWhiteHigh,
        surfaceVariant = preset.surfaceHigh,
        onSurfaceVariant = GlassWhiteMid,
        surfaceContainerLowest = VoidBlack,
        surfaceContainerLow = preset.background,
        surfaceContainer = preset.surface,
        surfaceContainerHigh = preset.surfaceHigh,
        surfaceContainerHighest = preset.surfaceHigh.copy(alpha = 0.95f),
        outline = GlassWhiteLow.copy(alpha = 0.35f),
        outlineVariant = GlassWhiteLow.copy(alpha = 0.16f),
        error = StatusError,
        onError = Color(0xFF1D0208),
    )

    CompositionLocalProvider(LocalPulseWavePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PulseWaveTypography,
            shapes = PulseWaveShapes,
            content = content,
        )
    }
}
