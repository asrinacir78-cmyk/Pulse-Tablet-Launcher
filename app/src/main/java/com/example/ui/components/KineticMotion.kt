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
import androidx.compose.foundation.layout.fillMaxSize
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
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassStrokeSubtle
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentBorder: Color = GlassStrokeSubtle,
    fillColor: Color = GlassFill,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.968f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "glass_press_scale",
    )
    val tiltX by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 3.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "glass_tilt_x",
    )

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentBorder.copy(alpha = (accentBorder.alpha * 1.45f).coerceAtMost(0.75f)),
            GlassStrokeSubtle.copy(alpha = 0.08f),
            accentBorder.copy(alpha = (accentBorder.alpha * 0.7f).coerceAtMost(0.45f)),
        ),
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = tiltX
                cameraDistance = 14f * density
            }
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        fillColor.copy(alpha = (fillColor.alpha + 0.08f).coerceAtMost(0.92f)),
                        fillColor.copy(alpha = (fillColor.alpha - 0.08f).coerceAtLeast(0.42f)),
                    ),
                ),
            )
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(color = Color.White.copy(alpha = 0.25f)),
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}

@Composable
fun StaggeredEntrance(
    index: Int,
    bounceFactor: Float = 0.65f,
    modifier: Modifier = Modifier,
    offsetY: Dp = 26.dp,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(14) * 38L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = bounceFactor.coerceIn(0.45f, 0.95f),
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            translationY = (1f - p) * offsetY.toPx()
            val s = 0.92f + 0.08f * p
            scaleX = s
            scaleY = s
        },
    ) {
        content()
    }
}

/**
 * Full-screen kinetic warp ring animation triggered when launching any app.
 */
@Composable
fun LaunchBurstOverlay(
    event: LaunchBurstEvent?,
    modifier: Modifier = Modifier,
) {
    if (event == null) return
    val progress = remember(event.id) { Animatable(0f) }
    LaunchedEffect(event.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        )
    }
    val p = progress.value

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = (p * 0.85f).coerceIn(0f, 0.85f))),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = size.maxDimension * 0.72f
            drawCircle(
                color = event.accentColor.copy(alpha = (1f - p) * 0.65f),
                radius = maxR * p,
                style = Stroke(width = (18f * (1f - p)).coerceAtLeast(2f)),
            )
            drawCircle(
                color = Color.White.copy(alpha = (1f - p) * 0.45f),
                radius = maxR * p * 0.65f,
                style = Stroke(width = (8f * (1f - p)).coerceAtLeast(1.5f)),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                val scale = 0.82f + 0.46f * p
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
                        .border(2.dp, event.accentColor.copy(alpha = 0.7f), RoundedCornerShape(24.dp)),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = event.label,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}
