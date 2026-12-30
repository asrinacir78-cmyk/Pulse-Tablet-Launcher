package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IslandMediaState
import com.example.data.IslandTimerState
import com.example.data.SystemTelemetry
import com.example.ui.Formatters
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NovaRose
import com.example.ui.theme.NovaTheme
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.sin

/**
 * Always-on-top in-app Dynamic Island capsule.
 * Adapts to Portrait & Landscape orientations and both Cosmic Dark & Frutiger Aero themes.
 * Shows live media playback state/controls (zero-permission AudioManager), charging, network,
 * CPU/RAM telemetry, clock, and an interactive countdown timer.
 */
@Composable
fun DynamicIslandOverlay(
    visible: Boolean,
    expanded: Boolean,
    isLandscape: Boolean,
    nowMillis: Long,
    is24Hour: Boolean,
    telemetry: SystemTelemetry,
    media: IslandMediaState,
    timer: IslandTimerState,
    accentColor: Color,
    onToggleExpanded: () -> Unit,
    onCollapse: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenMusicApp: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSelectTimerPreset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    BackHandler(enabled = expanded, onBack = onCollapse)

    val tokens = NovaTheme.tokens
    val topInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
    val capsuleShape = RoundedCornerShape(if (expanded) 28.dp else 26.dp)

    val pillBgBrush = remember(tokens.isAero, expanded) {
        if (tokens.isAero) {
            Brush.verticalGradient(
                listOf(
                    Color(0xEB073B5E),
                    Color(0xE80A4E7A),
                ),
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xF5070B16),
                    Color(0xF20D1426),
                ),
            )
        }
    }
    val borderBrush = remember(accentColor, media.isAudioPlaying, telemetry.isCharging, tokens.isAero) {
        val rim = when {
            media.isAudioPlaying -> accentColor
            telemetry.isCharging -> AuroraEmerald
            tokens.isAero -> Color.White.copy(alpha = 0.85f)
            else -> Color.White.copy(alpha = 0.28f)
        }
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (tokens.isAero) 0.9f else 0.45f), rim.copy(alpha = 0.72f)),
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle scrim behind expanded capsule so tapping outside collapses cleanly
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onCollapse,
                    ),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(topInsets)
                .padding(horizontal = if (isLandscape) 20.dp else 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .then(
                        if (expanded) {
                            Modifier
                                .fillMaxWidth()
                                .widthIn(max = if (isLandscape) 660.dp else 440.dp)
                        } else {
                            Modifier.widthIn(min = 210.dp, max = if (isLandscape) 420.dp else 330.dp)
                        },
                    )
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                    .clip(capsuleShape)
                    .background(pillBgBrush)
                    .border(width = if (tokens.isAero) 1.5.dp else 1.2.dp, brush = borderBrush, shape = capsuleShape)
                    .then(
                        if (!expanded) {
                            Modifier.clickable(onClick = onToggleExpanded)
                        } else {
                            Modifier
                        },
                    )
                    .testTag("dynamic_island_capsule"),
            ) {
                // Glossy top specular ribbon for Frutiger Aero or subtle sheen for Cosmic
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (expanded) 44.dp else 20.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (tokens.isAero) 0.28f else 0.10f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )

                AnimatedContent(
                    targetState = expanded,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "island_morph",
                ) { isOpen ->
                    if (!isOpen) {
                        CompactIslandContent(
                            nowMillis = nowMillis,
                            is24Hour = is24Hour,
                            telemetry = telemetry,
                            media = media,
                            timer = timer,
                            accentColor = accentColor,
                        )
                    } else {
                        ExpandedIslandContent(
                            isLandscape = isLandscape,
                            nowMillis = nowMillis,
                            is24Hour = is24Hour,
                            telemetry = telemetry,
                            media = media,
                            timer = timer,
                            accentColor = accentColor,
                            onCollapse = onCollapse,
                            onMediaPlayPause = onMediaPlayPause,
                            onMediaNext = onMediaNext,
                            onMediaPrevious = onMediaPrevious,
                            onVolumeChange = onVolumeChange,
                            onOpenMusicApp = onOpenMusicApp,
                            onToggleTimer = onToggleTimer,
                            onResetTimer = onResetTimer,
                            onSelectTimerPreset = onSelectTimerPreset,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactIslandContent(
    nowMillis: Long,
    is24Hour: Boolean,
    telemetry: SystemTelemetry,
    media: IslandMediaState,
    timer: IslandTimerState,
    accentColor: Color,
) {
    val (hour, min, _) = remember(nowMillis / 60_000L, is24Hour) {
        Formatters.formatClock(nowMillis, is24Hour)
    }

    Row(
        modifier = Modifier
            .height(44.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Left: Live equalizer when audio plays, else timer badge, else music dot
        when {
            media.isAudioPlaying -> {
                MiniEqualizerBars(color = accentColor, isAnimating = true)
            }
            timer.isRunning -> {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = "Zamanlayıcı",
                    tint = SolarAmber,
                    modifier = Modifier.size(16.dp),
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (telemetry.isCharging) AuroraEmerald else accentColor),
                )
            }
        }

        // Center: Priority live status text
        val centerText = when {
            timer.isRunning -> "⏱ ${timer.formatted()}"
            media.isAudioPlaying -> "Ses Çalıyor • ${media.outputLabel}"
            else -> "$hour:$min"
        }
        Text(
            text = centerText,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // Subtle divider dot
        Box(
            modifier = Modifier
                .size(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.4f)),
        )

        // Network indicator icon
        Icon(
            imageVector = if (telemetry.isNetworkConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
            contentDescription = if (telemetry.isNetworkConnected) "Bağlı" else "Çevrimdışı",
            tint = if (telemetry.isNetworkConnected) CyberCyan else NovaRose,
            modifier = Modifier.size(14.dp),
        )

        // Battery % + charging bolt
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = "Pil",
                tint = when {
                    telemetry.isCharging -> AuroraEmerald
                    telemetry.batteryPercent <= 20 -> NovaRose
                    else -> Color.White.copy(alpha = 0.85f)
                },
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = "%${telemetry.batteryPercent}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (telemetry.isCharging) AuroraEmerald else Color.White.copy(alpha = 0.92f),
            )
        }
    }
}

@Composable
private fun ExpandedIslandContent(
    isLandscape: Boolean,
    nowMillis: Long,
    is24Hour: Boolean,
    telemetry: SystemTelemetry,
    media: IslandMediaState,
    timer: IslandTimerState,
    accentColor: Color,
    onCollapse: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenMusicApp: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSelectTimerPreset: (Int) -> Unit,
) {
    val (hour, min, sec) = remember(nowMillis / 1000L, is24Hour) {
        Formatters.formatClock(nowMillis, is24Hour)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$hour:$min:$sec",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color.White,
            )
            Spacer(modifier = Modifier.width(10.dp))
            IslandStatusBadge(
                text = if (telemetry.isNetworkConnected) telemetry.networkType else "Çevrimdışı",
                color = if (telemetry.isNetworkConnected) CyberCyan else NovaRose,
            )
            Spacer(modifier = Modifier.width(6.dp))
            IslandStatusBadge(
                text = "%${telemetry.batteryPercent}${if (telemetry.isCharging) " ⚡" else ""}",
                color = if (telemetry.isCharging) AuroraEmerald else SolarAmber,
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = onCollapse,
                modifier = Modifier.testTag("island_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Küçült",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (isLandscape) {
            // Side-by-side sleek horizontal layout for landscape phones & tablets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IslandMediaPanel(
                    media = media,
                    accentColor = accentColor,
                    onPlayPause = onMediaPlayPause,
                    onNext = onMediaNext,
                    onPrevious = onMediaPrevious,
                    onVolumeChange = onVolumeChange,
                    onOpenMusicApp = onOpenMusicApp,
                    modifier = Modifier.weight(1.1f),
                )
                IslandSystemTimerPanel(
                    telemetry = telemetry,
                    timer = timer,
                    accentColor = accentColor,
                    onToggleTimer = onToggleTimer,
                    onResetTimer = onResetTimer,
                    onSelectPreset = onSelectTimerPreset,
                    modifier = Modifier.weight(0.95f),
                )
            }
        } else {
            IslandMediaPanel(
                media = media,
                accentColor = accentColor,
                onPlayPause = onMediaPlayPause,
                onNext = onMediaNext,
                onPrevious = onMediaPrevious,
                onVolumeChange = onVolumeChange,
                onOpenMusicApp = onOpenMusicApp,
                modifier = Modifier.fillMaxWidth(),
            )
            IslandSystemTimerPanel(
                telemetry = telemetry,
                timer = timer,
                accentColor = accentColor,
                onToggleTimer = onToggleTimer,
                onResetTimer = onResetTimer,
                onSelectPreset = onSelectTimerPreset,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun IslandMediaPanel(
    media: IslandMediaState,
    accentColor: Color,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenMusicApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center,
            ) {
                if (media.isAudioPlaying) {
                    MiniEqualizerBars(color = accentColor, isAnimating = true)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (media.isAudioPlaying) "Aktif Ses Oynatılıyor" else "Medya Denetleyicisi",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Çıkış: ${media.outputLabel} • Ses %${media.volumePercent}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
            IconButton(
                onClick = onOpenMusicApp,
                modifier = Modifier.testTag("island_open_music_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Müzik uygulamasını aç",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Playback transport buttons (48.dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("island_media_prev"),
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Önceki", tint = Color.White)
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .clickable(onClick = onPlayPause)
                    .testTag("island_media_play_pause"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (media.isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (media.isAudioPlaying) "Duraklat" else "Oynat",
                    tint = Color(0xFF04111D),
                    modifier = Modifier.size(26.dp),
                )
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("island_media_next"),
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Sonraki", tint = Color.White)
            }
        }

        // Live music volume control
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (media.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Ses düzeyi",
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Slider(
                value = media.volumePercent.toFloat(),
                onValueChange = { onVolumeChange(it.toInt()) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .testTag("island_volume_slider"),
            )
        }
    }
}

@Composable
private fun IslandSystemTimerPanel(
    telemetry: SystemTelemetry,
    timer: IslandTimerState,
    accentColor: Color,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSelectPreset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Quick Live Telemetry Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiniIslandStat(
                label = "RAM",
                value = "%${(telemetry.usedRamPercent * 100).toInt()}",
                color = CyberCyan,
                modifier = Modifier.weight(1f),
            )
            MiniIslandStat(
                label = "CPU",
                value = "%${(telemetry.cpuLoadEstimate * 100).toInt()}",
                color = SolarAmber,
                modifier = Modifier.weight(1f),
            )
            MiniIslandStat(
                label = "ISI",
                value = "${String.format("%.0f", telemetry.batteryTempCelsius)}°",
                color = AuroraEmerald,
                modifier = Modifier.weight(1f),
            )
        }

        // Built-in Live Timer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = SolarAmber,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = timer.formatted(),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = if (timer.isRunning) SolarAmber else Color.White,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onResetTimer,
                modifier = Modifier.testTag("island_timer_reset"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Sıfırla", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (timer.isRunning) NovaRose else AuroraEmerald)
                    .clickable(onClick = onToggleTimer)
                    .testTag("island_timer_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (timer.isRunning) "Durdur" else "Başlat",
                    tint = Color(0xFF04111D),
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Preset pills (48.dp min height for accessibility)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(5, 15, 25).forEach { mins ->
                val selected = timer.totalSeconds == mins * 60
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) accentColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f))
                        .border(
                            width = 1.dp,
                            color = if (selected) accentColor else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelectPreset(mins) }
                        .testTag("island_timer_preset_$mins"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${mins} dk",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniIslandStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = color,
        )
    }
}

@Composable
private fun IslandStatusBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.2f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

@Composable
private fun MiniEqualizerBars(
    color: Color,
    isAnimating: Boolean,
) {
    val phase = if (isAnimating) {
        val inf = rememberInfiniteTransition(label = "island_eq")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "eq_phase",
        )
        p
    } else {
        0f
    }

    Canvas(modifier = Modifier.size(width = 18.dp, height = 16.dp)) {
        val barW = 2.6.dp.toPx()
        val gap = (size.width - barW * 4f) / 3f
        val seeds = floatArrayOf(0f, 1.4f, 2.7f, 0.8f)
        for (i in 0..3) {
            val hFrac = 0.28f + 0.68f * ((sin(phase + seeds[i]) + 1f) * 0.5f)
            val barH = size.height * hFrac
            val x = i * (barW + gap)
            val y = (size.height - barH) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW, barW),
            )
        }
    }
}
