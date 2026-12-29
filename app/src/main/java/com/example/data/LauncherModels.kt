package com.example.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.example.R
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricIris
import com.example.ui.theme.NovaRose
import com.example.ui.theme.SkyPulse
import com.example.ui.theme.SolarAmber

enum class LauncherTab(val index: Int) {
    DESKTOP(0),
    APPS(1),
    STATS(2),
    STUDIO(3),
}

enum class WallpaperTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val drawableRes: Int,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val tertiaryGlow: Color,
) {
    NEBULA(
        id = "nebula",
        title = "Kozmik Nebula",
        subtitle = "Derin çivit ve elektrik camgöbeği",
        drawableRes = R.drawable.img_wallpaper_nebula_1798489245683,
        primaryGlow = CyberCyan,
        secondaryGlow = ElectricIris,
        tertiaryGlow = SkyPulse,
    ),
    AURORA(
        id = "aurora",
        title = "Kutup Aurorası",
        subtitle = "Zümrüt ipek ve gece okyanusu",
        drawableRes = R.drawable.img_wallpaper_aurora_pure_1798489258560,
        primaryGlow = AuroraEmerald,
        secondaryGlow = CyberCyan,
        tertiaryGlow = ElectricIris,
    ),
    PRISM(
        id = "prism",
        title = "Kristal Prizma",
        subtitle = "Mat obsidyen ve sıcak kehribar",
        drawableRes = R.drawable.img_wallpaper_cyber_1798489246221,
        primaryGlow = SolarAmber,
        secondaryGlow = SkyPulse,
        tertiaryGlow = NovaRose,
    );

    companion object {
        fun fromId(id: String?): WallpaperTheme =
            entries.firstOrNull { it.id == id } ?: NEBULA
    }
}

enum class MotionProfile(
    val id: String,
    val label: String,
    val desc: String,
    val speedMultiplier: Float,
    val bounceFactor: Float,
) {
    CALM(
        id = "calm",
        label = "Sakin",
        desc = "Yumuşak geçişler, minimum pil tüketimi",
        speedMultiplier = 0.65f,
        bounceFactor = 0.85f,
    ),
    FLUID(
        id = "fluid",
        label = "Akıcı",
        desc = "Dengeli yay fiziği ve uzamsal derinlik",
        speedMultiplier = 1.0f,
        bounceFactor = 0.65f,
    ),
    ULTRA(
        id = "ultra",
        label = "Ultra",
        desc = "Yüksek enerjili parçacıklar ve elastik tepkiler",
        speedMultiplier = 1.45f,
        bounceFactor = 0.48f,
    );

    companion object {
        fun fromId(id: String?): MotionProfile =
            entries.firstOrNull { it.id == id } ?: FLUID
    }
}

enum class AppCategory(val label: String, val accent: Color) {
    ALL("Tümü", CyberCyan),
    PRODUCTIVITY("Üretkenlik", SkyPulse),
    MEDIA("Medya", ElectricIris),
    SOCIAL("İletişim", AuroraEmerald),
    GAMES("Oyun", NovaRose),
    TOOLS("Araçlar", SolarAmber),
    SYSTEM("Sistem", Color(0xFF94A3B8)),
}

enum class AppSortOrder(val label: String) {
    NAME("A–Z"),
    MOST_USED("En Çok Açılan"),
    RECENT_INSTALLED("Yeni Yüklenen"),
    SIZE("Boyut"),
}

data class AppItem(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val category: AppCategory,
    val isSystemApp: Boolean,
    val versionName: String,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val apkSizeBytes: Long,
    val accentColor: Color,
    val launchCount: Int = 0,
    val screenTimeMillis: Long = 0L,
    val isFavorite: Boolean = false,
    val isDocked: Boolean = false,
)

data class UsageAppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val screenTimeMillis: Long,
    val launchCount: Int,
    val lastTimeUsed: Long,
    val accentColor: Color,
    val shareFraction: Float,
)

data class SystemTelemetry(
    val totalRamBytes: Long = 0L,
    val availableRamBytes: Long = 0L,
    val usedRamPercent: Float = 0f,
    val processRamMb: Float = 0f,
    val jvmHeapUsedMb: Float = 0f,
    val jvmHeapMaxMb: Float = 1f,
    val isLowMemory: Boolean = false,

    val totalStorageBytes: Long = 0L,
    val availableStorageBytes: Long = 0L,
    val usedStoragePercent: Float = 0f,

    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val chargeSource: String = "Pil",
    val batteryTempCelsius: Float = 0f,
    val batteryVoltageMv: Int = 0,
    val batteryHealthLabel: String = "Bilinmiyor",
    val batteryTechnology: String = "-",

    val cpuCores: Int = 1,
    val cpuAbi: String = "-",
    val cpuMaxFreqMhz: Int = 0,
    val cpuCurrentFreqMhz: Int = 0,
    val cpuLoadEstimate: Float = 0f,
    val thermalStatusLabel: String = "Normal",

    val networkType: String = "Çevrimdışı",
    val isNetworkConnected: Boolean = false,
    val networkDownKbps: Float = 0f,
    val networkUpKbps: Float = 0f,
    val sessionRxBytes: Long = 0L,
    val sessionTxBytes: Long = 0L,
    val linkDownstreamMbps: Int = 0,
    val linkUpstreamMbps: Int = 0,

    val screenWidthPx: Int = 0,
    val screenHeightPx: Int = 0,
    val densityDpi: Int = 0,
    val refreshRateHz: Float = 60f,

    val deviceModel: String = "",
    val manufacturer: String = "",
    val androidVersion: String = "",
    val apiLevel: Int = 0,
    val uptimeMillis: Long = 0L,
    val totalInstalledApps: Int = 0,
    val userAppsCount: Int = 0,
    val systemAppsCount: Int = 0,
)

data class TelemetryHistory(
    val ramSamples: List<Float> = emptyList(),
    val cpuSamples: List<Float> = emptyList(),
    val rxSamples: List<Float> = emptyList(),
    val txSamples: List<Float> = emptyList(),
)

data class LauncherPreferences(
    val wallpaper: WallpaperTheme = WallpaperTheme.NEBULA,
    val motionProfile: MotionProfile = MotionProfile.FLUID,
    val is24HourClock: Boolean = true,
    val showParticles: Boolean = true,
    val enableTiltParallax: Boolean = true,
    val bootHudEnabled: Boolean = true,
    val gridColumnsOffset: Int = 0, // -1 compact, 0 balanced, +1 spacious
    val dockedPackages: List<String> = emptyList(),
    val favoritePackages: Set<String> = emptySet(),
    val recentPackages: List<String> = emptyList(),
    val launchCounts: Map<String, Int> = emptyMap(),
)

data class SpotlightCommand(
    val id: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
)

data class LaunchBurstEvent(
    val id: Long,
    val packageName: String,
    val label: String,
    val accentColor: Color,
    val icon: ImageBitmap?,
)
