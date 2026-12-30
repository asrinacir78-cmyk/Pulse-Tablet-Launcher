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
    val isAero: Boolean,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val tertiaryGlow: Color,
    val skyTop: Color = Color(0xFF0A1228),
    val skyMid: Color = Color(0xFF102042),
    val skyBottom: Color = Color(0xFF050814),
    val hillBack: Color = Color(0xFF1E1B4B),
    val hillFront: Color = Color(0xFF0F172A),
) {
    NEBULA(
        id = "nebula",
        title = "Derin Nebula",
        subtitle = "Kozmik bulutsu ve siyan neon ışıklar",
        drawableRes = R.drawable.img_wallpaper_nebula_1798489245683,
        isAero = false,
        primaryGlow = Color(0xFF38BDF8),
        secondaryGlow = Color(0xFFA78BFA),
        tertiaryGlow = Color(0xFF34D399),
        skyTop = Color(0xFF0F2B4D),
        skyMid = Color(0xFF1E1B4B),
        skyBottom = Color(0xFF090F24),
        hillBack = Color(0xFF3B1D6E),
        hillFront = Color(0xFF0C4A6E),
    ),
    AURORA(
        id = "aurora",
        title = "Aurora Dalgası",
        subtitle = "Kuzey ışıkları ve zümrüt gökyüzü",
        drawableRes = R.drawable.img_wallpaper_aurora_pure_1798489258560,
        isAero = false,
        primaryGlow = Color(0xFF34D399),
        secondaryGlow = Color(0xFF38BDF8),
        tertiaryGlow = Color(0xFF818CF8),
        skyTop = Color(0xFF062E2B),
        skyMid = Color(0xFF0C4A6E),
        skyBottom = Color(0xFF050B18),
        hillBack = Color(0xFF047857),
        hillFront = Color(0xFF065F46),
    ),
    PRISM(
        id = "prism",
        title = "Prizma Siber",
        subtitle = "Elektrik mor ve siber ışık hatları",
        drawableRes = R.drawable.img_wallpaper_cyber_1798489246221,
        isAero = false,
        primaryGlow = Color(0xFFC084FC),
        secondaryGlow = Color(0xFF38BDF8),
        tertiaryGlow = Color(0xFFFB7185),
        skyTop = Color(0xFF2E1065),
        skyMid = Color(0xFF1E1B4B),
        skyBottom = Color(0xFF0D061A),
        hillBack = Color(0xFF86198F),
        hillFront = Color(0xFF4C1D95),
    ),
    FRUTIGER_AERO(
        id = "frutiger_aero",
        title = "Frutiger Aero",
        subtitle = "Mavi gökyüzü, yeşil tepeler ve parlak cam",
        drawableRes = R.drawable.img_wallpaper_nebula_1798489245683,
        isAero = true,
        primaryGlow = Color(0xFF0284C7),
        secondaryGlow = Color(0xFF16A34A),
        tertiaryGlow = Color(0xFF38BDF8),
        skyTop = Color(0xFF0E8AD8),
        skyMid = Color(0xFF53C8FF),
        skyBottom = Color(0xFFDFF7FF),
        hillBack = Color(0xFF2DC66D),
        hillFront = Color(0xFF5CE04A),
    );

    companion object {
        fun fromId(id: String?): WallpaperTheme = when (id) {
            "frutiger_aero", "aero_meadow", "aero_aqua", "aero_sunset" -> FRUTIGER_AERO
            else -> entries.firstOrNull { it.id == id } ?: NEBULA
        }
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
    SYSTEM("Sistem", Color(0xFF475569)),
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
    val dynamicIslandEnabled: Boolean = true,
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
