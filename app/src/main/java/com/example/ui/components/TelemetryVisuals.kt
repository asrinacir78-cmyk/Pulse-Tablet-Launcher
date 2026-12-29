package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UsageAppEntry
import com.example.ui.Formatters
import com.example.ui.theme.ElectricIris
import com.example.ui.theme.NovaTheme
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HeroClockWidget(
    nowMillis: Long,
    is24Hour: Boolean,
    accentColor: Color,
    secondaryAccent: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = NovaTheme.tokens
    val (hour, min, sec) = remember(nowMillis / 1000L, is24Hour) {
        Formatters.formatClock(nowMillis, is24Hour)
    }
    val dateStr = remember(nowMillis / 60_000L) {
        Formatters.formatFullDateTr(nowMillis)
    }
    val greeting = remember(nowMillis / 60_000L) {
        Formatters.formatGreeting(nowMillis)
    }
    val secValue = sec.toIntOrNull() ?: 0
    val targetSweep = (secValue / 60f) * 360f
    // Snap cleanly at 0 so the arc never rewinds backwards 360 degrees
    val secSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = if (secValue == 0) tween(0) else tween(180, easing = FastOutSlowInEasing),
        label = "sec_sweep",
    )
    val arcBrush = remember(accentColor, secondaryAccent) {
        Brush.sweepGradient(listOf(accentColor, secondaryAccent, accentColor))
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 4.dp.toPx()
                val pad = strokeW * 1.2f
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                drawArc(
                    color = accentColor.copy(alpha = 0.16f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW),
                )
                drawArc(
                    brush = arcBrush,
                    startAngle = -90f,
                    sweepAngle = secSweep,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                val angleRad = Math.toRadians((secSweep - 90f).toDouble())
                val r = arcSize.width / 2f
                val tip = Offset(
                    center.x + (r * cos(angleRad)).toFloat(),
                    center.y + (r * sin(angleRad)).toFloat(),
                )
                drawCircle(color = accentColor.copy(alpha = 0.35f), radius = 6.dp.toPx(), center = tip)
                drawCircle(color = Color.White, radius = 2.8.dp.toPx(), center = tip)
            }
            Text(
                text = sec,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = accentColor,
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = greeting.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedClockDigits(value = hour, color = tokens.textPrimary)
                Text(
                    text = ":",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 48.sp,
                    color = accentColor.copy(alpha = if (secValue % 2 == 0) 0.95f else 0.35f),
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
                AnimatedClockDigits(value = min, color = tokens.textPrimary)
            }
            Text(
                text = dateStr,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AnimatedClockDigits(value: String, color: Color) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            (slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(180)))
                .togetherWith(
                    slideOutVertically(tween(160)) { -it / 2 } + fadeOut(tween(120)),
                )
                .using(SizeTransform(clip = false))
        },
        label = "clock_digit",
    ) { text ->
        Text(
            text = text,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 52.sp,
            lineHeight = 56.sp,
            letterSpacing = (-1.5).sp,
            color = color,
        )
    }
}

/**
 * Hardware-accelerated arc gauge with ZERO Canvas.clipPath() software mask fallback.
 * Optional liquid fill uses a native CircleShape clip + gentle GPU-composited breathing translation.
 */
