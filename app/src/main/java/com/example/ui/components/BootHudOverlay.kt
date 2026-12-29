package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

/**
 * Silky 60fps cinematic Boot HUD intro overlay:
 * - Single linear Animatable drives rings, scan line, wordmark, and status bar (zero jank).
 * - Tap anywhere to skip instantly.
 */
@Composable
fun BootHudOverlay(
    visible: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val progress = remember { Animatable(0f) }
    val ringBrush = remember(accentColor, secondaryColor) {
        Brush.sweepGradient(listOf(accentColor, secondaryColor, accentColor))
    }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1250, easing = LinearEasing),
        )
        onFinished()
    }

    val p = progress.value
    val fadeOut = if (p > 0.78f) ((1f - p) / 0.22f).coerceIn(0f, 1f) else 1f
    val ringProgress = (p / 0.74f).coerceIn(0f, 1f)
    val easedRing = FastOutSlowInEasing.transform(ringProgress)
    val stageLabel = when {
        p < 0.28f -> "ÇEKİRDEK BAŞLATILIYOR"
        p < 0.56f -> "TELEMETRİ & SENSÖRLER"
        p < 0.78f -> "UZAMSAL ARAYÜZ HAZIR"
        else -> "HOŞ GELDİN"
    }
    val pct = (ringProgress * 100).toInt().coerceIn(0, 100)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fadeOut }
            .background(VoidBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            )
            .testTag("boot_hud_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        // Lightweight single-pass HUD canvas: corner brackets, concentric rings, scan line
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cornerLen = 32.dp.toPx()
            val pad = 28.dp.toPx()
            val bracketColor = accentColor.copy(alpha = 0.55f * (1f - (1f - fadeOut) * 0.5f))
            val sw = 2.dp.toPx()

            // Corner HUD brackets
            drawLine(bracketColor, Offset(pad, pad), Offset(pad + cornerLen, pad), sw)
            drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + cornerLen), sw)
            drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad - cornerLen, pad), sw)
            drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + cornerLen), sw)
            drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + cornerLen, h - pad), sw)
            drawLine(bracketColor, Offset(pad, h - pad), Offset(pad, h - pad - cornerLen), sw)
            drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad - cornerLen, h - pad), sw)
            drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - cornerLen), sw)

            // Single gliding scan line
            val scanY = h * p
            drawLine(
                color = accentColor.copy(alpha = 0.45f * fadeOut),
                start = Offset(0f, scanY),
                end = Offset(w, scanY),
                strokeWidth = 2.dp.toPx(),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.25f * fadeOut),
                start = Offset(0f, scanY),
                end = Offset(w, scanY),
                strokeWidth = 1.dp.toPx(),
            )

            // Concentric geometric energy rings
            val outerR = 112.dp.toPx()
            val innerR = 88.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - outerR, center.y - outerR),
                size = Size(outerR * 2, outerR * 2),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawArc(
                brush = ringBrush,
                startAngle = -90f + easedRing * 120f,
                sweepAngle = easedRing * 360f,
                useCenter = false,
                topLeft = Offset(center.x - outerR, center.y - outerR),
                size = Size(outerR * 2, outerR * 2),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = secondaryColor.copy(alpha = 0.65f),
                startAngle = 180f - easedRing * 160f,
                sweepAngle = (easedRing * 260f).coerceAtLeast(12f),
                useCenter = false,
                topLeft = Offset(center.x - innerR, center.y - innerR),
                size = Size(innerR * 2, innerR * 2),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .graphicsLayer {
                    val s = 0.90f + 0.12f * easedRing
                    scaleX = s
                    scaleY = s
                }
                .padding(horizontal = 32.dp),
        ) {
            Text(
                text = "NOVADESK",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                letterSpacing = 6.sp,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (pct >= 100) AuroraEmerald else accentColor,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .width(200.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(easedRing)
                        .height(4.dp)
                        .background(
                            if (pct >= 100) AuroraEmerald else accentColor,
                        ),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stageLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (pct >= 100) AuroraEmerald else TextSecondary,
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Atlamak için dokun",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary.copy(alpha = 0.55f),
            )
        }
    }
}
