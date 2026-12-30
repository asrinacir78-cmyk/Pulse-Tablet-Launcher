package com.example.ui.components

import android.os.SystemClock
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
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.island.AudioOutputType
import com.example.island.DynamicIslandSnapshot
import com.example.island.IslandBannerKind
import com.example.island.IslandNotificationItem
import com.example.island.IslandPanelTab
import com.example.island.IslandStopwatchModel
import com.example.island.IslandTimerModel
import com.example.island.LiveMediaState
import com.example.island.RingerState
import com.example.ui.Formatters
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NovaRose
import com.example.ui.theme.NovaTheme
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.sin

/**
 * Authentic iPhone-style Dynamic Island inside NovaDesk.
 * Supports Portrait & Landscape (2-column wide capsule), Cosmic Dark & Frutiger Aero themes.
 * Zero telemetry/stats: strictly Media (album art + scrubber), Live Activities (timer & stopwatch),
 * Live Notifications & Calls, Charging/Ringer/Torch banners, and Quick Controls.
 */
@Composable
fun DynamicIslandOverlay(
    visible: Boolean,
    expanded: Boolean,
    isLandscape: Boolean,
    nowMillis: Long,
    is24Hour: Boolean,
    snapshot: DynamicIslandSnapshot,
    accentColor: Color,
    onToggleExpanded: () -> Unit,
    onCollapse: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onMediaSeek: (Long) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenMusicApp: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSelectTimerPreset: (Int) -> Unit,
    onToggleStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onOpenNotification: (IslandNotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearNotifications: () -> Unit,
    onToggleTorch: () -> Unit,
    onCycleRinger: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onToggleSystemOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    BackHandler(enabled = expanded, onBack = onCollapse)

    val tokens = NovaTheme.tokens
    var activeTab by remember { mutableStateOf(IslandPanelTab.MEDIA) }
    val topInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
    val capsuleShape = RoundedCornerShape(if (expanded) 32.dp else 26.dp)

    val pillBgBrush = remember(tokens.isAero, expanded) {
        if (tokens.isAero) {
            Brush.verticalGradient(
                listOf(Color(0xF2042B47), Color(0xEE084670)),
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0xFA000000), Color(0xF508090D)),
            )
        }
    }
    val borderBrush = remember(
        accentColor,
        snapshot.media.isPlaying,
        snapshot.activeCall != null,
        snapshot.isCharging,
        snapshot.isTorchOn,
        tokens.isAero,
    ) {
        val rim = when {
            snapshot.activeCall != null -> AuroraEmerald
            snapshot.media.isPlaying -> accentColor
            snapshot.isTorchOn -> SolarAmber
            snapshot.isCharging -> AuroraEmerald
            tokens.isAero -> Color.White.copy(alpha = 0.85f)
            else -> Color.White.copy(alpha = 0.22f)
        }
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (tokens.isAero) 0.85f else 0.34f),
                rim.copy(alpha = 0.72f),
            ),
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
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
                                .widthIn(max = if (isLandscape) 690.dp else 440.dp)
                        } else {
                            Modifier.widthIn(min = 196.dp, max = if (isLandscape) 420.dp else 330.dp)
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
                    .border(
                        width = if (tokens.isAero) 1.5.dp else 1.dp,
                        brush = borderBrush,
                        shape = capsuleShape,
                    )
                    .then(
                        if (!expanded) Modifier.clickable(onClick = onToggleExpanded) else Modifier,
                    )
                    .testTag("dynamic_island_capsule"),
            ) {
                // Glossy top specular edge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (expanded) 40.dp else 18.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (tokens.isAero) 0.28f else 0.08f),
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
                        CompactIslandPill(
                            nowMillis = nowMillis,
                            is24Hour = is24Hour,
                            snapshot = snapshot,
                            accentColor = accentColor,
                        )
                    } else {
                        ExpandedIslandCard(
                            isLandscape = isLandscape,
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            nowMillis = nowMillis,
                            is24Hour = is24Hour,
                            snapshot = snapshot,
                            accentColor = accentColor,
                            onCollapse = onCollapse,
                            onMediaPlayPause = onMediaPlayPause,
                            onMediaNext = onMediaNext,
                            onMediaPrevious = onMediaPrevious,
                            onMediaSeek = onMediaSeek,
                            onVolumeChange = onVolumeChange,
                            onOpenMusicApp = onOpenMusicApp,
                            onToggleTimer = onToggleTimer,
                            onResetTimer = onResetTimer,
                            onSelectTimerPreset = onSelectTimerPreset,
                            onToggleStopwatch = onToggleStopwatch,
                            onLapStopwatch = onLapStopwatch,
                            onResetStopwatch = onResetStopwatch,
                            onOpenNotification = onOpenNotification,
                            onDismissNotification = onDismissNotification,
                            onClearNotifications = onClearNotifications,
                            onToggleTorch = onToggleTorch,
                            onCycleRinger = onCycleRinger,
                            onOpenCamera = onOpenCamera,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                            onToggleSystemOverlay = onToggleSystemOverlay,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactIslandPill(
    nowMillis: Long,
    is24Hour: Boolean,
    snapshot: DynamicIslandSnapshot,
    accentColor: Color,
) {
    val (hour, min, _) = remember(nowMillis / 60_000L, is24Hour) {
        Formatters.formatClock(nowMillis, is24Hour)
    }
    val banner = snapshot.banner
    val media = snapshot.media

    Row(
        modifier = Modifier
            .height(42.dp)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        when {
            snapshot.activeCall != null -> {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(AuroraEmerald),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Call,
                        contentDescription = "Gelen arama",
                        tint = Color(0xFF03190E),
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = snapshot.activeCall.title.ifBlank { "Gelen Arama" },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                MiniEqualizerBars(color = AuroraEmerald, isAnimating = true)
            }

            banner.kind != IslandBannerKind.NONE -> {
                val badgeColor = when (banner.kind) {
                    IslandBannerKind.CHARGING -> AuroraEmerald
                    IslandBannerKind.RINGER -> SolarAmber
                    IslandBannerKind.TORCH -> Color(0xFFFDE047)
                    IslandBannerKind.TIMER_DONE -> NovaRose
                    else -> accentColor
                }
                val iconBmp = remember(banner.icon) { banner.icon?.asImageBitmap() }
                if (iconBmp != null) {
                    Image(
                        bitmap = iconBmp,
                        contentDescription = banner.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when (banner.kind) {
                                IslandBannerKind.CHARGING -> Icons.Rounded.BatteryChargingFull
                                IslandBannerKind.RINGER -> ringerIcon(snapshot.ringerState)
                                IslandBannerKind.TORCH -> if (snapshot.isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff
                                IslandBannerKind.TIMER_DONE -> Icons.Rounded.Timer
                                else -> Icons.Rounded.NotificationsActive
                            },
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = banner.title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (banner.subtitle.isNotBlank()) {
                        Text(
                            text = banner.subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            media.isPlaying -> {
                val artBmp = remember(media.albumArt) { media.albumArt?.asImageBitmap() }
                if (artBmp != null) {
                    Image(
                        bitmap = artBmp,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(accentColor.copy(alpha = 0.26f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                    }
                }
                Text(
                    text = media.title.ifBlank { "Ses Çalıyor" },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                MiniEqualizerBars(color = accentColor, isAnimating = true)
            }

            snapshot.timer.isRunning -> {
                Icon(Icons.Rounded.Timer, contentDescription = "Zamanlayıcı", tint = SolarAmber, modifier = Modifier.size(16.dp))
                Text(
                    text = snapshot.timer.formatted(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    ),
                    color = SolarAmber,
                )
            }

            snapshot.stopwatch.isRunning -> {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(CyberCyan),
                )
                Text(
                    text = snapshot.stopwatch.formatted(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    ),
                    color = CyberCyan,
                )
            }

            else -> {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (snapshot.isCharging) AuroraEmerald else accentColor),
                )
                Text(
                    text = "$hour:$min",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    ),
                    color = Color.White,
                )
                if (snapshot.isTorchOn) {
                    Icon(Icons.Rounded.FlashlightOn, contentDescription = "Fener açık", tint = Color(0xFFFDE047), modifier = Modifier.size(14.dp))
                }
                if (snapshot.ringerState != RingerState.NORMAL) {
                    Icon(
                        imageVector = ringerIcon(snapshot.ringerState),
                        contentDescription = snapshot.ringerState.label,
                        tint = SolarAmber,
                        modifier = Modifier.size(14.dp),
                    )
                }
                if (snapshot.notifications.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NovaRose.copy(alpha = 0.9f))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "${snapshot.notifications.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (snapshot.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Pil",
                        tint = when {
                            snapshot.isCharging -> AuroraEmerald
                            snapshot.batteryPercent <= 20 -> NovaRose
                            else -> Color.White.copy(alpha = 0.85f)
                        },
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "%${snapshot.batteryPercent}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (snapshot.isCharging) AuroraEmerald else Color.White.copy(alpha = 0.9f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedIslandCard(
    isLandscape: Boolean,
    activeTab: IslandPanelTab,
    onSelectTab: (IslandPanelTab) -> Unit,
    nowMillis: Long,
    is24Hour: Boolean,
    snapshot: DynamicIslandSnapshot,
    accentColor: Color,
    onCollapse: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onMediaSeek: (Long) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenMusicApp: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSelectTimerPreset: (Int) -> Unit,
    onToggleStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onOpenNotification: (IslandNotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearNotifications: () -> Unit,
    onToggleTorch: () -> Unit,
    onCycleRinger: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onToggleSystemOverlay: () -> Unit,
) {
    val (hour, min, _) = remember(nowMillis / 60_000L, is24Hour) {
        Formatters.formatClock(nowMillis, is24Hour)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$hour:$min",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.White,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background((if (snapshot.isCharging) AuroraEmerald else SolarAmber).copy(alpha = 0.2f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "%${snapshot.batteryPercent}${if (snapshot.isCharging) " ⚡" else ""}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (snapshot.isCharging) AuroraEmerald else SolarAmber,
                )
            }
            if (!snapshot.hasNotificationAccess) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(NovaRose.copy(alpha = 0.22f))
                        .clickable(onClick = onOpenNotificationAccess)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "İzin Gerekli",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = NovaRose,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = onCollapse,
                modifier = Modifier.testTag("island_close_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Küçült", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
            }
        }

        if (isLandscape) {
            // Wide side-by-side Landscape layout: Music always visible on left + tabbed Activities/Alerts/Controls on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MediaCardSection(
                    media = snapshot.media,
                    hasNotificationAccess = snapshot.hasNotificationAccess,
                    accentColor = accentColor,
                    onPlayPause = onMediaPlayPause,
                    onNext = onMediaNext,
                    onPrevious = onMediaPrevious,
                    onSeek = onMediaSeek,
                    onVolumeChange = onVolumeChange,
                    onOpenMusicApp = onOpenMusicApp,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    modifier = Modifier.weight(1.08f),
                )
                Column(
                    modifier = Modifier.weight(1.0f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IslandTabsBar(
                        tabs = listOf(IslandPanelTab.ACTIVITY, IslandPanelTab.ALERTS, IslandPanelTab.CONTROLS),
                        selected = if (activeTab == IslandPanelTab.MEDIA) IslandPanelTab.ACTIVITY else activeTab,
                        alertCount = snapshot.notifications.size,
                        accentColor = accentColor,
                        onSelect = onSelectTab,
                    )
                    when (if (activeTab == IslandPanelTab.MEDIA) IslandPanelTab.ACTIVITY else activeTab) {
                        IslandPanelTab.ACTIVITY -> LiveActivitiesSection(
                            timer = snapshot.timer,
                            stopwatch = snapshot.stopwatch,
                            accentColor = accentColor,
                            onToggleTimer = onToggleTimer,
                            onResetTimer = onResetTimer,
                            onSelectTimerPreset = onSelectTimerPreset,
                            onToggleStopwatch = onToggleStopwatch,
                            onLapStopwatch = onLapStopwatch,
                            onResetStopwatch = onResetStopwatch,
                        )
                        IslandPanelTab.ALERTS -> AlertsSection(
                            notifications = snapshot.notifications,
                            hasNotificationAccess = snapshot.hasNotificationAccess,
                            onOpenNotification = onOpenNotification,
                            onDismissNotification = onDismissNotification,
                            onClearNotifications = onClearNotifications,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                        )
                        else -> QuickControlsSection(
                            snapshot = snapshot,
                            accentColor = accentColor,
                            onToggleTorch = onToggleTorch,
                            onCycleRinger = onCycleRinger,
                            onOpenCamera = onOpenCamera,
                            onOpenMusicApp = onOpenMusicApp,
                            onToggleSystemOverlay = onToggleSystemOverlay,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                        )
                    }
                }
            }
        } else {
            IslandTabsBar(
                tabs = IslandPanelTab.entries,
                selected = activeTab,
                alertCount = snapshot.notifications.size,
                accentColor = accentColor,
                onSelect = onSelectTab,
            )
            when (activeTab) {
                IslandPanelTab.MEDIA -> MediaCardSection(
                    media = snapshot.media,
                    hasNotificationAccess = snapshot.hasNotificationAccess,
                    accentColor = accentColor,
                    onPlayPause = onMediaPlayPause,
                    onNext = onMediaNext,
                    onPrevious = onMediaPrevious,
                    onSeek = onMediaSeek,
                    onVolumeChange = onVolumeChange,
                    onOpenMusicApp = onOpenMusicApp,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    modifier = Modifier.fillMaxWidth(),
                )
                IslandPanelTab.ACTIVITY -> LiveActivitiesSection(
                    timer = snapshot.timer,
                    stopwatch = snapshot.stopwatch,
                    accentColor = accentColor,
                    onToggleTimer = onToggleTimer,
                    onResetTimer = onResetTimer,
                    onSelectTimerPreset = onSelectTimerPreset,
                    onToggleStopwatch = onToggleStopwatch,
                    onLapStopwatch = onLapStopwatch,
                    onResetStopwatch = onResetStopwatch,
                )
                IslandPanelTab.ALERTS -> AlertsSection(
                    notifications = snapshot.notifications,
                    hasNotificationAccess = snapshot.hasNotificationAccess,
                    onOpenNotification = onOpenNotification,
                    onDismissNotification = onDismissNotification,
                    onClearNotifications = onClearNotifications,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                )
                IslandPanelTab.CONTROLS -> QuickControlsSection(
                    snapshot = snapshot,
                    accentColor = accentColor,
                    onToggleTorch = onToggleTorch,
                    onCycleRinger = onCycleRinger,
                    onOpenCamera = onOpenCamera,
                    onOpenMusicApp = onOpenMusicApp,
                    onToggleSystemOverlay = onToggleSystemOverlay,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                )
            }
        }
    }
}

@Composable
private fun IslandTabsBar(
    tabs: List<IslandPanelTab>,
    selected: IslandPanelTab,
    alertCount: Int,
    accentColor: Color,
    onSelect: (IslandPanelTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { tab ->
            val isSel = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSel) accentColor else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .testTag("island_tab_${tab.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                val label = if (tab == IslandPanelTab.ALERTS && alertCount > 0) {
                    "${tab.label} ($alertCount)"
                } else {
                    tab.label
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isSel) Color(0xFF04111D) else Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MediaCardSection(
    media: LiveMediaState,
    hasNotificationAccess: Boolean,
    accentColor: Color,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenMusicApp: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artBmp = remember(media.albumArt) { media.albumArt?.asImageBitmap() }
    val posMs = media.estimatedPositionMs(SystemClock.elapsedRealtime())

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                if (artBmp != null) {
                    Image(
                        bitmap = artBmp,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title.ifBlank { if (media.isPlaying) "Aktif Ses Oynatılıyor" else "Müzik Çalmıyor" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        media.artist.isNotBlank() && media.appLabel.isNotBlank() -> "${media.artist} • ${media.appLabel}"
                        media.artist.isNotBlank() -> media.artist
                        media.appLabel.isNotBlank() -> media.appLabel
                        !hasNotificationAccess -> "Şarkı adı için bildirim izni verin"
                        else -> "Çıkış: ${media.outputLabel}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = when (media.outputType) {
                            AudioOutputType.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                            AudioOutputType.HEADSET -> Icons.Rounded.Headphones
                            AudioOutputType.SPEAKER -> Icons.Rounded.Speaker
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = media.outputLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = accentColor,
                    )
                }
            }
            if (media.isPlaying) {
                MiniEqualizerBars(color = accentColor, isAnimating = true)
            }
            IconButton(
                onClick = if (!hasNotificationAccess) onOpenNotificationAccess else onOpenMusicApp,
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

        // Interactive Track Progress Scrubber
        if (media.durationMs > 0L) {
            Column {
                Slider(
                    value = (posMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f),
                    onValueChange = { frac -> onSeek((frac * media.durationMs).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .testTag("island_seek_slider"),
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = formatMs(posMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.65f),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "-${formatMs((media.durationMs - posMs).coerceAtLeast(0L))}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            }
        }

        // Transport Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.testTag("island_media_prev")) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Önceki", tint = Color.White)
            }
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .clickable(onClick = onPlayPause)
                    .testTag("island_media_play_pause"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (media.isPlaying) "Duraklat" else "Oynat",
                    tint = Color(0xFF04111D),
                    modifier = Modifier.size(28.dp),
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.testTag("island_media_next")) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Sonraki", tint = Color.White)
            }
        }

        // Volume Control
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
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .testTag("island_volume_slider"),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "%${media.volumePercent}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun LiveActivitiesSection(
    timer: IslandTimerModel,
    stopwatch: IslandStopwatchModel,
    accentColor: Color,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSelectTimerPreset: (Int) -> Unit,
    onToggleStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Countdown Timer with ring progress
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.16f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = if (timer.isFinishedAlert) NovaRose else SolarAmber,
                        startAngle = -90f,
                        sweepAngle = timer.progress * 360f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Zamanlayıcı", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                Text(
                    text = timer.formatted(),
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = if (timer.isRunning) SolarAmber else Color.White,
                )
            }
            IconButton(onClick = onResetTimer, modifier = Modifier.testTag("island_timer_reset")) {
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
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(1, 5, 10, 15, 25).forEach { mins ->
                val selected = timer.totalSeconds == mins * 60
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) SolarAmber.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f))
                        .border(1.dp, if (selected) SolarAmber else Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .clickable { onSelectTimerPreset(mins) }
                        .testTag("island_timer_preset_$mins"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${mins}d",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) SolarAmber else Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }

        // Stopwatch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Kronometre", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                Text(
                    text = stopwatch.formatted(),
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = if (stopwatch.isRunning) CyberCyan else Color.White,
                )
            }
            IconButton(onClick = onLapStopwatch, modifier = Modifier.testTag("island_sw_lap")) {
                Icon(Icons.Rounded.Flag, contentDescription = "Tur", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onResetStopwatch, modifier = Modifier.testTag("island_sw_reset")) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Sıfırla", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (stopwatch.isRunning) NovaRose else accentColor)
                    .clickable(onClick = onToggleStopwatch)
                    .testTag("island_sw_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (stopwatch.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (stopwatch.isRunning) "Durdur" else "Başlat",
                    tint = Color(0xFF04111D),
                )
            }
        }
        if (stopwatch.laps.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                stopwatch.laps.take(3).forEachIndexed { idx, lapMs ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(CyberCyan.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "T${stopwatch.laps.size - idx} ${formatMs(lapMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = CyberCyan,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertsSection(
    notifications: List<IslandNotificationItem>,
    hasNotificationAccess: Boolean,
    onOpenNotification: (IslandNotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearNotifications: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!hasNotificationAccess) {
            Text(
                text = "Tüm uygulamalardan gelen mesajları, aramaları ve şarkı bilgilerini görmek için Bildirim Erişimi izni ver.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CyberCyan)
                    .clickable(onClick = onOpenNotificationAccess)
                    .testTag("island_grant_notif_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text("Bildirim Erişimini Aç", fontWeight = FontWeight.Bold, color = Color(0xFF04111D))
            }
        } else if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Aktif bildirim veya gelen arama yok",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Canlı Bildirimler",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClearNotifications)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Temizle", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                }
            }
            notifications.take(3).forEach { item ->
                val bmp = remember(item.appIcon) { item.appIcon?.asImageBitmap() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (item.isCall) AuroraEmerald.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.1f))
                        .clickable { onOpenNotification(item) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = item.appLabel,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    } else {
                        Icon(
                            if (item.isCall) Icons.Rounded.Call else Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = if (item.isCall) AuroraEmerald else CyberCyan,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${item.appLabel} • ${item.title}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.text.isNotBlank()) {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(onClick = { onDismissNotification(item.key) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickControlsSection(
    snapshot: DynamicIslandSnapshot,
    accentColor: Color,
    onToggleTorch: () -> Unit,
    onCycleRinger: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenMusicApp: () -> Unit,
    onToggleSystemOverlay: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickTile(
                icon = if (snapshot.isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                label = if (snapshot.isTorchOn) "Fener Açık" else "El Feneri",
                active = snapshot.isTorchOn,
                activeColor = Color(0xFFFDE047),
                onClick = onToggleTorch,
                testTag = "island_ctrl_torch",
                modifier = Modifier.weight(1f),
            )
            QuickTile(
                icon = ringerIcon(snapshot.ringerState),
                label = snapshot.ringerState.label,
                active = snapshot.ringerState != RingerState.NORMAL,
                activeColor = SolarAmber,
                onClick = onCycleRinger,
                testTag = "island_ctrl_ringer",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickTile(
                icon = Icons.Rounded.CameraAlt,
                label = "Kamera",
                active = false,
                activeColor = accentColor,
                onClick = onOpenCamera,
                testTag = "island_ctrl_camera",
                modifier = Modifier.weight(1f),
            )
            QuickTile(
                icon = Icons.Rounded.MusicNote,
                label = "Müzik Aç",
                active = snapshot.media.isPlaying,
                activeColor = accentColor,
                onClick = onOpenMusicApp,
                testTag = "island_ctrl_music",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickTile(
                icon = Icons.Rounded.Layers,
                label = if (snapshot.isOverlayServiceRunning) "Üst Katman Açık" else "Tüm Uygulamalarda",
                active = snapshot.isOverlayServiceRunning,
                activeColor = AuroraEmerald,
                onClick = onToggleSystemOverlay,
                testTag = "island_ctrl_overlay",
                modifier = Modifier.weight(1f),
            )
            if (!snapshot.hasNotificationAccess) {
                QuickTile(
                    icon = Icons.Rounded.NotificationsActive,
                    label = "Bildirim İzni",
                    active = false,
                    activeColor = NovaRose,
                    onClick = onOpenNotificationAccess,
                    testTag = "island_ctrl_notif_perm",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val bg = if (active) activeColor else Color.White.copy(alpha = 0.1f)
    val fg = if (active) Color(0xFF04111D) else Color.White
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, if (active) activeColor else Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun ringerIcon(state: RingerState): ImageVector = when (state) {
    RingerState.NORMAL -> Icons.Rounded.Notifications
    RingerState.VIBRATE -> Icons.Rounded.Vibration
    RingerState.SILENT -> Icons.Rounded.NotificationsOff
}

private fun formatMs(ms: Long): String {
    val totalSecs = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSecs / 60L
    val s = totalSecs % 60L
    return String.format("%d:%02d", m, s)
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
