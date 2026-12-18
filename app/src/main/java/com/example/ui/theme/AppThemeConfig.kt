package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AmbientMotionStyle(val label: String, val subtitle: String) {
    AURORA_WAVES("Aurora", "Flowing ribbons of light"),
    FLOATING_ORBS("Orbs", "Breathing ambient spheres"),
    STATIC_GLOW("Calm", "Subtle still gradient"),
}

data class MusicThemePreset(
    val id: String,
    val name: String,
    val tagline: String,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
)

val MusicThemePresets: List<MusicThemePreset> = listOf(
    MusicThemePreset(
        id = "obsidian_neon",
        name = "Obsidian Neon",
        tagline = "Electric violet & cyan",
        background = ObsidianBg,
        surface = ObsidianSurface,
        surfaceHigh = ObsidianSurfaceHigh,
        primary = ObsidianPrimary,
        secondary = ObsidianSecondary,
        tertiary = ObsidianTertiary,
    ),
    MusicThemePreset(
        id = "aurora_borealis",
        name = "Aurora Borealis",
        tagline = "Bioluminescent emerald mist",
        background = AuroraBg,
        surface = AuroraSurface,
        surfaceHigh = AuroraSurfaceHigh,
        primary = AuroraPrimary,
        secondary = AuroraSecondary,
        tertiary = AuroraTertiary,
    ),
    MusicThemePreset(
        id = "sunset_velvet",
        name = "Sunset Velvet",
        tagline = "Warm amber & magenta dusk",
        background = SunsetBg,
        surface = SunsetSurface,
        surfaceHigh = SunsetSurfaceHigh,
        primary = SunsetPrimary,
        secondary = SunsetSecondary,
        tertiary = SunsetTertiary,
    ),
    MusicThemePreset(
        id = "cyber_drift",
        name = "Cyber Drift",
        tagline = "Electric blue & neon rose",
        background = CyberBg,
        surface = CyberSurface,
        surfaceHigh = CyberSurfaceHigh,
        primary = CyberPrimary,
        secondary = CyberSecondary,
        tertiary = CyberTertiary,
    ),
    MusicThemePreset(
        id = "crimson_vinyl",
        name = "Crimson Vinyl",
        tagline = "Ruby glow & warm brass",
        background = CrimsonBg,
        surface = CrimsonSurface,
        surfaceHigh = CrimsonSurfaceHigh,
        primary = CrimsonPrimary,
        secondary = CrimsonSecondary,
        tertiary = CrimsonTertiary,
    ),
)

data class ThemePreferences(
    val presetId: String = "obsidian_neon",
    val customPrimaryHex: Long? = null,
    val customSecondaryHex: Long? = null,
    val motionStyle: AmbientMotionStyle = AmbientMotionStyle.AURORA_WAVES,
    val backgroundPhotoUri: String? = null,
    val backdropDimming: Float = 0.62f,
    val offlineOnlyMode: Boolean = false,
) {
    val activePreset: MusicThemePreset
        get() = MusicThemePresets.firstOrNull { it.id == presetId } ?: MusicThemePresets.first()

    val effectivePrimary: Color
        get() = customPrimaryHex?.let { Color(it) } ?: activePreset.primary

    val effectiveSecondary: Color
        get() = customSecondaryHex?.let { Color(it) } ?: activePreset.secondary
}