@Composable
fun LiquidArcGauge(
    label: String,
    valueText: String,
    subText: String,
    progress: Float,
    accentColor: Color,
    secondaryAccent: Color = accentColor,
    sizeDp: Dp = 104.dp,
    showLiquidWave: Boolean = false,
    isCharging: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tokens = NovaTheme.tokens
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "gauge_progress",
    )

    val arcBrush = remember(accentColor, secondaryAccent) {
        Brush.sweepGradient(listOf(accentColor, secondaryAccent, accentColor))
    }
    val fillBrush = remember(accentColor, secondaryAccent) {
        Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.28f),
                secondaryAccent.copy(alpha = 0.10f),
            ),
        )
    }

    // Pre-allocated seeds & point buffer for rising charging sparks (#156)
    val sparkSeeds = remember {
        floatArrayOf(
            0.08f, 0.21f, 0.34f, 0.47f, 0.59f,
            0.71f, 0.83f, 0.94f, 0.16f, 0.64f,
        )
    }
    val sparkBuffer = remember { ArrayList<Offset>(10) }
    val brightSparkBuffer = remember { ArrayList<Offset>(10) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(sizeDp),
            contentAlignment = Alignment.Center,
        ) {
            if (showLiquidWave) {
                val infinite = rememberInfiniteTransition(label = "battery_breath")
                val breath by infinite.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2800, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "breath",
                )
                Box(
                    modifier = Modifier
                        .size(sizeDp - 18.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(animatedProgress.coerceIn(0.08f, 1f))
                            .graphicsLayer {
                                alpha = 0.72f + 0.28f * breath
                                translationY = (breath - 0.5f) * 6f
                            }
                            .background(fillBrush),
                    )
                }
            }

            // Rising charging energy sparks — single batched GPU drawPoints, active ONLY when charging
            val sparkProgress = if (isCharging) {
                val chargeAnim = rememberInfiniteTransition(label = "charging_sparks")
                val t by chargeAnim.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1900, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "spark_phase",
                )
                t
            } else {
                0f
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 7.dp.toPx()
                val pad = strokeW * 1.15f
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                val ringRadius = arcSize.minDimension / 2f

                // Soft charging energy halo around the battery ring
                if (isCharging) {
                    val pulseAlpha = 0.14f + 0.16f * sin(sparkProgress * 2.0 * Math.PI).toFloat().coerceAtLeast(0f)
                    drawCircle(
                        color = accentColor.copy(alpha = pulseAlpha),
                        radius = ringRadius + 4.dp.toPx(),
                        center = center,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }

                drawArc(
                    color = accentColor.copy(alpha = 0.15f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                val sweep = 270f * animatedProgress
                drawArc(
                    brush = arcBrush,
                    startAngle = 135f,
                    sweepAngle = sweep.coerceAtLeast(2f),
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )

                val tipRad = Math.toRadians((135f + sweep).toDouble())
                val tip = Offset(
                    center.x + (ringRadius * cos(tipRad)).toFloat(),
                    center.y + (ringRadius * sin(tipRad)).toFloat(),
                )
                drawCircle(color = accentColor.copy(alpha = 0.35f), radius = 6.dp.toPx(), center = tip)
                drawCircle(color = Color.White, radius = 2.8.dp.toPx(), center = tip)

                if (isCharging) {
                    sparkBuffer.clear()
                    brightSparkBuffer.clear()
                    val halfSpan = ringRadius * 0.96f
                    val travelH = size.height * 0.92f
                    val baseY = size.height * 0.94f
                    for (i in sparkSeeds.indices) {
                        val seed = sparkSeeds[i]
                        val life = (sparkProgress + seed) % 1f
                        val spread = (seed - 0.5f) * 2f
                        // Gently sway outward around the ring contour as sparks rise
                        val sway = sin((life * 2.5 + seed * 6.0) * Math.PI).toFloat() * 4.dp.toPx()
                        val x = center.x + spread * halfSpan + sway
                        val y = baseY - life * travelH
                        val pt = Offset(x, y)
                        if (i % 2 == 0) {
                            sparkBuffer.add(pt)
                        } else {
                            brightSparkBuffer.add(pt)
                        }
                    }
                    // Two lightweight batched drawPoints calls for layered depth
                    val glowAlpha = 0.45f + 0.35f * sin(sparkProgress * Math.PI).toFloat()
                    drawPoints(
                        points = sparkBuffer,
                        pointMode = PointMode.Points,
                        color = accentColor.copy(alpha = glowAlpha),
                        strokeWidth = 5.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawPoints(
                        points = brightSparkBuffer,
                        pointMode = PointMode.Points,
                        color = Color.White.copy(alpha = 0.72f),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = tokens.textPrimary,
                )
                Text(
                    text = if (isCharging) "⚡ $label" else label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subText,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun OscilloscopeChart(
    samples: List<Float>,
    accentColor: Color,
    secondarySamples: List<Float> = emptyList(),
    secondaryColor: Color = ElectricIris,
    maxValueOverride: Float? = null,
    heightDp: Dp = 110.dp,
    modifier: Modifier = Modifier,
) {
    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val primaryFill = remember(accentColor) {
        Brush.verticalGradient(colors = listOf(accentColor.copy(alpha = 0.30f), Color.Transparent))
    }
    val secondaryFill = remember(secondaryColor) {
        Brush.verticalGradient(colors = listOf(secondaryColor.copy(alpha = 0.24f), Color.Transparent))
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp),
    ) {
        val w = size.width
        val h = size.height
        val gridLines = 4
        for (i in 0..gridLines) {
            val y = (h / gridLines) * i
            drawLine(
                color = accentColor.copy(alpha = 0.14f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val combinedMax = maxValueOverride ?: maxOf(
            samples.maxOrNull() ?: 1f,
            secondarySamples.maxOrNull() ?: 0f,
            1f,
        )

        fun drawStream(data: List<Float>, color: Color, fillBrush: Brush, drawDot: Boolean) {
            if (data.size < 2) return
            val stepX = w / (data.size - 1).coerceAtLeast(1)
            linePath.reset()
            fillPath.reset()
            var lastPt = Offset.Zero

            for (idx in data.indices) {
                val norm = (data[idx] / combinedMax).coerceIn(0f, 1f)
                val x = idx * stepX
                val y = h - 8.dp.toPx() - norm * (h - 18.dp.toPx())
                val pt = Offset(x, y)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    val midX = (lastPt.x + x) / 2f
                    linePath.cubicTo(midX, lastPt.y, midX, y, x, y)
                    fillPath.cubicTo(midX, lastPt.y, midX, y, x, y)
                }
                lastPt = pt
            }
            fillPath.lineTo(lastPt.x, h)
            fillPath.close()

            drawPath(path = fillPath, brush = fillBrush)
            drawPath(
                path = linePath,
                color = color,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
            )
            if (drawDot) {
                drawCircle(color = color.copy(alpha = 0.35f), radius = 7.dp.toPx(), center = lastPt)
                drawCircle(color = Color.White, radius = 3.2.dp.toPx(), center = lastPt)
            }
        }

        if (secondarySamples.size >= 2) {
            drawStream(secondarySamples, secondaryColor, secondaryFill, drawDot = false)
        }
        if (samples.size >= 2) {
            drawStream(samples, accentColor, primaryFill, drawDot = true)
        }
    }
}

@Composable
fun OrbitalUsageRing(
    entries: List<UsageAppEntry>,
    modifier: Modifier = Modifier,
) {
    if (entries.isEmpty()) return
    val tokens = NovaTheme.tokens
    val top = remember(entries) { entries.take(6) }
    var selectedIdx by remember { mutableIntStateOf(0) }
    val active = top.getOrElse(selectedIdx) { top.first() }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier.size(148.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseStroke = 14.dp.toPx()
                val pad = 16.dp.toPx()
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                var startAngle = -90f
                val totalShare = top.sumOf { it.shareFraction.toDouble() }.toFloat().coerceAtLeast(0.01f)

                top.forEachIndexed { idx, entry ->
                    val sweep = (entry.shareFraction / totalShare) * 360f
                    val isSelected = idx == selectedIdx
                    drawArc(
                        color = entry.accentColor.copy(alpha = if (isSelected) 1f else 0.5f),
                        startAngle = startAngle,
                        sweepAngle = (sweep - 4f).coerceAtLeast(2f),
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(
                            width = if (isSelected) baseStroke + 5.dp.toPx() else baseStroke,
                            cap = StrokeCap.Round,
                        ),
                    )
                    startAngle += sweep
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Text(
                    text = Formatters.formatDuration(active.screenTimeMillis),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = active.accentColor,
                )
                Text(
                    text = active.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            top.forEachIndexed { idx, entry ->
                val isSelected = idx == selectedIdx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) entry.accentColor.copy(alpha = 0.16f) else Color.Transparent,
                        )
                        .clickable { selectedIdx = idx }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(entry.accentColor),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (isSelected) tokens.textPrimary else tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${(entry.shareFraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) entry.accentColor else tokens.textTertiary,
                    )
                }
            }
        }
    }
}
