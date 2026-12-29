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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.MotionProfile
import com.example.data.WallpaperTheme
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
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

/**
 * GPU-friendly cosmic wallpaper backdrop:
 * - Reads tiltFlow strictly inside this leaf composable so sensor events NEVER recompose screens or icons.
 * - Eliminates per-frame radialGradient allocations (massive GPU overdraw & GC savings).
 */
@Composable
fun SpatialBackground(
    wallpaper: WallpaperTheme,
    motionProfile: MotionProfile,
    showParticles: Boolean,
    tiltFlow: StateFlow<Offset>,
    enableTiltParallax: Boolean,
    modifier: Modifier = Modifier,
) {
    val tilt by tiltFlow.collectAsStateWithLifecycle()
    val effectiveTiltX = if (enableTiltParallax) tilt.x else 0f
    val effectiveTiltY = if (enableTiltParallax) tilt.y else 0f

    val speedScale = motionProfile.speedMultiplier
    val scrimBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x82040711),
                Color(0x4D060A18),
                Color(0xB4040711),
            ),
        )
    }

    Box(modifier = modifier.fillMaxSize().background(VoidBlack)) {
        // Wallpaper crossfade with lightweight GPU translation parallax (no extra layout pass)
        Crossfade(
            targetState = wallpaper,
            animationSpec = tween(durationMillis = 550),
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
                        scaleX = 1.08f
                        scaleY = 1.08f
                        translationX = effectiveTiltX * 22f
                        translationY = effectiveTiltY * 18f
                    },
            )
        }

        // Static cached scrim — zero per-frame shader allocations
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBrush),
        )

        // Single lightweight particle canvas ONLY when particles are enabled
        if (showParticles) {
            val particleCount = if (motionProfile == MotionProfile.CALM) 16 else 26
            val particles = remember(particleCount) {
                val rng = Random(42)
                List(particleCount) {
                    StarParticle(
                        xFraction = rng.nextFloat(),
                        yFraction = rng.nextFloat(),
                        radiusPx = 1.5f + rng.nextFloat() * 2.6f,
                        speed = 0.01f + rng.nextFloat() * 0.025f,
                        phase = rng.nextFloat() * (2 * PI).toFloat(),
                        depth = 0.4f + rng.nextFloat() * 0.7f,
                        colorIndex = rng.nextInt(3),
                    )
                }
            }
            val pColors = remember(wallpaper) {
                listOf(Color.White, wallpaper.primaryGlow, wallpaper.secondaryGlow)
            }

            val infinite = rememberInfiniteTransition(label = "cosmic_particles")
            val driftPhase by infinite.animateFloat(
                initialValue = 0f,
                targetValue = (2 * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = (32000f / speedScale).toInt().coerceAtLeast(14000),
                        easing = LinearEasing,
                    ),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "drift_phase",
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = effectiveTiltX * 28f
                        translationY = effectiveTiltY * 20f
                    },
            ) {
                val w = size.width
                val h = size.height
                val twoPi = (2 * PI).toFloat()

                for (i in particles.indices) {
                    val p = particles[i]
                    val driftX = sin(driftPhase + p.phase) * 18f * p.depth
                    val rawY = p.yFraction - (driftPhase / twoPi) * p.speed * 8f
                    val driftY = rawY - kotlin.math.floor(rawY)
                    val px = p.xFraction * w + driftX
                    val py = driftY * h
                    val twinkle = 0.35f + 0.55f * (0.5f + 0.5f * sin(driftPhase * 2f + p.phase))
                    drawCircle(
                        color = pColors[p.colorIndex].copy(alpha = twinkle * 0.62f),
                        radius = p.radiusPx,
                        center = Offset(px, py),
                    )
                }
            }
        }
    }
}
