package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.LaunchBurstEvent
import com.example.ui.theme.NovaTheme
import kotlinx.coroutines.delay

/**
 * Adaptive glass surface card:
 * - Dark cosmic themes: deep translucent obsidian glass with subtle luminous border
 * - Frutiger Aero theme: glossy pearl-white gel glass with curved top specular reflection
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    accentBorder: Color = NovaTheme.tokens.cardAccentBorderDefault,
    fillColor: Color = NovaTheme.tokens.cardFill,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = NovaTheme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.974f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "glass_press_scale",
    )

    val borderBrush = remember(accentBorder, tokens.isAero) {
        Brush.verticalGradient(
            colors = listOf(
                tokens.cardBorderTop,
                accentBorder.copy(alpha = if (tokens.isAero) 0.72f else 0.55f),
                tokens.cardBorderBottom,
            ),
        )
    }
    val fillBrush = remember(fillColor, tokens.isAero) {
        Brush.verticalGradient(
            colors = if (tokens.isAero) {
                listOf(fillColor.copy(alpha = 0.88f), fillColor.copy(alpha = 0.68f))
            } else {
                listOf(fillColor.copy(alpha = 0.92f), fillColor.copy(alpha = 0.78f))
            },
        )
    }
    val topGlossBrush = remember(tokens.isAero) {
        Brush.verticalGradient(
            colors = listOf(tokens.topGlossTop, tokens.topGlossMid, Color.Transparent),
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fillBrush)
            .border(width = if (tokens.isAero) 1.4.dp else 1.dp, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(
                            color = if (tokens.isAero) Color(0x440284C7) else Color(0x4438BDF8),
                        ),
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(if (tokens.isAero) 0.40f else 0.28f)
                .background(topGlossBrush),
        )
        Box(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun StaggeredEntrance(
    index: Int,
    bounceFactor: Float = 0.65f,
    modifier: Modifier = Modifier,
    offsetY: Dp = 14.dp,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val waitMs = (index.coerceAtMost(6) * 18L)
        if (waitMs > 0L) delay(waitMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p
            translationY = (1f - p) * offsetY.toPx()
        },
    ) {
        content()
    }
}

/**
 * Adaptive warp ring overlay when launching any app (dark cosmic burst vs sunlit Aero water ring).
 */
@Composable
fun LaunchBurstOverlay(
    event: LaunchBurstEvent?,
    modifier: Modifier = Modifier,
) {
    if (event == null) return
    val tokens = NovaTheme.tokens
    val progress = remember(event.id) { Animatable(0f) }
    LaunchedEffect(event.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        )
    }
    val p = progress.value

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.launchBurstVeil.copy(alpha = (p * 0.86f).coerceIn(0f, 0.86f))),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = size.maxDimension * 0.70f
            drawCircle(
                color = event.accentColor.copy(alpha = (1f - p) * 0.65f),
                radius = maxR * p,
                style = Stroke(width = (18f * (1f - p)).coerceAtLeast(2f)),
            )
            drawCircle(
                color = Color.White.copy(alpha = (1f - p) * 0.85f),
                radius = maxR * p * 0.62f,
                style = Stroke(width = (9f * (1f - p)).coerceAtLeast(1.5f)),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                val scale = 0.84f + 0.42f * p
                scaleX = scale
                scaleY = scale
                alpha = if (p < 0.7f) 1f else ((1f - p) / 0.3f).coerceIn(0f, 1f)
            },
        ) {
            event.icon?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = event.label,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(2.5.dp, if (tokens.isAero) Color.White else event.accentColor, RoundedCornerShape(24.dp)),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = event.label,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}
