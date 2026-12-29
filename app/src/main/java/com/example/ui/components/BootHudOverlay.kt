package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.ui.theme.AeroLime
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Silky 60fps Frutiger Aero Boot HUD opening:
 * Luminous azure-to-emerald sky, glossy pearl water rings, gliding light beam, and crisp progress pill.
 */
@Composable
fun BootHudOverlay(
    visible: Boolean,
    isAero: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val progress = remember { Animatable(0f) }
    val bgBrush = remember(isAero) {
        if (isAero) {
            Brush.verticalGradient(
                listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFF4CC93B)),
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0xFF040712), Color(0xFF0B142C), Color(0xFF050814)),
            )
        }
    }
    val ringBrush = remember(isAero, accentColor, secondaryColor) {
        if (isAero) {
            Brush.sweepGradient(listOf(Color.White, Color(0xFFA7F3D0), Color.White))
        } else {
            Brush.sweepGradient(listOf(accentColor, secondaryColor, accentColor))
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1200, easing = LinearEasing),
        )
        onFinished()
    }

    val p = progress.value
    val fadeOut = if (p > 0.78f) ((1f - p) / 0.22f).coerceIn(0f, 1f) else 1f
    val ringProgress = (p / 0.74f).coerceIn(0f, 1f)
    val easedRing = FastOutSlowInEasing.transform(ringProgress)
    val stageLabel = when {
        p < 0.28f -> if (isAero) "AERO ÇEKİRDEK BAŞLATILIYOR" else "ÇEKİRDEK BAŞLATILIYOR"
        p < 0.56f -> "TELEMETRİ & SENSÖRLER"
        p < 0.78f -> if (isAero) "KRİSTAL MASAÜSTÜ HAZIR" else "MASAÜSTÜ HAZIR"
        else -> "HOŞ GELDİN"
    }
    val pct = (ringProgress * 100).toInt().coerceIn(0, 100)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fadeOut }
            .background(bgBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            )
            .testTag("boot_hud_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft glossy white sun orb
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = w.coerceAtLeast(h) * 0.34f,
                center = Offset(center.x, center.y - 30.dp.toPx()),
            )

            // Gliding crystal light scan line
            val scanY = h * p
            drawLine(
                color = Color.White.copy(alpha = 0.58f * fadeOut),
                start = Offset(0f, scanY),
                end = Offset(w, scanY),
                strokeWidth = 3.dp.toPx(),
            )

            // Concentric pearl water rings
            val outerR = 116.dp.toPx()
            val innerR = 92.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.28f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - outerR, center.y - outerR),
                size = Size(outerR * 2, outerR * 2),
                style = Stroke(width = 2.5.dp.toPx()),
            )
            drawArc(
                brush = ringBrush,
                startAngle = -90f + easedRing * 120f,
                sweepAngle = easedRing * 360f,
                useCenter = false,
                topLeft = Offset(center.x - outerR, center.y - outerR),
                size = Size(outerR * 2, outerR * 2),
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = Color.White.copy(alpha = 0.72f),
                startAngle = 180f - easedRing * 160f,
                sweepAngle = (easedRing * 250f).coerceAtLeast(16f),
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
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .width(210.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.28f))
                    .border(1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(6.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(easedRing)
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (pct >= 100) {
                                if (isAero) AeroLime else accentColor
                            } else {
                                if (isAero) Color.White else accentColor
                            },
                        ),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stageLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.95f),
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Atlamak için dokun",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f),
            )
        }
    }
}
