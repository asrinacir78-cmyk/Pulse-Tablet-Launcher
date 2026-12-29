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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppCategory
import com.example.data.AppItem
import com.example.data.AppSortOrder
import com.example.ui.LauncherUiState
import com.example.ui.components.AppIconTile
import com.example.ui.components.GlassCard
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun AppDrawerScreen(
    state: LauncherUiState,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (AppCategory) -> Unit,
    onSelectSort: (AppSortOrder) -> Unit,
    onLaunchApp: (AppItem) -> Unit,
    onInspectApp: (AppItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wallpaper = state.preferences.wallpaper
    val bounce = state.preferences.motionProfile.bounceFactor
    var sortMenuOpen by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val baseCols = when {
            maxWidth >= 960.dp -> 7
            maxWidth >= 700.dp -> 6
            maxWidth >= 500.dp -> 5
            else -> 4
        }
        val isTabletWide = maxWidth >= 700.dp
        val columns = (baseCols + state.preferences.gridColumnsOffset).coerceIn(3, 8)
        val horizontalPad = if (isTabletWide) 28.dp else 16.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPad)
                .padding(top = 12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Uygulama Kütüphanesi",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${state.filteredDrawerApps.size} / ${state.apps.size} uygulama gösteriliyor",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
                Box {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x88101A33))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                            .clickable { sortMenuOpen = true }
                            .padding(horizontal = 14.dp)
                            .testTag("drawer_sort_button"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Sort,
                            contentDescription = "Sırala",
                            tint = wallpaper.primaryGlow,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = state.sortOrder.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                        containerColor = ObsidianSurfaceHigh,
                    ) {
                        AppSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        order.label,
                                        color = if (state.sortOrder == order) wallpaper.primaryGlow else TextPrimary,
                                        fontWeight = if (state.sortOrder == order) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                onClick = {
                                    onSelectSort(order)
                                    sortMenuOpen = false
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search bar
            OutlinedTextField(
                value = state.drawerSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Uygulama adı veya paket ara…", color = TextTertiary) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = wallpaper.primaryGlow)
                },
                trailingIcon = {
                    if (state.drawerSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Temizle", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = wallpaper.primaryGlow,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedContainerColor = Color(0x880B1429),
                    unfocusedContainerColor = Color(0x660B1429),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_search_input"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category filter pills
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(AppCategory.entries) { cat ->
                    val selected = state.selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) cat.accent.copy(alpha = 0.24f) else Color(0x55101A33),
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) cat.accent else Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable { onSelectCategory(cat) }
                            .padding(horizontal = 16.dp)
                            .testTag("category_chip_${cat.name}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) cat.accent else TextSecondary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // App Grid
            if (state.isLoadingApps) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = wallpaper.primaryGlow)
                }
            } else if (state.filteredDrawerApps.isEmpty()) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = TextTertiary,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Eşleşen uygulama bulunamadı",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Kategori filtresini temizle veya başka bir kelime dene.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 118.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(
                        items = state.filteredDrawerApps,
                        key = { _, app -> app.packageName },
                    ) { index, app ->
                        StaggeredEntrance(
                            index = index.coerceAtMost(12),
                            bounceFactor = bounce,
                            offsetY = 18.dp,
                        ) {
                            AppIconTile(
                                app = app,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onInspectApp(app) },
                                iconSize = if (isTabletWide) 62.dp else 54.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}
