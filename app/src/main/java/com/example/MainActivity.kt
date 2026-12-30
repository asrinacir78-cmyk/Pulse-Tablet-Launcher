package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LauncherTab
import com.example.ui.LauncherViewModel
import com.example.ui.components.AppActionSheet
import com.example.ui.components.BootHudOverlay
import com.example.ui.components.DynamicIslandOverlay
import com.example.ui.components.FloatingDockBar
import com.example.ui.components.LaunchBurstOverlay
import com.example.ui.components.SpatialBackground
import com.example.ui.components.SpotlightOverlay
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.DesktopScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TelemetryScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContent {
            NovaDeskApp(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshStatusOnResume()
        viewModel.startSensors()
    }

    override fun onPause() {
        super.onPause()
        viewModel.stopSensors()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.closeSpotlight()
            viewModel.dismissAppSheet()
            viewModel.selectTab(LauncherTab.DESKTOP)
        }
    }
}

@Composable
private fun NovaDeskApp(viewModel: LauncherViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = state.activeTab.index,
        pageCount = { LauncherTab.entries.size },
    )

    val defaultRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshStatusOnResume()
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.toggleSystemOverlayService()
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val toggleSystemOverlayWithPermission = {
        if (!state.islandSnapshot.isOverlayServiceRunning && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.toggleSystemOverlayService()
            }
        } else {
            viewModel.toggleSystemOverlayService()
        }
        Unit
    }

    val requestDefaultLauncher = {
        try {
            val intent = viewModel.telemetryRepo.getRequestDefaultLauncherIntent()
            defaultRoleLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.telemetryRepo.openHomeSettingsFallback()
        }
    }

    // Keep pager synchronized with ViewModel tab selection
    LaunchedEffect(state.activeTab) {
        if (pagerState.currentPage != state.activeTab.index) {
            pagerState.animateScrollToPage(state.activeTab.index)
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        val tab = LauncherTab.entries.getOrElse(pagerState.currentPage) { LauncherTab.DESKTOP }
        if (state.activeTab != tab) {
            viewModel.selectTab(tab)
        }
    }

    // Return smoothly to Desktop on Back from secondary pages when running as launcher/app
    BackHandler(enabled = !state.isSpotlightOpen && !state.isIslandExpanded && state.selectedAppForSheet == null && pagerState.currentPage != 0) {
        scope.launch { pagerState.animateScrollToPage(0) }
    }

    MyApplicationTheme(isAero = state.preferences.wallpaper.isAero) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight
            val isCompact = maxWidth < 600.dp
            val wallpaper = state.preferences.wallpaper
            val safeTopInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)

        // Continuous animated cosmic wallpaper + batched particles (pauses during active swipes for silky FPS)
        SpatialBackground(
            wallpaper = wallpaper,
            motionProfile = state.preferences.motionProfile,
            showParticles = state.preferences.showParticles,
            pauseAnimations = pagerState.isScrollInProgress || state.showBootHud,
            tiltFlow = viewModel.tiltOffset,
            enableTiltParallax = state.preferences.enableTiltParallax,
        )

        // Smooth depth-parallax workspace pager (renders active page only for zero jank)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(safeTopInsets)
                .padding(top = if (state.preferences.dynamicIslandEnabled || state.islandSnapshot.isOverlayServiceRunning) 54.dp else 0.dp),
            beyondViewportPageCount = 0,
        ) { page ->
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = lerp(1f, 0.94f, absOffset)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(1f, 0.55f, absOffset)
                    },
            ) {
                when (LauncherTab.entries.getOrElse(page) { LauncherTab.DESKTOP }) {
                    LauncherTab.DESKTOP -> DesktopScreen(
                        state = state,
                        onRequestDefaultLauncher = requestDefaultLauncher,
                        onOpenSpotlight = viewModel::openSpotlight,
                        onNavigateTab = { tab -> scope.launch { pagerState.animateScrollToPage(tab.index) } },
                        onLaunchApp = viewModel::launchAppWithAnimation,
                        onInspectApp = viewModel::openAppSheet,
                    )
                    LauncherTab.APPS -> AppDrawerScreen(
                        state = state,
                        onSearchChange = viewModel::updateDrawerSearch,
                        onSelectCategory = viewModel::selectCategory,
                        onSelectSort = viewModel::selectSortOrder,
                        onLaunchApp = viewModel::launchAppWithAnimation,
                        onInspectApp = viewModel::openAppSheet,
                    )
                    LauncherTab.STATS -> TelemetryScreen(
                        state = state,
                        onOpenUsageAccess = { viewModel.telemetryRepo.openUsageAccessSettings() },
                        onLaunchApp = viewModel::launchAppWithAnimation,
                    )
                    LauncherTab.STUDIO -> StudioScreen(
                        state = state,
                        onRequestDefaultLauncher = requestDefaultLauncher,
                        onOpenHomeSettings = { viewModel.telemetryRepo.openHomeSettingsFallback() },
                        onOpenUsageAccess = { viewModel.telemetryRepo.openUsageAccessSettings() },
                        onRefreshApps = viewModel::refreshAppsAndStatus,
                        onSelectWallpaper = viewModel::setWallpaper,
                        onSelectMotion = viewModel::setMotionProfile,
                        onToggle24Hour = viewModel::set24HourClock,
                        onToggleParticles = viewModel::setShowParticles,
                        onToggleTilt = viewModel::setTiltParallax,
                        onToggleBootHud = viewModel::setBootHudEnabled,
                        onToggleDynamicIsland = viewModel::setDynamicIslandEnabled,
                        onToggleSystemOverlay = toggleSystemOverlayWithPermission,
                        onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                        onOpenOverlayPermission = viewModel::openOverlayPermissionSettings,
                        onReplayBootHud = viewModel::replayBootHud,
                        onSetGridOffset = viewModel::setGridColumnsOffset,
                    )
                }
            }
        }

        // Magnetic Floating Dock Bar pinned to bottom safe area
        FloatingDockBar(
            activeTab = state.activeTab,
            dockedApps = state.dockedApps,
            isCompact = isCompact,
            accentColor = wallpaper.primaryGlow,
            onSelectTab = { tab -> scope.launch { pagerState.animateScrollToPage(tab.index) } },
            onOpenSpotlight = viewModel::openSpotlight,
            onLaunchApp = viewModel::launchAppWithAnimation,
            onInspectApp = viewModel::openAppSheet,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // Morphing Spotlight Command Palette Overlay
        SpotlightOverlay(
            visible = state.isSpotlightOpen,
            query = state.spotlightQuery,
            apps = state.apps,
            commands = viewModel.spotlightCommands,
            accentColor = wallpaper.primaryGlow,
            onQueryChange = viewModel::updateSpotlightQuery,
            onDismiss = viewModel::closeSpotlight,
            onLaunchApp = viewModel::launchAppWithAnimation,
            onInspectApp = viewModel::openAppSheet,
            onRunCommand = { cmd -> viewModel.runSpotlightCommand(cmd.id, requestDefaultLauncher) },
        )

        // Long-press app inspector bottom sheet
        AppActionSheet(
            app = state.selectedAppForSheet,
            onDismiss = viewModel::dismissAppSheet,
            onLaunch = viewModel::launchAppWithAnimation,
            onToggleDock = viewModel::toggleDock,
            onToggleFavorite = viewModel::toggleFavorite,
            onOpenInfo = viewModel::openAppInfo,
        )

        // Always-on-top adaptive iPhone Dynamic Island (auto-hides in-app duplicate when system-wide overlay is active)
        DynamicIslandOverlay(
            visible = state.preferences.dynamicIslandEnabled && !state.islandSnapshot.isOverlayServiceRunning && !state.showBootHud,
            expanded = state.isIslandExpanded,
            isLandscape = isLandscape,
            nowMillis = state.nowMillis,
            is24Hour = state.preferences.is24HourClock,
            snapshot = state.islandSnapshot,
            accentColor = wallpaper.primaryGlow,
            onToggleExpanded = viewModel::toggleIslandExpanded,
            onCollapse = viewModel::collapseIsland,
            onMediaPlayPause = viewModel::mediaPlayPause,
            onMediaNext = viewModel::mediaNext,
            onMediaPrevious = viewModel::mediaPrevious,
            onMediaSeek = viewModel::mediaSeek,
            onVolumeChange = viewModel::setMediaVolume,
            onOpenMusicApp = viewModel::openMusicApp,
            onToggleTimer = viewModel::toggleIslandTimer,
            onResetTimer = viewModel::resetIslandTimer,
            onSelectTimerPreset = viewModel::setIslandTimerPreset,
            onToggleStopwatch = viewModel::toggleStopwatch,
            onLapStopwatch = viewModel::lapStopwatch,
            onResetStopwatch = viewModel::resetStopwatch,
            onOpenNotification = viewModel::openIslandNotification,
            onDismissNotification = viewModel::dismissIslandNotification,
            onClearNotifications = viewModel::clearIslandNotifications,
            onToggleTorch = viewModel::toggleIslandTorch,
            onCycleRinger = viewModel::cycleIslandRinger,
            onOpenCamera = viewModel::openIslandCamera,
            onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
            onToggleSystemOverlay = toggleSystemOverlayWithPermission,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Full-screen kinetic warp ring animation when launching any app
        LaunchBurstOverlay(event = state.launchBurst)

            // Cinematic 60fps Boot HUD intro overlay (tap anywhere to skip)
            BootHudOverlay(
                visible = state.showBootHud,
                isAero = wallpaper.isAero,
                accentColor = wallpaper.primaryGlow,
                secondaryColor = wallpaper.secondaryGlow,
                onFinished = viewModel::dismissBootHud,
            )
        }
    }
}
