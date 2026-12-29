package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppItem
import com.example.data.LauncherTab
import com.example.ui.Formatters
import com.example.ui.LauncherUiState
import com.example.ui.components.AppIconTile
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroClockWidget
import com.example.ui.components.LiquidArcGauge
import com.example.ui.components.OscilloscopeChart
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.WeeklyWrappedCard
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricIris
import com.example.ui.theme.NovaRose
import com.example.ui.theme.NovaTheme
import com.example.ui.theme.SolarAmber

@Composable
fun DesktopScreen(
    state: LauncherUiState,
    onRequestDefaultLauncher: () -> Unit,
    onOpenSpotlight: () -> Unit,
    onNavigateTab: (LauncherTab) -> Unit,
    onLaunchApp: (AppItem) -> Unit,
    onInspectApp: (AppItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = NovaTheme.tokens
    val wallpaper = state.preferences.wallpaper
    val bounce = state.preferences.motionProfile.bounceFactor
    val t = state.telemetry

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTabletWide = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isTabletWide) 28.dp else 16.dp,
                end = if (isTabletWide) 28.dp else 16.dp,
                top = 12.dp,
                bottom = 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Desktop Header Strip (Status pills + Search bar trigger)
            item {
                StaggeredEntrance(index = 0, bounceFactor = bounce) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatusChip(
                            icon = if (t.isNetworkConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            text = if (t.isNetworkConnected) {
                                "${t.networkType} • ${Formatters.formatBandwidth(t.networkDownKbps)}"
                            } else {
                                "Çevrimdışı"
                            },
                            color = if (t.isNetworkConnected) AuroraEmerald else NovaRose,
                        )
                        StatusChip(
                            icon = Icons.Rounded.Speed,
                            text = "${t.refreshRateHz.toInt()} Hz",
                            color = wallpaper.primaryGlow,
                        )
                        if (isTabletWide) {
                            StatusChip(
                                icon = Icons.Rounded.BatteryChargingFull,
                                text = "%${t.batteryPercent} ${if (t.isCharging) "⚡" else ""}",
                                color = if (t.batteryPercent <= 20) NovaRose else SolarAmber,
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(tokens.chipBg)
                                .border(1.2.dp, tokens.chipBorder, RoundedCornerShape(24.dp))
                                .clickable(onClick = onOpenSpotlight)
                                .padding(horizontal = 16.dp)
                                .testTag("desktop_search_trigger"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "Ara",
                                tint = wallpaper.primaryGlow,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTabletWide) "Uygulama veya komut ara…" else "Ara",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                            )
                        }
                    }
                }
            }

            // Default Launcher Call-to-Action Banner (when not set yet)
            if (!state.isDefaultLauncher) {
                item {
                    StaggeredEntrance(index = 1, bounceFactor = bounce) {
                        GlassCard(
                            accentBorder = wallpaper.primaryGlow.copy(alpha = 0.55f),
                            onClick = onRequestDefaultLauncher,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("default_launcher_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(wallpaper.primaryGlow.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Home,
                                        contentDescription = null,
                                        tint = wallpaper.primaryGlow,
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "NovaDesk'i Varsayılan Başlatıcı Yap",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textPrimary,
                                    )
                                    Text(
                                        text = "Ana ekran tuşunda doğrudan bu tablet masaüstü açılsın.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick = onRequestDefaultLauncher,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = wallpaper.primaryGlow,
                                        contentColor = tokens.buttonOnAccent,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("set_default_launcher_cta"),
                                ) {
                                    Text("Seç", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Hero Row: Adaptive 2-pane cockpit on Tablet, stacked on Phone
            item {
                if (isTabletWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        StaggeredEntrance(
                            index = 2,
                            bounceFactor = bounce,
                            modifier = Modifier.weight(1.05f),
                        ) {
                            HeroClockCard(
                                state = state,
                                onOpenStats = { onNavigateTab(LauncherTab.STATS) },
                            )
                        }
                        StaggeredEntrance(
                            index = 3,
                            bounceFactor = bounce,
                            modifier = Modifier.weight(1.15f),
                        ) {
                            LivePulseGaugeCard(
                                state = state,
                                onOpenStats = { onNavigateTab(LauncherTab.STATS) },
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        StaggeredEntrance(index = 2, bounceFactor = bounce) {
                            HeroClockCard(
                                state = state,
                                onOpenStats = { onNavigateTab(LauncherTab.STATS) },
                            )
                        }
                        StaggeredEntrance(index = 3, bounceFactor = bounce) {
                            LivePulseGaugeCard(
                                state = state,
                                onOpenStats = { onNavigateTab(LauncherTab.STATS) },
                            )
                        }
                    }
                }
            }

            // Pinned & Favorite Quick Access Row
            item {
                val quickApps = rememberQuickApps(state)
                StaggeredEntrance(index = 4, bounceFactor = bounce) {
                    GlassCard(
                        accentBorder = tokens.cardAccentBorderDefault,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (state.favoriteApps.isNotEmpty()) "Favori ve Sabitlenmiş" else "Hızlı Başlatma",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary,
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onNavigateTab(LauncherTab.APPS) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("desktop_all_apps_link"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Tümü (${state.apps.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = wallpaper.primaryGlow,
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        Icons.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = wallpaper.primaryGlow,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (quickApps.isEmpty()) {
                                Text(
                                    text = "Uygulamalar yükleniyor…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                )
                            } else {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(quickApps, key = { it.packageName }) { app ->
                                        AppIconTile(
                                            app = app,
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onInspectApp(app) },
                                            iconSize = if (isTabletWide) 64.dp else 56.dp,
                                            modifier = Modifier.width(if (isTabletWide) 92.dp else 78.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Stream Oscilloscope Preview Card + Recents
            item {
                val content = @Composable {
                    LiveStreamCard(
                        state = state,
                        onOpenStats = { onNavigateTab(LauncherTab.STATS) },
                    )
                }
                StaggeredEntrance(index = 5, bounceFactor = bounce) {
                    if (isTabletWide && state.recentApps.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(modifier = Modifier.weight(1.3f)) { content() }
                            Box(modifier = Modifier.weight(0.9f)) {
                                RecentLaunchesCard(
                                    recents = state.recentApps,
                                    onLaunchApp = onLaunchApp,
                                    onInspectApp = onInspectApp,
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            content()
                            if (state.recentApps.isNotEmpty()) {
                                RecentLaunchesCard(
                                    recents = state.recentApps,
                                    onLaunchApp = onLaunchApp,
                                    onInspectApp = onInspectApp,
                                )
                            }
                        }
                    }
                }
            }

            // #200 Weekly Wrapped Poster Card
            item {
                StaggeredEntrance(index = 6, bounceFactor = bounce) {
                    WeeklyWrappedCard(state = state)
                }
            }
        }
    }
}

private fun rememberQuickApps(state: LauncherUiState): List<AppItem> {
    val combined = (state.favoriteApps + state.dockedApps + state.apps).distinctBy { it.packageName }
    return combined.take(12)
}

@Composable
private fun HeroClockCard(
    state: LauncherUiState,
    onOpenStats: () -> Unit,
) {
    val wallpaper = state.preferences.wallpaper
    val t = state.telemetry
    GlassCard(
        accentBorder = wallpaper.primaryGlow.copy(alpha = 0.35f),
        onClick = onOpenStats,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            HeroClockWidget(
                nowMillis = state.nowMillis,
                is24Hour = state.preferences.is24HourClock,
                accentColor = wallpaper.primaryGlow,
                secondaryAccent = wallpaper.secondaryGlow,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MiniInfoBadge(
                    label = "AÇIK KALMA",
                    value = Formatters.formatUptime(t.uptimeMillis),
                    color = wallpaper.primaryGlow,
                    modifier = Modifier.weight(1f),
                )
                MiniInfoBadge(
                    label = "UYGULAMA",
                    value = "${t.totalInstalledApps} adet",
                    color = wallpaper.secondaryGlow,
                    modifier = Modifier.weight(1f),
                )
                MiniInfoBadge(
                    label = "DURUM",
                    value = if (state.isDefaultLauncher) "Varsayılan" else "Önizleme",
                    color = if (state.isDefaultLauncher) AuroraEmerald else SolarAmber,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LivePulseGaugeCard(
    state: LauncherUiState,
    onOpenStats: () -> Unit,
) {
    val t = state.telemetry
    val wallpaper = state.preferences.wallpaper
    GlassCard(
        accentBorder = wallpaper.secondaryGlow.copy(alpha = 0.35f),
        onClick = onOpenStats,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SİSTEM NABZI",
                    style = MaterialTheme.typography.labelMedium,
                    color = wallpaper.primaryGlow,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${t.cpuCores} Çekirdek • ${t.thermalStatusLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaTheme.tokens.textSecondary,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                LiquidArcGauge(
                    label = "RAM",
                    valueText = "%${(t.usedRamPercent * 100).toInt()}",
                    subText = "${Formatters.formatBytes(t.totalRamBytes - t.availableRamBytes)}",
                    progress = t.usedRamPercent,
                    accentColor = CyberCyan,
                    secondaryAccent = ElectricIris,
                    sizeDp = 96.dp,
                )
                LiquidArcGauge(
                    label = "DEPOLAMA",
                    valueText = "%${(t.usedStoragePercent * 100).toInt()}",
                    subText = "${Formatters.formatBytes(t.availableStorageBytes)} boş",
                    progress = t.usedStoragePercent,
                    accentColor = ElectricIris,
                    secondaryAccent = wallpaper.primaryGlow,
                    sizeDp = 96.dp,
                )
                LiquidArcGauge(
                    label = "PİL",
                    valueText = "%${t.batteryPercent}",
                    subText = if (t.isCharging) "Şarjda" else "${String.format("%.1f", t.batteryTempCelsius)}°C",
                    progress = t.batteryPercent / 100f,
                    accentColor = if (t.batteryPercent <= 20) NovaRose else AuroraEmerald,
                    secondaryAccent = CyberCyan,
                    sizeDp = 96.dp,
                    showLiquidWave = true,
                    isCharging = t.isCharging,
                )
            }
        }
    }
}

@Composable
private fun LiveStreamCard(
    state: LauncherUiState,
    onOpenStats: () -> Unit,
) {
    val t = state.telemetry
    val wallpaper = state.preferences.wallpaper
    GlassCard(
        accentBorder = CyberCyan.copy(alpha = 0.25f),
        onClick = onOpenStats,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Canlı Ağ ve Bellek Akışı",
                        style = MaterialTheme.typography.titleMedium,
                        color = NovaTheme.tokens.textPrimary,
                    )
                    Text(
                        text = "İndirme ${Formatters.formatBandwidth(t.networkDownKbps)}  •  Yükleme ${Formatters.formatBandwidth(t.networkUpKbps)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaTheme.tokens.textSecondary,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "DETAY →",
                    style = MaterialTheme.typography.labelMedium,
                    color = wallpaper.primaryGlow,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OscilloscopeChart(
                samples = state.history.rxSamples,
                accentColor = CyberCyan,
                secondarySamples = state.history.txSamples,
                secondaryColor = ElectricIris,
                heightDp = 92.dp,
            )
        }
    }
}

@Composable
private fun RecentLaunchesCard(
    recents: List<AppItem>,
    onLaunchApp: (AppItem) -> Unit,
    onInspectApp: (AppItem) -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Son Açılanlar",
                style = MaterialTheme.typography.titleMedium,
                color = NovaTheme.tokens.textPrimary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recents.take(6), key = { it.packageName }) { app ->
                    AppIconTile(
                        app = app,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onInspectApp(app) },
                        iconSize = 52.dp,
                        modifier = Modifier.width(72.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color,
) {
    val tokens = NovaTheme.tokens
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.chipBg)
            .border(1.dp, tokens.chipBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun MiniInfoBadge(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = NovaTheme.tokens
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.subTileBg)
            .border(1.dp, tokens.subTileBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (value == "Varsayılan") {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
