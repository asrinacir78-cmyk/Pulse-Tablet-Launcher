package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppItem
import com.example.data.LauncherTab
import com.example.ui.theme.NovaTheme
import kotlin.math.abs

/**
 * Iconic Frutiger Aero glossy translucent pearl-aqua tablet dock with top glass sheen
 * and smooth horizontal drag magnification.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingDockBar(
    activeTab: LauncherTab,
    dockedApps: List<AppItem>,
    isCompact: Boolean,
    accentColor: Color,
    onSelectTab: (LauncherTab) -> Unit,
    onOpenSpotlight: () -> Unit,
    onLaunchApp: (AppItem) -> Unit,
    onInspectApp: (AppItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = NovaTheme.tokens
    val haptic = LocalHapticFeedback.current
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var dockWidthPx by remember { mutableStateOf(1f) }
    val showDockApps = if (isCompact) emptyList() else dockedApps.take(5)

    val dockBgBrush = remember(tokens.isAero) {
        Brush.verticalGradient(tokens.dockGradient)
    }
    val dockBorderBrush = remember(accentColor, tokens.isAero) {
        Brush.verticalGradient(
            listOf(
                tokens.dockBorderTop,
                accentColor.copy(alpha = if (tokens.isAero) 0.55f else 0.42f),
            ),
        )
    }
    val searchOrbBrush = remember(accentColor, tokens.isAero) {
        Brush.verticalGradient(
            listOf(tokens.searchOrbTop, accentColor),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .onSizeChanged { dockWidthPx = it.width.coerceAtLeast(1).toFloat() }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> dragFraction = (offset.x / dockWidthPx).coerceIn(0f, 1f) },
                        onDragEnd = { dragFraction = null },
                        onDragCancel = { dragFraction = null },
                        onHorizontalDrag = { change, _ ->
                            dragFraction = (change.position.x / dockWidthPx).coerceIn(0f, 1f)
                        },
                    )
                }
                .clip(RoundedCornerShape(30.dp))
                .background(dockBgBrush)
                .border(
                    width = 1.6.dp,
                    brush = dockBorderBrush,
                    shape = RoundedCornerShape(30.dp),
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            DockNavItem(
                label = "Masaüstü",
                selected = activeTab == LauncherTab.DESKTOP,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                accentColor = accentColor,
                testTag = "nav_desktop",
                onClick = { onSelectTab(LauncherTab.DESKTOP) },
            )
            DockNavItem(
                label = "Uyg.",
                selected = activeTab == LauncherTab.APPS,
                selectedIcon = Icons.Rounded.Apps,
                unselectedIcon = Icons.Outlined.Apps,
                accentColor = accentColor,
                testTag = "nav_apps",
                onClick = { onSelectTab(LauncherTab.APPS) },
            )
            DockNavItem(
                label = "Analiz",
                selected = activeTab == LauncherTab.STATS,
                selectedIcon = Icons.Rounded.Analytics,
                unselectedIcon = Icons.Outlined.Analytics,
                accentColor = accentColor,
                testTag = "nav_stats",
                onClick = { onSelectTab(LauncherTab.STATS) },
            )
            DockNavItem(
                label = "Stüdyo",
                selected = activeTab == LauncherTab.STUDIO,
                selectedIcon = Icons.Rounded.Tune,
                unselectedIcon = Icons.Outlined.Tune,
                accentColor = accentColor,
                testTag = "nav_studio",
                onClick = { onSelectTab(LauncherTab.STUDIO) },
            )

            // Glossy Frutiger Aero crystal search orb
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(searchOrbBrush)
                .border(1.5.dp, if (tokens.isAero) Color.White else Color.White.copy(alpha = 0.45f), CircleShape)
                .clickable(onClick = onOpenSpotlight)
                .testTag("dock_spotlight_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Ara",
                    tint = if (tokens.isAero) Color.White else tokens.buttonOnAccent,
                    modifier = Modifier.size(22.dp),
                )
            }

            if (showDockApps.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .width(1.dp)
                        .height(32.dp)
                        .background(accentColor.copy(alpha = 0.28f)),
                )
                showDockApps.forEachIndexed { idx, app ->
                    val approxPos = (idx + 5.5f) / (showDockApps.size + 5.5f)
                    val closeness = dragFraction?.let { (1f - abs(it - approxPos) * 4.2f).coerceIn(0f, 1f) } ?: 0f
                    val magScale by animateFloatAsState(
                        targetValue = 1f + closeness * 0.42f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
                        label = "dock_mag_$idx",
                    )
                    val liftDp by animateDpAsState(
                        targetValue = (-10f * closeness).dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                        label = "dock_lift_$idx",
                    )

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = magScale
                                scaleY = magScale
                                translationY = liftDp.toPx()
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = { onLaunchApp(app) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onInspectApp(app)
                                },
                            )
                            .testTag("dock_app_${app.packageName}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, tokens.iconRim, RoundedCornerShape(12.dp)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(app.accentColor.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(app.label.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (app.launchCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .size(width = 12.dp, height = 3.5.dp)
                                    .clip(CircleShape)
                                    .background(accentColor),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val tokens = NovaTheme.tokens
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.20f) else Color.Transparent,
        label = "dock_nav_bg",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) accentColor else tokens.textSecondary,
        label = "dock_nav_tint",
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "dock_nav_scale",
    )

    Column(
        modifier = Modifier
            .testTag(testTag)
            .size(width = 62.dp, height = 50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) (if (tokens.isAero) Color.White.copy(alpha = 0.9f) else accentColor.copy(alpha = 0.45f)) else Color.Transparent,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (selected) tokens.textPrimary else tokens.textSecondary,
            maxLines = 1,
        )
    }
}
