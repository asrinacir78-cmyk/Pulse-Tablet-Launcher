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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MotionProfile
import com.example.data.WallpaperTheme
import com.example.ui.LauncherUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ElectricIris
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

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
    onReplayBootHud: () -> Unit,
    onSetGridOffset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = state.preferences
    val accent = prefs.wallpaper.primaryGlow
    val bounce = prefs.motionProfile.bounceFactor

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTabletWide = maxWidth >= 700.dp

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
                                color = TextPrimary,
                            )
                            Text(
                                text = "Varsayılan başlatıcı, duvar kağıtları ve animasyon motoru",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                        OutlinedButton(
                            onClick = onRefreshApps,
                            shape = RoundedCornerShape(14.dp),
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
                                            color = TextPrimary,
                                        )
                                        Text(
                                            text = "Ana ekran tuşuna basınca NovaDesk açılsın.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = onRequestDefaultLauncher,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (state.isDefaultLauncher) AuroraEmerald else accent,
                                            contentColor = VoidBlack,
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
                                            color = TextPrimary,
                                        )
                                        Text(
                                            text = "Detaylı günlük uygulama süreleri ve dağılım halkası.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onOpenUsageAccess,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (state.hasUsageAccess) AuroraEmerald else ElectricIris,
                                        contentColor = if (state.hasUsageAccess) VoidBlack else Color.White,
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

            // Wallpaper Theme Picker
            item {
                StaggeredEntrance(index = 2, bounceFactor = bounce) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Canlı Duvar Kağıdı Teması",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                WallpaperTheme.entries.forEach { theme ->
                                    val selected = prefs.wallpaper == theme
                                    val previewPainter = if (LocalInspectionMode.current) {
                                        painterResource(theme.drawableRes)
                                    } else {
                                        null
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) theme.primaryGlow else Color.White.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(18.dp),
                                            )
                                            .background(Color(0x550A1124))
                                            .clickable { onSelectWallpaper(theme) }
                                            .padding(6.dp)
                                            .testTag("wallpaper_choice_${theme.id}"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 10f)
                                                .clip(RoundedCornerShape(12.dp)),
                                        ) {
                                            AsyncImage(
                                                model = theme.drawableRes,
                                                contentDescription = theme.title,
                                                placeholder = previewPainter,
                                                error = previewPainter,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.verticalGradient(
                                                                listOf(Color.Transparent, theme.primaryGlow.copy(alpha = 0.35f)),
                                                            ),
                                                        ),
                                                    contentAlignment = Alignment.TopEnd,
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = theme.primaryGlow,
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
                                            color = if (selected) theme.primaryGlow else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                        )
                                        Text(
                                            text = theme.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                        )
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
                                    color = TextPrimary,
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
                                            .background(if (selected) accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.045f))
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) accent else Color.White.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(16.dp),
                                            )
                                            .clickable { onSelectMotion(profile) }
                                            .padding(14.dp)
                                            .testTag("motion_choice_${profile.id}"),
                                    ) {
                                        Text(
                                            text = profile.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) accent else TextPrimary,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = profile.desc,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Grid density pills
                            Text(
                                text = "Uygulama Izgara Yoğunluğu",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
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
                                            .background(if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
                                            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                                            .clickable { onSetGridOffset(offset) }
                                            .testTag("grid_density_$offset"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) accent else TextSecondary,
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
                                title = "24 Saat Formatı",
                                subtitle = "Saat widget'ında 24 saatlik görünümü kullan",
                                checked = prefs.is24HourClock,
                                accent = accent,
                                testTag = "toggle_24h",
                                onCheckedChange = onToggle24Hour,
                            )
                            ToggleRow(
                                title = "Yıldız & Aurora Parçacıkları",
                                subtitle = "Canlı GPU parçacık alanını ve parıltıları göster",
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
                                subtitle = "NovaDesk açılışında tarama çizgili enerji halkası göster",
                                checked = prefs.bootHudEnabled,
                                accent = accent,
                                testTag = "toggle_boot_hud",
                                onCheckedChange = onToggleBootHud,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onReplayBootHud,
                                shape = RoundedCornerShape(14.dp),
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoidBlack,
                checkedTrackColor = accent,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
