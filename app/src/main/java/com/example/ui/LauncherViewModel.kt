package com.example.ui

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppCategory
import com.example.data.AppItem
import com.example.data.AppSortOrder
import com.example.data.DeviceTelemetryRepository
import com.example.data.LaunchBurstEvent
import com.example.data.LauncherPreferences
import com.example.data.LauncherPreferencesRepository
import com.example.data.LauncherTab
import com.example.data.MotionProfile
import com.example.data.SpotlightCommand
import com.example.data.SystemTelemetry
import com.example.data.TelemetryHistory
import com.example.data.TiltSensorMonitor
import com.example.data.UsageAppEntry
import com.example.data.WallpaperTheme
import com.example.island.DynamicIslandHub
import com.example.island.DynamicIslandSnapshot
import com.example.island.IslandNotificationItem
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricIris
import com.example.ui.theme.SkyPulse
import com.example.ui.theme.SolarAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LauncherUiState(
    val activeTab: LauncherTab = LauncherTab.DESKTOP,
    val nowMillis: Long = System.currentTimeMillis(),
    val isLoadingApps: Boolean = true,
    val apps: List<AppItem> = emptyList(),
    val usageStats: List<UsageAppEntry> = emptyList(),
    val telemetry: SystemTelemetry = SystemTelemetry(),
    val history: TelemetryHistory = TelemetryHistory(),
    val preferences: LauncherPreferences = LauncherPreferences(),
    val isDefaultLauncher: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val selectedCategory: AppCategory = AppCategory.ALL,
    val sortOrder: AppSortOrder = AppSortOrder.NAME,
    val drawerSearchQuery: String = "",
    val isSpotlightOpen: Boolean = false,
    val spotlightQuery: String = "",
    val selectedAppForSheet: AppItem? = null,
    val launchBurst: LaunchBurstEvent? = null,
    val showBootHud: Boolean = true,
    val islandSnapshot: DynamicIslandSnapshot = DynamicIslandSnapshot(),
    val isIslandExpanded: Boolean = false,
) {
    val dockedApps: List<AppItem>
        get() {
            if (apps.isEmpty()) return emptyList()
            val byPkg = apps.associateBy { it.packageName }
            val pinned = preferences.dockedPackages.mapNotNull { byPkg[it] }
            return if (pinned.isNotEmpty()) pinned else apps.take(5)
        }

    val favoriteApps: List<AppItem>
        get() = apps.filter { it.isFavorite }

    val recentApps: List<AppItem>
        get() {
            val byPkg = apps.associateBy { it.packageName }
            return preferences.recentPackages.mapNotNull { byPkg[it] }.take(8)
        }

    val topLaunchedApps: List<AppItem>
        get() = apps.filter { it.launchCount > 0 || it.screenTimeMillis > 0L }
            .sortedWith(
                compareByDescending<AppItem> { it.screenTimeMillis }
                    .thenByDescending { it.launchCount }
                    .thenBy { it.label.lowercase() },
            )
            .take(8)

    val filteredDrawerApps: List<AppItem>
        get() {
            val query = drawerSearchQuery.trim().lowercase()
            val filtered = apps.filter { app ->
                val catMatch = selectedCategory == AppCategory.ALL || app.category == selectedCategory
                val queryMatch = query.isEmpty() ||
                    app.label.lowercase().contains(query) ||
                    app.packageName.lowercase().contains(query)
                catMatch && queryMatch
            }
            return when (sortOrder) {
                AppSortOrder.NAME -> filtered.sortedBy { it.label.lowercase() }
                AppSortOrder.MOST_USED -> filtered.sortedWith(
                    compareByDescending<AppItem> { it.screenTimeMillis }
                        .thenByDescending { it.launchCount }
                        .thenBy { it.label.lowercase() },
                )
                AppSortOrder.RECENT_INSTALLED -> filtered.sortedByDescending { it.firstInstallTime }
                AppSortOrder.SIZE -> filtered.sortedByDescending { it.apkSizeBytes }
            }
        }

    val totalScreenTime24hMillis: Long
        get() = usageStats.sumOf { it.screenTimeMillis }

    val totalLaunchesFromDesk: Int
        get() = preferences.launchCounts.values.sum()
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = LauncherPreferencesRepository(application)
    val telemetryRepo = DeviceTelemetryRepository(application)
    private val tiltMonitor = TiltSensorMonitor(application)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    val tiltOffset: StateFlow<Offset> = tiltMonitor.tilt

    private var rawApps: List<AppItem> = emptyList()
    private var usageByPkg: Map<String, UsageAppEntry> = emptyMap()
    private var latestPrefs: LauncherPreferences = LauncherPreferences()
    private var isAppVisible: Boolean = true

    private val historyLimit = 24

    val spotlightCommands = listOf(
        SpotlightCommand("cmd_default", "Varsayılan Başlatıcı Yap", "Ana ekran rolünü NovaDesk olarak ayarla", CyberCyan),
        SpotlightCommand("cmd_usage", "Kullanım Erişimi İzinleri", "Uygulama ekran sürelerini etkinleştir", ElectricIris),
        SpotlightCommand("cmd_wifi", "Wi-Fi Ayarları", "Kablosuz ağ bağlantılarını aç", SkyPulse),
        SpotlightCommand("cmd_display", "Ekran Ayarları", "Parlaklık ve yenileme hızı ayarları", SolarAmber),
        SpotlightCommand("cmd_battery", "Pil ve Güç Ayarları", "Pil tüketimi ve şarj optimizasyonu", AuroraEmerald),
        SpotlightCommand("cmd_stats", "Canlı İstatistik Merkezi", "Detaylı sistem telemetrisine geç", CyberCyan),
    )

    private var hasHandledInitialBootPref = false

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                latestPrefs = prefs
                tiltMonitor.setEnabled(prefs.enableTiltParallax)
                if (isAppVisible && prefs.enableTiltParallax) {
                    tiltMonitor.start()
                }
                val shouldShowInitialBoot = if (!hasHandledInitialBootPref) {
                    hasHandledInitialBootPref = true
                    prefs.bootHudEnabled
                } else {
                    _uiState.value.showBootHud
                }
                DynamicIslandHub.syncThemeAndClock(prefs.wallpaper.isAero, prefs.is24HourClock)
                _uiState.update { state ->
                    state.copy(
                        preferences = prefs,
                        apps = enrichApps(rawApps, prefs, usageByPkg),
                        showBootHud = shouldShowInitialBoot,
                    )
                }
            }
        }

        // Mirror shared real-time Dynamic Island hub (media, notifications, calls, timer, stopwatch, torch, ringer)
        viewModelScope.launch {
            DynamicIslandHub.refreshPermissionsAndDevice(getApplication())
            DynamicIslandHub.state.collect { snap ->
                _uiState.update { it.copy(islandSnapshot = snap) }
            }
        }

        // Load installed apps & status
        refreshAppsAndStatus()

        // Lightweight clock, Dynamic Island hardware & telemetry loop
        viewModelScope.launch {
            delay(450L)
            while (true) {
                if (isAppVisible && !_uiState.value.showBootHud) {
                    DynamicIslandHub.clearExpiredBanner()
                    DynamicIslandHub.refreshPermissionsAndDevice(getApplication())
                    val tab = _uiState.value.activeTab
                    if (tab == LauncherTab.DESKTOP || tab == LauncherTab.STATS) {
                        sampleTelemetryAndClock()
                    } else {
                        _uiState.update { it.copy(nowMillis = System.currentTimeMillis()) }
                    }
                }
                delay(1800L)
            }
        }

        // Smooth timer/stopwatch tick loop active only when running inside NovaDesk and overlay service isn't ticking it
        viewModelScope.launch {
            while (true) {
                val snap = _uiState.value.islandSnapshot
                val overlayRunning = snap.isOverlayServiceRunning
                if (!overlayRunning && snap.timer.isRunning) {
                    delay(1000L)
                    DynamicIslandHub.tickTimerOneSecond()
                } else if (snap.stopwatch.isRunning && _uiState.value.isIslandExpanded) {
                    delay(120L)
                    // Trigger Compose recomposition smoothly while viewing stopwatch tenths
                    _uiState.update { it.copy(nowMillis = System.currentTimeMillis()) }
                } else {
                    delay(800L)
                }
            }
        }

        // Refresh UsageStats softly every 20s only while visible on Stats tab
        viewModelScope.launch {
            while (true) {
                delay(20_000L)
                if (isAppVisible && _uiState.value.hasUsageAccess && _uiState.value.activeTab == LauncherTab.STATS) {
                    refreshUsageStats()
                }
            }
        }
    }

    fun startSensors() {
        isAppVisible = true
        tiltMonitor.setEnabled(latestPrefs.enableTiltParallax)
        if (latestPrefs.enableTiltParallax) {
            tiltMonitor.start()
        }
    }

    fun stopSensors() {
        isAppVisible = false
        tiltMonitor.stop()
    }

    fun refreshStatusOnResume() {
        val isDefault = telemetryRepo.isDefaultLauncher()
        val hasUsage = telemetryRepo.hasUsageAccess()
        DynamicIslandHub.refreshPermissionsAndDevice(getApplication())
        _uiState.update {
            it.copy(
                isDefaultLauncher = isDefault,
                hasUsageAccess = hasUsage,
            )
        }
        viewModelScope.launch {
            if (hasUsage) refreshUsageStats()
        }
    }

    fun refreshAppsAndStatus() {
        viewModelScope.launch {
            val isDefault = telemetryRepo.isDefaultLauncher()
            val hasUsage = telemetryRepo.hasUsageAccess()
            val queried = telemetryRepo.queryInstalledApps()
            rawApps = queried

            // Seed smart default dock icons on very first run
            if (latestPrefs.dockedPackages.isEmpty() && queried.isNotEmpty()) {
                val preferredKeywords = listOf("chrome", "browser", "settings", "camera", "gallery", "photo", "play", "youtube", "gmail", "calendar")
                val smartPick = queried
                    .sortedByDescending { app ->
                        val hay = "${app.packageName} ${app.label}".lowercase()
                        preferredKeywords.count { it in hay }
                    }
                    .take(5)
                    .map { it.packageName }
                prefsRepo.seedDefaultDockIfEmpty(smartPick)
            }

            _uiState.update { state ->
                state.copy(
                    isLoadingApps = false,
                    isDefaultLauncher = isDefault,
                    hasUsageAccess = hasUsage,
                    apps = enrichApps(rawApps, latestPrefs, usageByPkg),
                )
            }

            if (hasUsage) {
                refreshUsageStats()
            }
            sampleTelemetryAndClock()
        }
    }

    private suspend fun refreshUsageStats() {
        val map = rawApps.associateBy { it.packageName }
        val entries = telemetryRepo.readUsageStats24h(map)
        usageByPkg = entries.associateBy { it.packageName }
        _uiState.update { state ->
            state.copy(
                usageStats = entries,
                apps = enrichApps(rawApps, latestPrefs, usageByPkg),
            )
        }
    }

    private suspend fun sampleTelemetryAndClock() {
        val total = rawApps.size
        val userCount = rawApps.count { !it.isSystemApp }
        val sysCount = rawApps.count { it.isSystemApp }
        val snap = telemetryRepo.readSystemTelemetry(
            totalInstalledApps = total,
            userAppsCount = userCount,
            systemAppsCount = sysCount,
        )
        _uiState.update { state ->
            val h = state.history
            val newHistory = TelemetryHistory(
                ramSamples = (h.ramSamples + snap.usedRamPercent).takeLast(historyLimit),
                cpuSamples = (h.cpuSamples + snap.cpuLoadEstimate).takeLast(historyLimit),
                rxSamples = (h.rxSamples + snap.networkDownKbps).takeLast(historyLimit),
                txSamples = (h.txSamples + snap.networkUpKbps).takeLast(historyLimit),
            )
            state.copy(
                nowMillis = System.currentTimeMillis(),
                telemetry = snap,
                history = newHistory,
            )
        }
    }

    private fun enrichApps(
        base: List<AppItem>,
        prefs: LauncherPreferences,
        usageMap: Map<String, UsageAppEntry>,
    ): List<AppItem> {
        val dockSet = prefs.dockedPackages.toSet()
        return base.map { app ->
            app.copy(
                launchCount = prefs.launchCounts[app.packageName] ?: 0,
                screenTimeMillis = usageMap[app.packageName]?.screenTimeMillis ?: 0L,
                isFavorite = prefs.favoritePackages.contains(app.packageName),
                isDocked = dockSet.contains(app.packageName),
            )
        }
    }

    fun selectTab(tab: LauncherTab) {
        _uiState.update { it.copy(activeTab = tab, isSpotlightOpen = false) }
    }

    fun selectCategory(category: AppCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectSortOrder(order: AppSortOrder) {
        _uiState.update { it.copy(sortOrder = order) }
    }

    fun updateDrawerSearch(query: String) {
        _uiState.update { it.copy(drawerSearchQuery = query) }
    }

    fun openSpotlight() {
        _uiState.update { it.copy(isSpotlightOpen = true, spotlightQuery = "", isIslandExpanded = false) }
    }

    fun closeSpotlight() {
        _uiState.update { it.copy(isSpotlightOpen = false, spotlightQuery = "") }
    }

    fun updateSpotlightQuery(query: String) {
        _uiState.update { it.copy(spotlightQuery = query) }
    }

    fun openAppSheet(app: AppItem) {
        _uiState.update { it.copy(selectedAppForSheet = app) }
    }

    fun dismissAppSheet() {
        _uiState.update { it.copy(selectedAppForSheet = null) }
    }

    fun launchAppWithAnimation(app: AppItem) {
        val burstId = System.nanoTime()
        _uiState.update {
            it.copy(
                isSpotlightOpen = false,
                selectedAppForSheet = null,
                launchBurst = LaunchBurstEvent(
                    id = burstId,
                    packageName = app.packageName,
                    label = app.label,
                    accentColor = app.accentColor,
                    icon = app.icon,
                ),
            )
        }
        viewModelScope.launch {
            prefsRepo.recordAppLaunch(app.packageName)
            delay(110L)
            telemetryRepo.launchApp(app.packageName)
            delay(220L)
            _uiState.update { state ->
                if (state.launchBurst?.id == burstId) state.copy(launchBurst = null) else state
            }
        }
    }

    fun toggleDock(app: AppItem) {
        viewModelScope.launch {
            prefsRepo.toggleDockPackage(app.packageName)
            _uiState.update { state ->
                val updated = state.selectedAppForSheet?.let {
                    if (it.packageName == app.packageName) it.copy(isDocked = !it.isDocked) else it
                }
                state.copy(selectedAppForSheet = updated)
            }
        }
    }

    fun toggleFavorite(app: AppItem) {
        viewModelScope.launch {
            prefsRepo.toggleFavorite(app.packageName)
            _uiState.update { state ->
                val updated = state.selectedAppForSheet?.let {
                    if (it.packageName == app.packageName) it.copy(isFavorite = !it.isFavorite) else it
                }
                state.copy(selectedAppForSheet = updated)
            }
        }
    }

    fun openAppInfo(app: AppItem) {
        _uiState.update { it.copy(selectedAppForSheet = null) }
        telemetryRepo.openAppInfo(app.packageName)
    }

    fun runSpotlightCommand(commandId: String, onRequestDefaultLauncher: () -> Unit) {
        closeSpotlight()
        when (commandId) {
            "cmd_default" -> onRequestDefaultLauncher()
            "cmd_usage" -> telemetryRepo.openUsageAccessSettings()
            "cmd_wifi" -> telemetryRepo.openSystemAction(Settings.ACTION_WIFI_SETTINGS)
            "cmd_display" -> telemetryRepo.openSystemAction(Settings.ACTION_DISPLAY_SETTINGS)
            "cmd_battery" -> telemetryRepo.openSystemAction(Intent.ACTION_POWER_USAGE_SUMMARY)
            "cmd_stats" -> selectTab(LauncherTab.STATS)
        }
    }

    fun setWallpaper(theme: WallpaperTheme) {
        viewModelScope.launch { prefsRepo.setWallpaper(theme) }
    }

    fun setMotionProfile(profile: MotionProfile) {
        viewModelScope.launch { prefsRepo.setMotionProfile(profile) }
    }

    fun set24HourClock(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.set24HourClock(enabled) }
    }

    fun setShowParticles(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowParticles(enabled) }
    }

    fun setTiltParallax(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setTiltParallax(enabled) }
    }

    fun setBootHudEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBootHudEnabled(enabled) }
    }

    fun setDynamicIslandEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDynamicIslandEnabled(enabled) }
        if (!enabled) _uiState.update { it.copy(isIslandExpanded = false) }
    }

    fun toggleIslandExpanded() {
        DynamicIslandHub.refreshPermissionsAndDevice(getApplication())
        _uiState.update { it.copy(isIslandExpanded = !it.isIslandExpanded) }
    }

    fun collapseIsland() {
        _uiState.update { it.copy(isIslandExpanded = false) }
    }

    fun mediaPlayPause() = DynamicIslandHub.togglePlayPause(getApplication())

    fun mediaNext() = DynamicIslandHub.skipNext(getApplication())

    fun mediaPrevious() = DynamicIslandHub.skipPrevious(getApplication())

    fun mediaSeek(positionMs: Long) = DynamicIslandHub.seekTo(positionMs)

    fun setMediaVolume(percent: Int) = DynamicIslandHub.setMediaVolume(getApplication(), percent)

    fun openMusicApp() {
        collapseIsland()
        DynamicIslandHub.openActiveMusicApp(getApplication())
    }

    fun toggleIslandTimer() = DynamicIslandHub.toggleTimer()

    fun resetIslandTimer() = DynamicIslandHub.resetTimer()

    fun setIslandTimerPreset(minutes: Int) = DynamicIslandHub.setTimerPresetMinutes(minutes)

    fun toggleStopwatch() = DynamicIslandHub.toggleStopwatch()

    fun lapStopwatch() = DynamicIslandHub.lapStopwatch()

    fun resetStopwatch() = DynamicIslandHub.resetStopwatch()

    fun openIslandNotification(item: IslandNotificationItem) {
        collapseIsland()
        DynamicIslandHub.openNotification(getApplication(), item)
    }

    fun dismissIslandNotification(key: String) = DynamicIslandHub.dismissNotificationLocally(key)

    fun clearIslandNotifications() = DynamicIslandHub.clearAllNotifications()

    fun toggleIslandTorch() = DynamicIslandHub.toggleTorch(getApplication())

    fun cycleIslandRinger() = DynamicIslandHub.cycleRingerMode(getApplication())

    fun openIslandCamera() {
        collapseIsland()
        DynamicIslandHub.openCamera(getApplication())
    }

    fun openNotificationAccessSettings() {
        collapseIsland()
        DynamicIslandHub.openNotificationListenerSettings(getApplication())
    }

    fun openOverlayPermissionSettings() {
        collapseIsland()
        DynamicIslandHub.openOverlayPermissionSettings(getApplication())
    }

    fun toggleSystemOverlayService(): Boolean {
        val ctx = getApplication<Application>()
        return if (_uiState.value.islandSnapshot.isOverlayServiceRunning) {
            DynamicIslandHub.stopOverlayService(ctx)
            true
        } else {
            val started = DynamicIslandHub.startOverlayServiceIfPermitted(ctx)
            if (!started) {
                DynamicIslandHub.openOverlayPermissionSettings(ctx)
            } else {
                collapseIsland()
            }
            started
        }
    }

    fun dismissBootHud() {
        _uiState.update { it.copy(showBootHud = false) }
    }

    fun replayBootHud() {
        _uiState.update { it.copy(showBootHud = true) }
    }

    fun setGridColumnsOffset(offset: Int) {
        viewModelScope.launch { prefsRepo.setGridColumnsOffset(offset) }
    }

    override fun onCleared() {
        super.onCleared()
        tiltMonitor.stop()
    }
}
