package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppItem
import com.example.data.SpotlightCommand
import com.example.ui.theme.NovaTheme

@Composable
fun SpotlightOverlay(
    visible: Boolean,
    query: String,
    apps: List<AppItem>,
    commands: List<SpotlightCommand>,
    accentColor: Color,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onLaunchApp: (AppItem) -> Unit,
    onInspectApp: (AppItem) -> Unit,
    onRunCommand: (SpotlightCommand) -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(
            initialScale = 0.93f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        ),
        exit = fadeOut() + scaleOut(targetScale = 0.95f),
    ) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(visible) {
            if (visible) {
                try {
                    focusRequester.requestFocus()
                } catch (_: Exception) {
                }
            }
        }

        val q = query.trim().lowercase()
        val matchedApps = remember(apps, q) {
            if (q.isEmpty()) apps.sortedByDescending { it.launchCount }.take(8)
            else apps.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }.take(16)
        }
        val matchedCommands = remember(commands, q) {
            if (q.isEmpty()) commands
            else commands.filter {
                it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
            }
        }

        val tokens = NovaTheme.tokens
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.overlayScrim)
                .clickable(onClick = onDismiss)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            GlassCard(
                shape = RoundedCornerShape(30.dp),
                accentBorder = if (tokens.isAero) Color.White else accentColor.copy(alpha = 0.5f),
                fillColor = tokens.cardFillElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .heightIn(max = 620.dp)
                    .clickable(enabled = false) {},
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            placeholder = {
                                Text("Uygulama veya hızlı komut ara…", color = tokens.textTertiary)
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = accentColor)
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { onQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Temizle", tint = tokens.textSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = tokens.inputUnfocusedBorder,
                                focusedContainerColor = tokens.inputFocusedBg,
                                unfocusedContainerColor = tokens.inputUnfocusedBg,
                                focusedTextColor = tokens.textPrimary,
                                unfocusedTextColor = tokens.textPrimary,
                                cursorColor = accentColor,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                                .testTag("spotlight_search_input"),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("spotlight_close_button"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = tokens.textSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (matchedApps.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (q.isEmpty()) "HIZLI ERİŞİM" else "UYGULAMALAR (${matchedApps.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                )
                            }
                            items(matchedApps.chunked(4)) { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowItems.forEach { app ->
                                        AppIconTile(
                                            app = app,
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onInspectApp(app) },
                                            iconSize = 52.dp,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(4 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        if (matchedCommands.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "SİSTEM KOMUTLARI",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textSecondary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                )
                            }
                            items(matchedCommands, key = { it.id }) { cmd ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.subTileBg)
                                        .border(1.dp, tokens.subTileBorder, RoundedCornerShape(16.dp))
                                        .clickable { onRunCommand(cmd) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("spotlight_cmd_${cmd.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(cmd.accent.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = cmd.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cmd.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = tokens.textPrimary,
                                        )
                                        Text(
                                            text = cmd.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        if (matchedApps.isEmpty() && matchedCommands.isEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = tokens.textTertiary,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Eşleşen uygulama bulunamadı",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textPrimary,
                                    )
                                    Text(
                                        text = "Farklı bir anahtar kelime dene.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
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
