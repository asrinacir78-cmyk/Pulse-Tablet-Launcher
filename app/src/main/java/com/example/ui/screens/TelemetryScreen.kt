package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppItem
import com.example.ui.Formatters
import com.example.ui.LauncherUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidArcGauge
import com.example.ui.components.OrbitalUsageRing
import com.example.ui.components.OscilloscopeChart
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.WeeklyWrappedCard
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricIris
import com.example.ui.theme.NovaRose
import com.example.ui.theme.NovaTheme
import com.example.ui.theme.SkyPulse
import com.example.ui.theme.SolarAmber

@Composable
fun TelemetryScreen(
    state: LauncherUiState,
    onOpenUsageAccess: () -> Unit,
    onLaunchApp: (AppItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = NovaTheme.tokens
    val t = state.telemetry
    val wallpaper = state.preferences.wallpaper
    val bounce = state.preferences.motionProfile.bounceFactor

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTabletWide = maxWidth >= 640.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isTabletWide) 28.dp else 16.dp,
                end = if (isTabletWide) 28.dp else 16.dp,
                top = 12.dp,
                bottom = 116.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                StaggeredEntrance(index = 0, bounceFactor = bounce) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Canlı Sistem İstatistikleri",
                                style = MaterialTheme.typography.headlineMedium,
                                color = tokens.headerTitle,
                            )
                            Text(
                                text = "${t.manufacturer} ${t.deviceModel} • Android ${t.androidVersion} (API ${t.apiLevel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.headerSubtitle,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.chipBg)
                                .border(1.2.dp, AuroraEmerald.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "● CANLI",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = AuroraEmerald,
                            )
                        }
                    }
                }
            }

            // Hero 4 Gauges Card
            item {
                StaggeredEntrance(index = 1, bounceFactor = bounce) {
                    GlassCard(
                        accentBorder = wallpaper.primaryGlow.copy(alpha = 0.38f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            if (isTabletWide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    GaugeRowItems(state)
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                    ) {
                                        LiquidArcGauge(
                                            label = "RAM",
                                            valueText = "%${(t.usedRamPercent * 100).toInt()}",
                                            subText = "${Formatters.formatBytes(t.totalRamBytes - t.availableRamBytes)} / ${Formatters.formatBytes(t.totalRamBytes)}",
                                            progress = t.usedRamPercent,
                                            accentColor = CyberCyan,
                                            secondaryAccent = ElectricIris,
                                            sizeDp = 108.dp,
                                        )
                                        LiquidArcGauge(
                                            label = "DEPOLAMA",
                                            valueText = "%${(t.usedStoragePercent * 100).toInt()}",
                                            subText = "${Formatters.formatBytes(t.availableStorageBytes)} boş",
                                            progress = t.usedStoragePercent,
                                            accentColor = ElectricIris,
                                            secondaryAccent = SkyPulse,
                                            sizeDp = 108.dp,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                    ) {
                                        LiquidArcGauge(
                                            label = "PİL",
                                            valueText = "%${t.batteryPercent}",
                                            subText = "${t.chargeSource} • ${String.format("%.1f", t.batteryTempCelsius)}°C",
                                            progress = t.batteryPercent / 100f,
                                            accentColor = if (t.batteryPercent <= 20) NovaRose else AuroraEmerald,
                                            secondaryAccent = CyberCyan,
                                            sizeDp = 108.dp,
                                            showLiquidWave = true,
                                            isCharging = t.isCharging,
                                        )
                                        LiquidArcGauge(
                                            label = "İŞLEMCİ",
                                            valueText = "%${(t.cpuLoadEstimate * 100).toInt()}",
                                            subText = if (t.cpuCurrentFreqMhz > 0) "${t.cpuCurrentFreqMhz} MHz" else "${t.cpuCores} çekirdek",
                                            progress = t.cpuLoadEstimate,
                                            accentColor = SolarAmber,
                                            secondaryAccent = NovaRose,
                                            sizeDp = 108.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // #200 Weekly Wrapped Poster Card
            item {
                StaggeredEntrance(index = 2, bounceFactor = bounce) {
                    WeeklyWrappedCard(state = state)
                }
            }

            // Oscilloscope Streams (Network + RAM/CPU)
            item {
                StaggeredEntrance(index = 2, bounceFactor = bounce) {
                    if (isTabletWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            NetworkStreamCard(state, Modifier.weight(1f))
                            MemoryCpuStreamCard(state, Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            NetworkStreamCard(state, Modifier.fillMaxWidth())
                            MemoryCpuStreamCard(state, Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            // Real App Usage Analytics (UsageStatsManager)
            item {
                StaggeredEntrance(index = 3, bounceFactor = bounce) {
                    GlassCard(
                        accentBorder = ElectricIris.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.DataUsage, contentDescription = null, tint = ElectricIris)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Günlük Uygulama Kullanım Analizi",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (state.hasUsageAccess) {
                                    Text(
                                        text = Formatters.formatDuration(state.totalScreenTime24hMillis),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AuroraEmerald,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))

                            if (!state.hasUsageAccess) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.subTileBg)
                                        .border(1.dp, ElectricIris.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = ElectricIris,
                                        modifier = Modifier.size(30.dp),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Kullanım Erişimi İznini Aç",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = tokens.textPrimary,
                                        )
                                        Text(
                                            text = "Gerçek ekran süresi ve halka dağılım grafiği için sistem iznini etkinleştir.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Button(
                                        onClick = onOpenUsageAccess,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElectricIris,
                                            contentColor = Color.White,
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("grant_usage_access_button"),
                                    ) {
                                        Text("İzin Ver", fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else if (state.usageStats.isEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AuroraEmerald)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Kullanım Erişimi aktif. Bugün henüz yeterli uygulama süresi birikmedi.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
                                    )
                                }
                            } else {
                                OrbitalUsageRing(entries = state.usageStats)
                            }

                            // Local NovaDesk Launch Analytics (always available!)
                            if (state.topLaunchedApps.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(18.dp))
                                Text(
                                    text = "EN ÇOK AÇILANLAR (NovaDesk toplam ${state.totalLaunchesFromDesk} açılış)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = wallpaper.primaryGlow,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val maxLaunches = state.topLaunchedApps.maxOfOrNull { it.launchCount }?.coerceAtLeast(1) ?: 1
                                    state.topLaunchedApps.take(5).forEach { app ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(tokens.subTileBg)
                                                .border(1.dp, tokens.subTileBorder, RoundedCornerShape(14.dp))
                                                .clickable { onLaunchApp(app) }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (app.icon != null) {
                                                Image(
                                                    bitmap = app.icon,
                                                    contentDescription = app.label,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp)),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = app.label,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                        color = tokens.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            if (app.screenTimeMillis > 0) append(Formatters.formatDuration(app.screenTimeMillis))
                                                            if (app.launchCount > 0) {
                                                                if (isNotEmpty()) append(" • ")
                                                                append("${app.launchCount}x")
                                                            }
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = app.accentColor,
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(5.dp))
                                                LinearProgressIndicator(
                                                    progress = { (app.launchCount.toFloat() / maxLaunches.toFloat()).coerceIn(0.06f, 1f) },
                                                    color = app.accentColor,
                                                    trackColor = app.accentColor.copy(alpha = 0.16f),
                                                    strokeCap = StrokeCap.Round,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hardware & Architecture Specs Grid
            item {
                StaggeredEntrance(index = 4, bounceFactor = bounce) {
                    GlassCard(
                        accentBorder = tokens.cardAccentBorderDefault,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Cihaz, Pil ve Ekran Mimarisi",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            val specs = listOf(
                                Triple("İşlemci", "${t.cpuCores} çekirdek • ${t.cpuAbi}", SolarAmber to Icons.Rounded.Memory),
                                Triple("Maks / Anlık Frekans", "${if (t.cpuMaxFreqMhz > 0) "${t.cpuMaxFreqMhz} MHz" else "Dinamik"} / ${if (t.cpuCurrentFreqMhz > 0) "${t.cpuCurrentFreqMhz} MHz" else "Otomatik"}", CyberCyan to Icons.Rounded.Memory),
                                Triple("Ekran Çözünürlüğü", "${t.screenWidthPx} × ${t.screenHeightPx} (${t.densityDpi} dpi)", SkyPulse to Icons.Rounded.DisplaySettings),
                                Triple("Yenileme Hızı", "${String.format("%.0f", t.refreshRateHz)} Hz", AuroraEmerald to Icons.Rounded.DisplaySettings),
                                Triple("Pil Sağlığı / Voltaj", "${t.batteryHealthLabel} • ${t.batteryVoltageMv} mV • ${t.batteryTechnology}", AuroraEmerald to Icons.Rounded.BatteryChargingFull),
                                Triple("Sıcaklık / Termal", "${String.format("%.1f", t.batteryTempCelsius)} °C • ${t.thermalStatusLabel}", SolarAmber to Icons.Rounded.BatteryChargingFull),
                                Triple("Depolama", "${Formatters.formatBytes(t.totalStorageBytes - t.availableStorageBytes)} / ${Formatters.formatBytes(t.totalStorageBytes)}", ElectricIris to Icons.Rounded.Storage),
                                Triple("Uygulama Dağılımı", "${t.userAppsCount} kullanıcı • ${t.systemAppsCount} sistem", CyberCyan to Icons.Rounded.Storage),
                                Triple("Çalışma Süresi", Formatters.formatUptime(t.uptimeMillis), SkyPulse to Icons.Rounded.Memory),
                                Triple("Oturum Trafiği", "↓ ${Formatters.formatBytes(t.sessionRxBytes)}  ↑ ${Formatters.formatBytes(t.sessionTxBytes)}", AuroraEmerald to Icons.Rounded.NetworkCheck),
                            )

                            val cols = if (isTabletWide) 2 else 1
                            specs.chunked(cols).forEach { rowSpecs ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowSpecs.forEach { (k, v, meta) ->
                                        val (color, icon) = meta
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tokens.subTileBg)
                                                .border(1.dp, tokens.subTileBorder, RoundedCornerShape(16.dp))
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(color.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(text = k, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                                Text(
                                                    text = v,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = tokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    if (rowSpecs.size < cols) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GaugeRowItems(state: LauncherUiState) {
    val t = state.telemetry
    LiquidArcGauge(
        label = "RAM",
        valueText = "%${(t.usedRamPercent * 100).toInt()}",
        subText = "${Formatters.formatBytes(t.totalRamBytes - t.availableRamBytes)} / ${Formatters.formatBytes(t.totalRamBytes)}",
        progress = t.usedRamPercent,
        accentColor = CyberCyan,
        secondaryAccent = ElectricIris,
        sizeDp = 120.dp,
    )
    LiquidArcGauge(
        label = "DEPOLAMA",
        valueText = "%${(t.usedStoragePercent * 100).toInt()}",
        subText = "${Formatters.formatBytes(t.availableStorageBytes)} boş",
        progress = t.usedStoragePercent,
        accentColor = ElectricIris,
        secondaryAccent = SkyPulse,
        sizeDp = 120.dp,
    )
    LiquidArcGauge(
        label = "PİL",
        valueText = "%${t.batteryPercent}",
        subText = "${t.chargeSource} • ${String.format("%.1f", t.batteryTempCelsius)}°C",
        progress = t.batteryPercent / 100f,
        accentColor = if (t.batteryPercent <= 20) NovaRose else AuroraEmerald,
        secondaryAccent = CyberCyan,
        sizeDp = 120.dp,
        showLiquidWave = true,
        isCharging = t.isCharging,
    )
    LiquidArcGauge(
        label = "İŞLEMCİ",
        valueText = "%${(t.cpuLoadEstimate * 100).toInt()}",
        subText = if (t.cpuCurrentFreqMhz > 0) "${t.cpuCurrentFreqMhz} MHz" else "${t.cpuCores} çekirdek",
        progress = t.cpuLoadEstimate,
        accentColor = SolarAmber,
        secondaryAccent = NovaRose,
        sizeDp = 120.dp,
    )
}

@Composable
private fun NetworkStreamCard(state: LauncherUiState, modifier: Modifier = Modifier) {
    val tokens = NovaTheme.tokens
    val t = state.telemetry
    GlassCard(accentBorder = CyberCyan.copy(alpha = 0.28f), modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Ağ Trafiği (${t.networkType})",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "↓ ${Formatters.formatBandwidth(t.networkDownKbps)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberCyan,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "↑ ${Formatters.formatBandwidth(t.networkUpKbps)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricIris,
                )
            }
            if (t.linkDownstreamMbps > 0) {
                Text(
                    text = "Bağlantı kapasitesi: ${t.linkDownstreamMbps} Mbps indirme / ${t.linkUpstreamMbps} Mbps yükleme",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OscilloscopeChart(
                samples = state.history.rxSamples,
                accentColor = CyberCyan,
                secondarySamples = state.history.txSamples,
                secondaryColor = ElectricIris,
                heightDp = 112.dp,
            )
        }
    }
}

@Composable
private fun MemoryCpuStreamCard(state: LauncherUiState, modifier: Modifier = Modifier) {
    val tokens = NovaTheme.tokens
    val t = state.telemetry
    GlassCard(accentBorder = AuroraEmerald.copy(alpha = 0.28f), modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Bellek & Çekirdek Akışı",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "RAM %${(t.usedRamPercent * 100).toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AuroraEmerald,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CPU %${(t.cpuLoadEstimate * 100).toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarAmber,
                )
            }
            Text(
                text = "NovaDesk bellek: ${String.format("%.1f", t.processRamMb)} MB • JVM Heap: ${String.format("%.1f", t.jvmHeapUsedMb)} / ${String.format("%.0f", t.jvmHeapMaxMb)} MB",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OscilloscopeChart(
                samples = state.history.ramSamples,
                accentColor = AuroraEmerald,
                secondarySamples = state.history.cpuSamples,
                secondaryColor = SolarAmber,
                maxValueOverride = 1f,
                heightDp = 112.dp,
            )
        }
    }
}
