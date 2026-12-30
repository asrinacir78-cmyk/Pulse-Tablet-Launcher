package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MotionProfile
import com.example.data.WallpaperTheme
import com.example.ui.LauncherUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ElectricIris
import com.example.ui.theme.NovaTheme

@Composable
fun StudioScreen(
    state: LauncherUiState,
    onRequestDefaultLauncher: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onRefreshApps: () -> Unit,
    onSelectWallpaper: (WallpaperTheme) -> Unit,
    onSelectMotion: (MotionProfile) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onToggleParticles: (Boolean) -> Unit,
    onToggleTilt: (Boolean) -> Unit,
    onToggleBootHud: (Boolean) -> Unit,
    onToggleDynamicIsland: (Boolean) -> Unit,
    onToggleSystemOverlay: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onReplayBootHud: () -> Unit,
    onSetGridOffset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = NovaTheme.tokens
    val prefs = state.preferences
    val accent = prefs.wallpaper.primaryGlow
    val bounce = prefs.motionProfile.bounceFactor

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
                                text = "Görünüm ve Hareket Stüdyosu",
                                style = MaterialTheme.typography.headlineMedium,
                                color = tokens.headerTitle,
                            )
                            Text(
                                text = "Varsayılan başlatıcı, duvar kağıtları ve animasyon motoru",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.headerSubtitle,
                            )
                        }
                        OutlinedButton(
                            onClick = onRefreshApps,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = tokens.outlinedBtnBg,
                                contentColor = accent,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_refresh_apps_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Yenile", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Yenile")
                        }
                    }
                }
            }

            // Default Launcher & Usage Access Status Row
            item {
                StaggeredEntrance(index = 1, bounceFactor = bounce) {
                    val cards = @Composable {
                        GlassCard(
                            accentBorder = if (state.isDefaultLauncher) AuroraEmerald.copy(alpha = 0.55f) else accent.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                (if (state.isDefaultLauncher) AuroraEmerald else accent).copy(alpha = 0.18f),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (state.isDefaultLauncher) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                                            contentDescription = null,
                                            tint = if (state.isDefaultLauncher) AuroraEmerald else accent,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (state.isDefaultLauncher) "Varsayılan Başlatıcı Aktif" else "Varsayılan Başlatıcı Değil",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.textPrimary,
                                        )
                                        Text(
                                            text = "Ana ekran tuşuna basınca NovaDesk açılsın.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = onRequestDefaultLauncher,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (state.isDefaultLauncher) AuroraEmerald else accent,
                                            contentColor = tokens.buttonOnAccent,
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("studio_default_launcher_button"),
                                    ) {
                                        Text(
                                            if (state.isDefaultLauncher) "Değiştir" else "Varsayılan Yap",
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onOpenHomeSettings,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = tokens.outlinedBtnBg,
                                            contentColor = accent,
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("studio_home_settings_button"),
                                    ) {
                                        Text("Ayarlar")
                                    }
                                }
                            }
                        }
                    }

                    val usageCard = @Composable {
                        GlassCard(
                            accentBorder = if (state.hasUsageAccess) AuroraEmerald.copy(alpha = 0.55f) else ElectricIris.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                (if (state.hasUsageAccess) AuroraEmerald else ElectricIris).copy(alpha = 0.18f),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (state.hasUsageAccess) Icons.Rounded.CheckCircle else Icons.Rounded.DataUsage,
                                            contentDescription = null,
                                            tint = if (state.hasUsageAccess) AuroraEmerald else ElectricIris,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (state.hasUsageAccess) "Kullanım Erişimi Aktif" else "Kullanım Erişimi Gerekli",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.textPrimary,
                                        )
                                        Text(
                                            text = "Detaylı günlük uygulama süreleri ve dağılım halkası.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onOpenUsageAccess,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (state.hasUsageAccess) AuroraEmerald else ElectricIris,
                                        contentColor = tokens.buttonOnAccent,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("studio_usage_access_button"),
                                ) {
                                    Text(
                                        if (state.hasUsageAccess) "İzinleri Yönet" else "Kullanım İznini Aç",
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    if (isTabletWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(modifier = Modifier.weight(1f)) { cards() }
                            Box(modifier = Modifier.weight(1f)) { usageCard() }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            cards()
                            usageCard()
                        }
                    }
                }
            }

            // 4-Theme Picker (3 Dark Cosmic + Separate Frutiger Aero Theme)
            item {
                StaggeredEntrance(index = 2, bounceFactor = bounce) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Tema & Duvar Kağıdı",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary,
                            )
                            Text(
                                text = "Karanlık kozmik temalar veya ayrı Frutiger Aero cam teması",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                WallpaperTheme.entries.chunked(2).forEach { rowThemes ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        rowThemes.forEach { theme ->
                                            val selected = prefs.wallpaper == theme
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .border(
                                                        width = if (selected) 2.dp else 1.2.dp,
                                                        color = if (selected) theme.primaryGlow else tokens.subTileBorder,
                                                        shape = RoundedCornerShape(18.dp),
                                                    )
                                                    .background(tokens.subTileBg)
                                                    .clickable { onSelectWallpaper(theme) }
                                                    .padding(6.dp)
                                                    .testTag("wallpaper_choice_${theme.id}"),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(16f / 9f)
                                                        .clip(RoundedCornerShape(12.dp)),
                                                ) {
                                                    if (theme.isAero) {
                                                        AeroThemePreview(
                                                            theme = theme,
                                                            modifier = Modifier.fillMaxSize(),
                                                        )
                                                    } else {
                                                        Image(
                                                            painter = painterResource(theme.drawableRes),
                                                            contentDescription = theme.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize(),
                                                        )
                                                    }
                                                    if (selected) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(
                                                                    Brush.verticalGradient(
                                                                        listOf(Color.Transparent, theme.primaryGlow.copy(alpha = 0.25f)),
                                                                    ),
                                                                ),
                                                            contentAlignment = Alignment.TopEnd,
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.CheckCircle,
                                                                contentDescription = null,
                                                                tint = if (theme.isAero) Color.White else theme.primaryGlow,
                                                                modifier = Modifier
                                                                    .padding(6.dp)
                                                                    .size(20.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = theme.title,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (selected) theme.primaryGlow else tokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 4.dp),
                                                )
                                                Text(
                                                    text = theme.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        if (rowThemes.size < 2) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Motion Profile Engine
            item {
                StaggeredEntrance(index = 3, bounceFactor = bounce) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Animasyon Motoru Profili",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary,
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MotionProfile.entries.forEach { profile ->
                                    val selected = prefs.motionProfile == profile
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (selected) accent.copy(alpha = 0.18f) else tokens.subTileBg)
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) accent else tokens.subTileBorder,
                                                shape = RoundedCornerShape(16.dp),
                                            )
                                            .clickable { onSelectMotion(profile) }
                                            .padding(14.dp)
                                            .testTag("motion_choice_${profile.id}"),
                                    ) {
                                        Text(
                                            text = profile.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) accent else tokens.textPrimary,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = profile.desc,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Text(
                                text = "Uygulama Izgara Yoğunluğu",
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                listOf(-1 to "Ferah", 0 to "Dengeli", 1 to "Yoğun").forEach { (offset, title) ->
                                    val selected = prefs.gridColumnsOffset == offset
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) accent.copy(alpha = 0.20f) else tokens.subTileBg)
                                            .border(1.dp, if (selected) accent else tokens.subTileBorder, RoundedCornerShape(14.dp))
                                            .clickable { onSetGridOffset(offset) }
                                            .testTag("grid_density_$offset"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) accent else tokens.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Feature Toggles
            item {
                StaggeredEntrance(index = 4, bounceFactor = bounce) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ToggleRow(
                                title = "Dynamic Island (Uygulama İçi)",
                                subtitle = "Müzik, bildirim, arama, zamanlayıcı, kronometre ve hızlı araçlar (istatistik yok)",
                                checked = prefs.dynamicIslandEnabled,
                                accent = accent,
                                testTag = "toggle_dynamic_island",
                                onCheckedChange = onToggleDynamicIsland,
                            )
                            ToggleRow(
                                title = "Tüm Uygulamalarda Göster",
                                subtitle = "Dynamic Island'ı oyunlar ve diğer uygulamalar üzerinde yüzen kapsül olarak aç",
                                checked = state.islandSnapshot.isOverlayServiceRunning,
                                accent = AuroraEmerald,
                                testTag = "toggle_system_overlay",
                                onCheckedChange = { onToggleSystemOverlay() },
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onOpenNotificationAccess,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = tokens.outlinedBtnBg,
                                        contentColor = if (state.islandSnapshot.hasNotificationAccess) AuroraEmerald else accent,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("studio_notif_listener_button"),
                                ) {
                                    Text(
                                        if (state.islandSnapshot.hasNotificationAccess) "Bildirim İzni ✓" else "Bildirim & Müzik İzni",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenOverlayPermission,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = tokens.outlinedBtnBg,
                                        contentColor = if (state.islandSnapshot.hasOverlayPermission) AuroraEmerald else accent,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("studio_overlay_perm_button"),
                                ) {
                                    Text(
                                        if (state.islandSnapshot.hasOverlayPermission) "Üst Katman İzni ✓" else "Üst Katman İzni",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            ToggleRow(
                                title = "24 Saat Formatı",
                                subtitle = "Saat widget'ında 24 saatlik görünümü kullan",
                                checked = prefs.is24HourClock,
                                accent = accent,
                                testTag = "toggle_24h",
                                onCheckedChange = onToggle24Hour,
                            )
                            ToggleRow(
                                title = if (prefs.wallpaper.isAero) "Sabun Köpüğü & Işık Parçacıkları" else "Yıldız & Aurora Parçacıkları",
                                subtitle = if (prefs.wallpaper.isAero) "Yüzen parlak baloncukları ve güneş hüzmelerini göster" else "Canlı GPU parçacık alanını ve parıltıları göster",
                                checked = prefs.showParticles,
                                accent = accent,
                                testTag = "toggle_particles",
                                onCheckedChange = onToggleParticles,
                            )
                            ToggleRow(
                                title = "Sensör Paralaks Eğimi",
                                subtitle = "Tableti eğdikçe arka plan derinlik kazansın",
                                checked = prefs.enableTiltParallax,
                                accent = accent,
                                testTag = "toggle_tilt",
                                onCheckedChange = onToggleTilt,
                            )
                            ToggleRow(
                                title = "Sinematik Boot HUD Açılışı",
                                subtitle = if (prefs.wallpaper.isAero) "Açılışta parlak Aero su halkası ve tarama çizgisi göster" else "Açılışta tarama çizgili enerji halkası göster",
                                checked = prefs.bootHudEnabled,
                                accent = accent,
                                testTag = "toggle_boot_hud",
                                onCheckedChange = onToggleBootHud,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onReplayBootHud,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = tokens.outlinedBtnBg,
                                    contentColor = accent,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("studio_replay_boot_hud_button"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Boot HUD'u Şimdi Oynat")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = NovaTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.buttonOnAccent,
                checkedTrackColor = accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = tokens.switchUncheckedTrack,
                uncheckedBorderColor = tokens.switchUncheckedBorder,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun AeroThemePreview(
    theme: WallpaperTheme,
    modifier: Modifier = Modifier,
) {
    val skyBrush = remember(theme) {
        Brush.verticalGradient(listOf(theme.skyTop, theme.skyMid, theme.skyBottom))
    }
    val backHillPath = remember { Path() }
    val frontHillPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(brush = skyBrush)

        drawCircle(
            color = Color.White.copy(alpha = 0.52f),
            radius = h * 0.24f,
            center = Offset(w * 0.78f, h * 0.24f),
        )

        backHillPath.reset()
        backHillPath.moveTo(0f, h * 0.72f)
        backHillPath.quadraticTo(w * 0.35f, h * 0.48f, w * 0.78f, h * 0.68f)
        backHillPath.quadraticTo(w * 0.92f, h * 0.74f, w, h * 0.64f)
        backHillPath.lineTo(w, h)
        backHillPath.lineTo(0f, h)
        backHillPath.close()
        drawPath(backHillPath, color = theme.hillBack)

        frontHillPath.reset()
        frontHillPath.moveTo(0f, h * 0.80f)
        frontHillPath.quadraticTo(w * 0.45f, h * 0.62f, w, h * 0.82f)
        frontHillPath.lineTo(w, h)
        frontHillPath.lineTo(0f, h)
        frontHillPath.close()
        drawPath(frontHillPath, color = theme.hillFront)

        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = h * 0.11f,
            center = Offset(w * 0.26f, h * 0.38f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.78f),
            radius = h * 0.11f,
            center = Offset(w * 0.26f, h * 0.38f),
            style = Stroke(width = 1.5f),
        )

        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
                startY = 0f,
                endY = h * 0.42f,
            ),
        )
    }
}
