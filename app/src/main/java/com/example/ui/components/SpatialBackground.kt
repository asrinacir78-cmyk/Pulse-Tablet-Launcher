package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MotionProfile
import com.example.data.WallpaperTheme
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class AmbientParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val speed: Float,
    val phase: Float,
    val depth: Float,
)

/**
 * Dual-mode GPU-accelerated background:
 * - Dark cosmic themes (Nebula, Aurora, Prism): bundled cosmic wallpaper + vignette + floating star/aurora particles.
 * - Frutiger Aero theme: sunlit azure sky, clouds, emerald meadow hills & rising glossy soap bubbles.
 */
@Composable
fun SpatialBackground(
    wallpaper: WallpaperTheme,
    motionProfile: MotionProfile,
    showParticles: Boolean,
    pauseAnimations: Boolean,
    tiltFlow: StateFlow<Offset>,
    enableTiltParallax: Boolean,
    modifier: Modifier = Modifier,
) {
    if (wallpaper.isAero) {
        AeroSkyBackground(
            wallpaper = wallpaper,
            motionProfile = motionProfile,
            showParticles = showParticles,
            pauseAnimations = pauseAnimations,
            tiltFlow = tiltFlow,
            enableTiltParallax = enableTiltParallax,
            modifier = modifier,
        )
    } else {
        CosmicWallpaperBackground(
            wallpaper = wallpaper,
            motionProfile = motionProfile,
            showParticles = showParticles,
            pauseAnimations = pauseAnimations,
            tiltFlow = tiltFlow,
            enableTiltParallax = enableTiltParallax,
            modifier = modifier,
        )
    }
}

