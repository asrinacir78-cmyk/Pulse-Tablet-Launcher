package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppCategory
import com.example.ui.Formatters
import com.example.ui.LauncherUiState
import com.example.ui.theme.AeroSun
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Feature #200: Weekly NovaDesk Wrapped Summary Poster Card in glossy Frutiger Aero style.
 * Computes real metrics from live launches, UsageStatsManager (when granted), and installed categories.
 */
@Composable
fun WeeklyWrappedCard(
    state: LauncherUiState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val wallpaper = state.preferences.wallpaper

    val topApp = remember(state.apps) {
        state.apps
            .filter { it.launchCount > 0 || it.screenTimeMillis > 0L }
            .maxByOrNull { it.screenTimeMillis * 10L + it.launchCount * 60_000L }
            ?: state.dockedApps.firstOrNull()
            ?: state.apps.firstOrNull()
    }

    val topCategory = remember(state.apps) {
        state.apps
            .filter { it.category != AppCategory.ALL }
            .groupBy { it.category }
            .maxByOrNull { (_, list) ->
                list.sumOf { it.launchCount * 5 + (it.screenTimeMillis / 60_000L).toInt() + 1 }
            }?.key ?: AppCategory.PRODUCTIVITY
    }

    val personaTitle = when (topCategory) {
        AppCategory.GAMES -> "Oyun Efsanesi"
        AppCategory.MEDIA -> "Medya Gezgini"
        AppCategory.PRODUCTIVITY -> "Üretkenlik Kaptanı"
        AppCategory.SOCIAL -> "Bağlantı Ustası"
        AppCategory.TOOLS -> "Hız Mimarı"
        else -> "Aero Kaşifi"
    }

    val posterBrush = remember(wallpaper) {
        Brush.linearGradient(
            listOf(wallpaper.skyTop, wallpaper.skyMid, wallpaper.hillBack),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(posterBrush)
            .border(
                width = if (wallpaper.isAero) 1.8.dp else 1.2.dp,
                color = if (wallpaper.isAero) Color.White.copy(alpha = 0.9f) else wallpaper.primaryGlow.copy(alpha = 0.5f),
                shape = RoundedCornerShape(28.dp),
            ),
    ) {
        // Subtle scrim for crisp white typography across both dark cosmic and bright Aero themes
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(if (wallpaper.isAero) Color(0x33003B5C) else Color(0x28000000)),
        )
        // Glossy curved Frutiger Aero top reflection ribbon
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x62FFFFFF), Color.Transparent),
                    ),
                ),
        )

        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.28f))
                        .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "HAFTALIK ÖZET • WRAPPED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = state.preferences.wallpaper.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = personaTitle,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
            )
            Text(
                text = "En baskın kategori: ${topCategory.label}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3 glossy stat pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WrappedMetricPill(
                    label = "TOPLAM AÇILIŞ",
                    value = "${state.totalLaunchesFromDesk}x",
                    modifier = Modifier.weight(1f),
                )
                WrappedMetricPill(
                    label = if (state.totalScreenTime24hMillis > 0) "EKRAN SÜRESİ" else "AÇIK KALMA",
                    value = if (state.totalScreenTime24hMillis > 0) {
                        Formatters.formatDuration(state.totalScreenTime24hMillis)
                    } else {
                        Formatters.formatUptime(state.telemetry.uptimeMillis)
                    },
                    modifier = Modifier.weight(1.15f),
                )
                WrappedMetricPill(
                    label = "UYGULAMA",
                    value = "${state.apps.size}",
                    modifier = Modifier.weight(0.85f),
                )
            }

            if (topApp != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.24f))
                        .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (topApp.icon != null) {
                        Image(
                            bitmap = topApp.icon,
                            contentDescription = topApp.label,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.2.dp, Color.White, RoundedCornerShape(12.dp)),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(AeroSun),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(topApp.label.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HAFTANIN YILDIZI",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Text(
                            text = topApp.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = if (topApp.screenTimeMillis > 0) {
                            Formatters.formatDuration(topApp.screenTimeMillis)
                        } else if (topApp.launchCount > 0) {
                            "${topApp.launchCount}x"
                        } else {
                            "Favori"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    val shareText = buildString {
                        appendLine("✨ NovaDesk Haftalık Özeti (${state.preferences.wallpaper.title})")
                        appendLine("• Rozet: $personaTitle")
                        appendLine("• En Baskın Kategori: ${topCategory.label}")
                        appendLine("• Toplam Açılış: ${state.totalLaunchesFromDesk}x")
                        if (state.totalScreenTime24hMillis > 0) {
                            appendLine("• Bugünkü Ekran Süresi: ${Formatters.formatDuration(state.totalScreenTime24hMillis)}")
                        }
                        if (topApp != null) {
                            appendLine("• Haftanın Yıldızı: ${topApp.label}")
                        }
                        appendLine("• Yüklü Uygulama: ${state.apps.size}")
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    try {
                        context.startActivity(Intent.createChooser(intent, "Özeti Paylaş"))
                    } catch (_: Exception) {
                        // ignore safely
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = if (wallpaper.isAero) Color(0xFF0369A1) else Color(0xFF0F172A),
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("wrapped_share_button"),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Haftalık Özeti Paylaş", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun WrappedMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.24f))
            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
