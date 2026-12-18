package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AnimatedThemeBackdrop
import com.example.ui.components.EqualizerBars
import com.example.ui.theme.AccentSwatches
import com.example.ui.theme.AmbientMotionStyle
import com.example.ui.theme.LocalPulseWavePalette
import com.example.ui.theme.MusicThemePreset
import com.example.ui.theme.MusicThemePresets
import com.example.ui.theme.ThemePreferences

@Composable
fun ThemesScreen(
    preferences: ThemePreferences,
    bottomPadding: PaddingValues,
    onSelectPreset: (String) -> Unit,
    onSelectCustomPrimary: (Long?) -> Unit,
    onSelectCustomSecondary: (Long?) -> Unit,
    onSelectMotionStyle: (AmbientMotionStyle) -> Unit,
    onPickBackgroundPhoto: () -> Unit,
    onClearBackgroundPhoto: () -> Unit,
    onBackdropDimmingChange: (Float) -> Unit,
) {
    val palette = LocalPulseWavePalette.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.themes_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary,
                )
                Text(
                    text = stringResource(R.string.themes_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }

        // Live Interactive Theme Preview Card
        item {
            AnimatedThemeBackdrop(
                preferences = preferences,
                isIntensified = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(palette.primary, palette.secondary)),
                        RoundedCornerShape(26.dp),
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.primary.copy(alpha = 0.24f),
                        ) {
                            Text(
                                text = "LIVE PREVIEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = preferences.activePreset.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "${preferences.motionStyle.label} motion" +
                                if (preferences.backgroundPhotoUri != null) " · Custom photo" else " · Dark gradient",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.surfaceElevated.copy(alpha = 0.85f),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            EqualizerBars(
                                isPlaying = true,
                                barColor = palette.primary,
                                modifier = Modifier.size(width = 24.dp, height = 22.dp),
                            )
                        }
                    }
                }
            }
        }

        // Preset Theme Gallery
        item {
            Text(
                text = "Curated Dark Themes",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(MusicThemePresets, key = { it.id }) { preset ->
                    ThemePresetCard(
                        preset = preset,
                        isSelected = preferences.presetId == preset.id &&
                            preferences.customPrimaryHex == null &&
                            preferences.customSecondaryHex == null,
                        onClick = { onSelectPreset(preset.id) },
                    )
                }
            }
        }

        // Ambient Motion Style Selector
        item {
            Text(
                text = stringResource(R.string.animation_style_label),
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AmbientMotionStyle.entries.forEach { style ->
                    val selected = preferences.motionStyle == style
                    Surface(
                        onClick = { onSelectMotionStyle(style) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) palette.primary.copy(alpha = 0.22f) else palette.surface.copy(alpha = 0.65f),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                1.5.dp,
                                if (selected) palette.primary else Color.White.copy(alpha = 0.08f),
                                RoundedCornerShape(18.dp),
                            )
                            .testTag("motion_style_${style.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = when (style) {
                                    AmbientMotionStyle.AURORA_WAVES -> Icons.Rounded.AutoAwesome
                                    AmbientMotionStyle.FLOATING_ORBS -> Icons.Rounded.GraphicEq
                                    AmbientMotionStyle.STATIC_GLOW -> Icons.Rounded.Refresh
                                },
                                contentDescription = null,
                                tint = if (selected) palette.primary else palette.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) palette.textPrimary else palette.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Custom Background Photo Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface.copy(alpha = 0.72f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.secondary)
                        Column {
                            Text(stringResource(R.string.custom_background_photo), style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                if (preferences.backgroundPhotoUri != null) "Custom photo active behind ambient glow"
                                else "Set any photo from your gallery as your backdrop",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onPickBackgroundPhoto,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_bg_photo_button"),
                        ) {
                            Text(stringResource(R.string.pick_photo), color = Color(0xFF0A0612), fontWeight = FontWeight.Bold)
                        }
                        if (preferences.backgroundPhotoUri != null) {
                            OutlinedButton(
                                onClick = onClearBackgroundPhoto,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.reset_photo), color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (preferences.backgroundPhotoUri != null) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(stringResource(R.string.dimming_label), style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                                Text(
                                    "${(preferences.backdropDimming * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.secondary,
                                )
                            }
                            Slider(
                                value = preferences.backdropDimming,
                                onValueChange = onBackdropDimmingChange,
                                valueRange = 0.25f..0.90f,
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.secondary,
                                    activeTrackColor = palette.primary,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Custom Accent Glow Colors
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface.copy(alpha = 0.72f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.accent_colors_label), style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        if (preferences.customPrimaryHex != null || preferences.customSecondaryHex != null) {
                            OutlinedButton(
                                onClick = {
                                    onSelectCustomPrimary(null)
                                    onSelectCustomSecondary(null)
                                },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text("Reset", style = MaterialTheme.typography.labelMedium, color = palette.secondary)
                            }
                        }
                    }

                    Text("Primary Glow", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    AccentSwatchRow(
                        selectedColor = palette.primary,
                        onPick = { color -> onSelectCustomPrimary(color.toArgb().toLong() and 0xFFFFFFFFL) },
                    )

                    Text("Secondary Highlight", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    AccentSwatchRow(
                        selectedColor = palette.secondary,
                        onPick = { color -> onSelectCustomSecondary(color.toArgb().toLong() and 0xFFFFFFFFL) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePresetCard(
    preset: MusicThemePreset,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(listOf(preset.background, preset.surfaceHigh))
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) preset.primary else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(22.dp),
            )
            .clickable(onClick = onClick)
            .testTag("theme_preset_${preset.id}"),
        color = Color.Transparent,
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(preset.primary)
                            .border(2.dp, preset.background, CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(preset.secondary)
                            .border(2.dp, preset.background, CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(preset.tertiary)
                            .border(2.dp, preset.background, CircleShape),
                    )
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(preset.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = Color(0xFF0A0612),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = preset.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFF5F3FF),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preset.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB8B5CC),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AccentSwatchRow(
    selectedColor: Color,
    onPick: (Color) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(AccentSwatches, key = { it.first }) { (label, color) ->
            val selected = selectedColor.toArgb() == color.toArgb()
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onPick(color) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (selected) 38.dp else 32.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "$label selected",
                            tint = Color(0xFF0A0612),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