@Composable
private fun CosmicWallpaperBackground(
    wallpaper: WallpaperTheme,
    motionProfile: MotionProfile,
    showParticles: Boolean,
    pauseAnimations: Boolean,
    tiltFlow: StateFlow<Offset>,
    enableTiltParallax: Boolean,
    modifier: Modifier = Modifier,
) {
    val vignetteBrush = remember(wallpaper) {
        Brush.verticalGradient(
            listOf(
                Color(0x9A050814),
                Color(0x5A060B1A),
                Color(0xBA040712),
            ),
        )
    }
    val glowBrush = remember(wallpaper) {
        Brush.radialGradient(
            colors = listOf(wallpaper.primaryGlow.copy(alpha = 0.22f), Color.Transparent),
            radius = 900f,
        )
    }

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF050814))) {
        TiltParallaxLayer(
            tiltFlow = tiltFlow,
            enabled = enableTiltParallax,
            strengthX = 14f,
            strengthY = 10f,
        ) {
            Image(
                painter = painterResource(wallpaper.drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.06f
                        scaleY = 1.06f
                    },
            )
            Box(modifier = Modifier.fillMaxSize().background(vignetteBrush))
            Box(modifier = Modifier.fillMaxSize().background(glowBrush))
        }

        if (showParticles && !pauseAnimations) {
            val count = if (motionProfile == MotionProfile.CALM) 16 else 28
            val stars = remember(count) {
                val rng = Random(4207)
                List(count) {
                    AmbientParticle(
                        xFraction = rng.nextFloat(),
                        yFraction = rng.nextFloat(),
                        radiusDp = 1.6f + rng.nextFloat() * 3.0f,
                        speed = 0.02f + rng.nextFloat() * 0.04f,
                        phase = rng.nextFloat() * (2 * PI).toFloat(),
                        depth = 0.5f + rng.nextFloat() * 0.6f,
                    )
                }
            }
            val speedScale = motionProfile.speedMultiplier
            val infinite = rememberInfiniteTransition(label = "cosmic_stars")
            val driftPhase by infinite.animateFloat(
                initialValue = 0f,
                targetValue = (2 * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = (28000f / speedScale).toInt().coerceAtLeast(14000),
                        easing = LinearEasing,
                    ),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "star_drift",
            )
            val primaryPts = remember { ArrayList<Offset>(count) }
            val whitePts = remember { ArrayList<Offset>(count) }

            TiltParallaxLayer(
                tiltFlow = tiltFlow,
                enabled = enableTiltParallax,
                strengthX = 22f,
                strengthY = 14f,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val twoPi = (2 * PI).toFloat()
                    primaryPts.clear()
                    whitePts.clear()
                    for (i in stars.indices) {
                        val s = stars[i]
                        val sway = sin(driftPhase + s.phase) * 14f * s.depth
                        val rawY = s.yFraction - (driftPhase / twoPi) * s.speed * 3f
                        val py = ((rawY % 1f) + 1f) % 1f * h
                        val px = s.xFraction * w + sway
                        val pt = Offset(px, py)
                        if (i % 3 == 0) primaryPts.add(pt) else whitePts.add(pt)
                    }
                    drawPoints(
                        points = primaryPts,
                        pointMode = PointMode.Points,
                        color = wallpaper.primaryGlow.copy(alpha = 0.55f),
                        strokeWidth = 4.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawPoints(
                        points = whitePts,
                        pointMode = PointMode.Points,
                        color = Color.White.copy(alpha = 0.48f),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
private fun AeroSkyBackground(
    wallpaper: WallpaperTheme,
    motionProfile: MotionProfile,
    showParticles: Boolean,
    pauseAnimations: Boolean,
    tiltFlow: StateFlow<Offset>,
    enableTiltParallax: Boolean,
    modifier: Modifier = Modifier,
) {
    val skyBrush = remember(wallpaper) {
        Brush.verticalGradient(
            colors = listOf(wallpaper.skyTop, wallpaper.skyMid, wallpaper.skyBottom),
        )
    }
    val backHillBrush = remember(wallpaper) {
        Brush.verticalGradient(
            colors = listOf(wallpaper.hillBack.copy(alpha = 0.85f), wallpaper.hillBack),
        )
    }
    val frontHillBrush = remember(wallpaper) {
        Brush.verticalGradient(
            colors = listOf(wallpaper.hillFront, Color(0xFF0E9F6E)),
        )
    }
    val glossBeamBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0x55FFFFFF), Color(0x18FFFFFF), Color.Transparent),
            start = Offset(0f, 0f),
            end = Offset(900f, 1100f),
        )
    }
    val backHillPath = remember { Path() }
    val frontHillPath = remember { Path() }

    Box(modifier = modifier.fillMaxSize().background(skyBrush)) {
        TiltParallaxLayer(
            tiltFlow = tiltFlow,
            enabled = enableTiltParallax,
            strengthX = 16f,
            strengthY = 12f,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                drawRect(brush = glossBeamBrush)

                drawCircle(
                    color = Color.White.copy(alpha = 0.30f),
                    radius = w.coerceAtLeast(h) * 0.24f,
                    center = Offset(w * 0.82f, h * 0.16f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f),
                    radius = w.coerceAtLeast(h) * 0.11f,
                    center = Offset(w * 0.82f, h * 0.16f),
                )

                drawCircle(color = Color.White.copy(alpha = 0.42f), radius = w * 0.13f, center = Offset(w * 0.18f, h * 0.22f))
                drawCircle(color = Color.White.copy(alpha = 0.38f), radius = w * 0.10f, center = Offset(w * 0.29f, h * 0.24f))
                drawCircle(color = Color.White.copy(alpha = 0.36f), radius = w * 0.11f, center = Offset(w * 0.62f, h * 0.30f))
                drawCircle(color = Color.White.copy(alpha = 0.32f), radius = w * 0.08f, center = Offset(w * 0.72f, h * 0.32f))

                backHillPath.reset()
                backHillPath.moveTo(0f, h * 0.76f)
                backHillPath.cubicTo(w * 0.28f, h * 0.63f, w * 0.62f, h * 0.82f, w, h * 0.68f)
                backHillPath.lineTo(w, h)
                backHillPath.lineTo(0f, h)
                backHillPath.close()
                drawPath(path = backHillPath, brush = backHillBrush)

                frontHillPath.reset()
                frontHillPath.moveTo(0f, h * 0.84f)
                frontHillPath.cubicTo(w * 0.32f, h * 0.92f, w * 0.65f, h * 0.71f, w, h * 0.82f)
                frontHillPath.lineTo(w, h)
                frontHillPath.lineTo(0f, h)
                frontHillPath.close()
                drawPath(path = frontHillPath, brush = frontHillBrush)

                drawLine(
                    color = Color.White.copy(alpha = 0.24f),
                    start = Offset(0f, h * 0.84f),
                    end = Offset(w, h * 0.82f),
                    strokeWidth = 2f,
                )
            }
        }

        if (showParticles && !pauseAnimations) {
            val count = if (motionProfile == MotionProfile.CALM) 8 else 14
            val bubbles = remember(count) {
                val rng = Random(2007)
                List(count) {
                    AmbientParticle(
                        xFraction = rng.nextFloat(),
                        yFraction = rng.nextFloat(),
                        radiusDp = 8f + rng.nextFloat() * 20f,
                        speed = 0.03f + rng.nextFloat() * 0.05f,
                        phase = rng.nextFloat() * (2 * PI).toFloat(),
                        depth = 0.5f + rng.nextFloat() * 0.6f,
                    )
                }
            }
            val speedScale = motionProfile.speedMultiplier
            val infinite = rememberInfiniteTransition(label = "aero_bubbles")
            val driftPhase by infinite.animateFloat(
                initialValue = 0f,
                targetValue = (2 * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = (26000f / speedScale).toInt().coerceAtLeast(12000),
                        easing = LinearEasing,
                    ),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "bubble_drift",
            )

            TiltParallaxLayer(
                tiltFlow = tiltFlow,
                enabled = enableTiltParallax,
                strengthX = 24f,
                strengthY = 16f,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val twoPi = (2 * PI).toFloat()
                    for (i in bubbles.indices) {
                        val b = bubbles[i]
                        val sway = sin(driftPhase * 1.4f + b.phase) * 20f * b.depth
                        val rawY = b.yFraction - (driftPhase / twoPi) * b.speed * 5f
                        val py = ((rawY % 1f) + 1f) % 1f * h
                        val px = b.xFraction * w + sway
                        val r = b.radiusDp * density * 0.45f
                        val c = Offset(px, py)
                        drawCircle(color = Color.White.copy(alpha = 0.16f), radius = r, center = c)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f),
                            radius = r,
                            center = c,
                            style = Stroke(width = 1.6f),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = r * 0.24f,
                            center = Offset(px - r * 0.34f, py - r * 0.34f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TiltParallaxLayer(
    tiltFlow: StateFlow<Offset>,
    enabled: Boolean,
    strengthX: Float,
    strengthY: Float,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        Box(modifier = Modifier.fillMaxSize()) { content() }
        return
    }
    val tilt by tiltFlow.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = tilt.x * strengthX
                translationY = tilt.y * strengthY
            },
    ) {
        content()
    }
}
