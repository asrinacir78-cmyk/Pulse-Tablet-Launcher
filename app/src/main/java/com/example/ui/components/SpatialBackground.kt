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
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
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
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

private data class StarPoint(
    val xFraction: Float,
    val yFraction: Float,
    val speed: Float,
    val phase: Float,
    val depth: Float,
)

/**
 * Ultra-lightweight GPU wallpaper backdrop:
 * - Static full-bleed wallpaper stays un-recomposed while tilt parallax updates solely via graphicsLayer.
 * - Particles draw in a single batched GPU drawPoints() call and pause cleanly during active pager drags.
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
        TiltParallaxLayer(
            tiltFlow = tiltFlow,
            enabled = enableTiltParallax,
            strengthX = 18f,
            strengthY = 14f,
        ) {
            Crossfade(
                targetState = wallpaper,
                animationSpec = tween(durationMillis = 480),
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
                            scaleX = 1.07f
                            scaleY = 1.07f
                        },
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBrush),
        )

        if (showParticles && !pauseAnimations) {
            val count = if (motionProfile == MotionProfile.CALM) 12 else 22
            val stars = remember(count) {
                val rng = Random(42)
                List(count) {
                    StarPoint(
                        xFraction = rng.nextFloat(),
                        yFraction = rng.nextFloat(),
                        speed = 0.01f + rng.nextFloat() * 0.02f,
                        phase = rng.nextFloat() * (2 * PI).toFloat(),
                        depth = 0.5f + rng.nextFloat() * 0.6f,
                    )
                }
            }
            val ptsBuffer = remember(count) { ArrayList<Offset>(count) }
            val speedScale = motionProfile.speedMultiplier
            val infinite = rememberInfiniteTransition(label = "stars")
            val driftPhase by infinite.animateFloat(
                initialValue = 0f,
                targetValue = (2 * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = (34000f / speedScale).toInt().coerceAtLeast(16000),
                        easing = LinearEasing,
                    ),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "drift",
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
                    ptsBuffer.clear()
                    for (i in stars.indices) {
                        val s = stars[i]
                        val dx = sin(driftPhase + s.phase) * 14f * s.depth
                        val rawY = s.yFraction - (driftPhase / twoPi) * s.speed * 7f
                        val dy = rawY - floor(rawY)
                        ptsBuffer.add(Offset(s.xFraction * w + dx, dy * h))
                    }
                    // Single batched GPU call!
                    drawPoints(
                        points = ptsBuffer,
                        pointMode = PointMode.Points,
                        color = wallpaper.primaryGlow.copy(alpha = 0.45f),
                        strokeWidth = 4.2f,
                        cap = StrokeCap.Round,
                    )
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
