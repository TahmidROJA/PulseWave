package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.ui.theme.AmbientMotionStyle
import com.example.ui.theme.LocalPulseWavePalette
import com.example.ui.theme.ThemePreferences
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedThemeBackdrop(
    preferences: ThemePreferences,
    modifier: Modifier = Modifier,
    isIntensified: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalPulseWavePalette.current
    val bgColor by animateColorAsState(palette.background, tween(500), label = "bg_color")
    val primaryColor by animateColorAsState(palette.primary, tween(500), label = "primary_glow")
    val secondaryColor by animateColorAsState(palette.secondary, tween(500), label = "secondary_glow")
    val tertiaryColor by animateColorAsState(palette.tertiary, tween(500), label = "tertiary_glow")

    val infiniteTransition = rememberInfiniteTransition(label = "backdrop_motion")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isIntensified) 9_000 else 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "motion_phase",
    )

    val intensity = if (isIntensified) 1.25f else 1f
    val hasPhoto = !preferences.backgroundPhotoUri.isNullOrBlank()

    Box(modifier = modifier.background(bgColor)) {
        // Optional user-selected background photo via zero-permission Photo Picker
        if (hasPhoto) {
            AsyncImage(
                model = Uri.parse(preferences.backgroundPhotoUri),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Adjustable dark scrim so typography stays crisp and readable
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                bgColor.copy(alpha = (preferences.backdropDimming * 0.92f).coerceIn(0.25f, 0.95f)),
                                bgColor.copy(alpha = preferences.backdropDimming.coerceIn(0.3f, 0.95f)),
                                bgColor.copy(alpha = (preferences.backdropDimming + 0.16f).coerceIn(0.45f, 0.98f)),
                            )
                        )
                    )
            )
        }

        val glowScale = if (hasPhoto) 0.55f else 1f
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (preferences.motionStyle) {
                AmbientMotionStyle.AURORA_WAVES -> {
                    val x1 = w * (0.2f + 0.25f * sin(phase))
                    val y1 = h * (0.14f + 0.08f * cos(phase * 1.3f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = (0.34f * intensity * glowScale).coerceAtMost(0.55f)),
                                Color.Transparent,
                            ),
                            center = Offset(x1, y1),
                            radius = w * 0.85f,
                        ),
                        radius = w * 0.85f,
                        center = Offset(x1, y1),
                    )

                    val x2 = w * (0.82f - 0.28f * cos(phase * 0.9f))
                    val y2 = h * (0.36f + 0.14f * sin(phase * 1.1f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondaryColor.copy(alpha = (0.26f * intensity * glowScale).coerceAtMost(0.45f)),
                                Color.Transparent,
                            ),
                            center = Offset(x2, y2),
                            radius = w * 0.78f,
                        ),
                        radius = w * 0.78f,
                        center = Offset(x2, y2),
                    )

                    val x3 = w * (0.45f + 0.3f * sin(phase + 1.8f))
                    val y3 = h * (0.85f - 0.12f * cos(phase * 0.8f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tertiaryColor.copy(alpha = (0.22f * intensity * glowScale).coerceAtMost(0.38f)),
                                Color.Transparent,
                            ),
                            center = Offset(x3, y3),
                            radius = w * 0.72f,
                        ),
                        radius = w * 0.72f,
                        center = Offset(x3, y3),
                    )
                }

                AmbientMotionStyle.FLOATING_ORBS -> {
                    val orbs = listOf(
                        Triple(
                            Offset(w * (0.22f + 0.18f * cos(phase)), h * (0.2f + 0.1f * sin(phase))),
                            w * (0.48f + 0.08f * sin(phase * 2f)),
                            primaryColor.copy(alpha = (0.32f * intensity * glowScale).coerceAtMost(0.5f)),
                        ),
                        Triple(
                            Offset(w * (0.78f + 0.14f * sin(phase * 1.2f)), h * (0.52f + 0.12f * cos(phase))),
                            w * (0.42f + 0.07f * cos(phase * 1.8f)),
                            secondaryColor.copy(alpha = (0.28f * intensity * glowScale).coerceAtMost(0.45f)),
                        ),
                        Triple(
                            Offset(w * (0.35f + 0.2f * sin(phase + 2.4f)), h * (0.82f + 0.08f * sin(phase))),
                            w * (0.44f + 0.05f * sin(phase * 1.5f)),
                            tertiaryColor.copy(alpha = (0.24f * intensity * glowScale).coerceAtMost(0.38f)),
                        ),
                    )
                    orbs.forEach { (center, radius, color) ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(color, color.copy(alpha = 0.04f), Color.Transparent),
                                center = center,
                                radius = radius,
                            ),
                            radius = radius,
                            center = center,
                        )
                    }
                }

                AmbientMotionStyle.STATIC_GLOW -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.24f * glowScale), Color.Transparent),
                            center = Offset(w * 0.2f, h * 0.1f),
                            radius = w * 0.8f,
                        ),
                        radius = w * 0.8f,
                        center = Offset(w * 0.2f, h * 0.1f),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(secondaryColor.copy(alpha = 0.18f * glowScale), Color.Transparent),
                            center = Offset(w * 0.85f, h * 0.78f),
                            radius = w * 0.7f,
                        ),
                        radius = w * 0.7f,
                        center = Offset(w * 0.85f, h * 0.78f),
                    )
                }
            }
        }

        content()
    }
}
