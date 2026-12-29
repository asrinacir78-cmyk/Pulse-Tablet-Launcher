package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.data.MotionProfile
import com.example.data.WallpaperTheme
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class StarParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusPx: Float,
    val speed: Float,
    val phase: Float,
    val depth: Float,
    val colorIndex: Int,
)

@Composable
fun SpatialBackground(
    wallpaper: WallpaperTheme,
    motionProfile: MotionProfile,
    showParticles: Boolean,
    tiltOffset: Offset,
    enableTiltParallax: Boolean,
    modifier: Modifier = Modifier,
) {
    val speedScale = motionProfile.speedMultiplier
    val infinite = rememberInfiniteTransition(label = "cosmic_bg")
    val driftPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (26000f / speedScale).toInt().coerceAtLeast(10000),
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "drift_phase",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (5200f / speedScale).toInt().coerceAtLeast(2400),
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orb_pulse",
    )

    val particles = remember {
        val rng = Random(42)
        List(58) {
            StarParticle(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusPx = 1.4f + rng.nextFloat() * 3.2f,
                speed = 0.015f + rng.nextFloat() * 0.045f,
                phase = rng.nextFloat() * (2 * PI).toFloat(),
                depth = 0.3f + rng.nextFloat() * 0.9f,
                colorIndex = rng.nextInt(3),
            )
        }
    }

    val effectiveTiltX = if (enableTiltParallax) tiltOffset.x else 0f
    val effectiveTiltY = if (enableTiltParallax) tiltOffset.y else 0f

    Box(modifier = modifier.fillMaxSize().background(VoidBlack)) {
        // Crossfade between high-resolution generated cosmic wallpapers with subtle sensor parallax
        Crossfade(
            targetState = wallpaper,
            animationSpec = tween(durationMillis = 700),
            label = "wallpaper_fade",
        ) { target ->
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(target.drawableRes)
            } else {
                null
            }
            AsyncImage(
                model = target.drawableRes,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.12f
                        translationX = effectiveTiltX * 32f
                        translationY = effectiveTiltY * 26f
                    },
            )
        }

        // Dynamic scrim ensuring crisp foreground glass legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x88040711),
                            Color(0x55060A18),
                            Color(0xB8040711),
                        ),
                    ),
                ),
        )

        // Drifting GPU aurora light orbs + starfield particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val orb1Center = Offset(
                x = w * (0.2f + 0.14f * cos(driftPhase)) + effectiveTiltX * 50f,
                y = h * (0.28f + 0.1f * sin(driftPhase * 1.1f)) + effectiveTiltY * 36f,
            )
            val orb2Center = Offset(
                x = w * (0.82f + 0.12f * sin(driftPhase + 1.2f)) - effectiveTiltX * 42f,
                y = h * (0.72f + 0.12f * cos(driftPhase * 0.9f)) - effectiveTiltY * 34f,
            )
            val orb3Center = Offset(
                x = w * (0.56f + 0.1f * cos(driftPhase + 2.4f)) + effectiveTiltX * 26f,
                y = h * (0.18f + 0.08f * sin(driftPhase * 1.4f)) - effectiveTiltY * 22f,
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        wallpaper.primaryGlow.copy(alpha = 0.14f + 0.06f * pulse),
                        Color.Transparent,
                    ),
                    center = orb1Center,
                    radius = w.coerceAtLeast(h) * 0.42f,
                ),
                center = orb1Center,
                radius = w.coerceAtLeast(h) * 0.42f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        wallpaper.secondaryGlow.copy(alpha = 0.15f + 0.06f * (1f - pulse)),
                        Color.Transparent,
                    ),
                    center = orb2Center,
                    radius = w.coerceAtLeast(h) * 0.45f,
                ),
                center = orb2Center,
                radius = w.coerceAtLeast(h) * 0.45f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        wallpaper.tertiaryGlow.copy(alpha = 0.09f + 0.05f * pulse),
                        Color.Transparent,
                    ),
                    center = orb3Center,
                    radius = w.coerceAtLeast(h) * 0.34f,
                ),
                center = orb3Center,
                radius = w.coerceAtLeast(h) * 0.34f,
            )

            if (showParticles) {
                val pColors = listOf(
                    Color.White,
                    wallpaper.primaryGlow,
                    wallpaper.secondaryGlow,
                )
                particles.forEach { p ->
                    val driftX = sin(driftPhase + p.phase) * 28f * p.depth
                    val driftY = ((p.yFraction - (driftPhase / (2 * PI).toFloat()) * p.speed * 10f) % 1f + 1f) % 1f
                    val px = p.xFraction * w + driftX + effectiveTiltX * 48f * p.depth
                    val py = driftY * h + effectiveTiltY * 36f * p.depth
                    val twinkle = (0.35f + 0.65f * (0.5f + 0.5f * sin(driftPhase * 3f + p.phase * 2f)))
                    val color = pColors[p.colorIndex].copy(alpha = twinkle * 0.65f)
                    drawCircle(
                        color = color,
                        radius = p.radiusPx * (0.7f + 0.4f * p.depth),
                        center = Offset(px, py),
                    )
                    if (p.radiusPx > 3.2f) {
                        drawCircle(
                            color = color.copy(alpha = twinkle * 0.16f),
                            radius = p.radiusPx * 3.4f,
                            center = Offset(px, py),
                        )
                    }
                }
            }
        }
    }
}
