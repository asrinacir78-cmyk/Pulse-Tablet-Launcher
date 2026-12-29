package com.example.data

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.role.RoleManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricIris
import com.example.ui.theme.NovaRose
import com.example.ui.theme.SkyPulse
import com.example.ui.theme.SolarAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

class DeviceTelemetryRepository(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    private var lastRxBytes: Long = TrafficStats.getTotalRxBytes().takeIf { it >= 0 } ?: 0L
    private var lastTxBytes: Long = TrafficStats.getTotalTxBytes().takeIf { it >= 0 } ?: 0L
    private var initialRxBytes: Long = lastRxBytes
    private var initialTxBytes: Long = lastTxBytes
    private var lastSampleTimeMs: Long = SystemClock.elapsedRealtime()
    private var lastProcessCpuTimeMs: Long = Process.getElapsedCpuTime()
    private var lastSlowRefreshMs: Long = 0L
    private var cachedStorageTotal: Long = 1L
    private var cachedStorageAvail: Long = 0L
    private var cachedStoragePct: Float = 0f
    private var cachedBatteryPct: Int = 0
    private var cachedIsCharging: Boolean = false
    private var cachedChargeSource: String = "Pil"
    private var cachedBatteryTemp: Float = 0f
    private var cachedBatteryVolt: Int = 0
    private var cachedBatteryHealth: String = "İyi"
    private var cachedBatteryTech: String = "Li-ion"
    private var cachedMaxFreqMhz: Int = 0
    private var cachedWidthPx: Int = 0
    private var cachedHeightPx: Int = 0
    private var cachedDensityDpi: Int = 0
    private var cachedRefreshRate: Float = 60f
    private var cachedThermalLabel: String = "Serin"
    private var canReadMaxFreq: Boolean = true
    private var canReadCurFreq: Boolean = true
    private val cachedCpuCores: Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    private val cachedCpuAbi: String = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
    private val cachedModel: String = Build.MODEL.orEmpty()
    private val cachedManufacturer: String = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }

    private val accentPalette = listOf(
        CyberCyan,
        ElectricIris,
        AuroraEmerald,
        SolarAmber,
        SkyPulse,
        NovaRose,
    )

    fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun getRequestDefaultLauncherIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openHomeSettingsFallback() {
        val candidates = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // try next candidate
            }
        }
    }

    fun hasUsageAccess(): Boolean {
        return try {
            val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun openUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            openHomeSettingsFallback()
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // ignore safely
        }
    }

    fun openSystemAction(action: String) {
        val intent = Intent(action).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Exception) {
                // ignore safely
            }
        }
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun queryInstalledApps(): List<AppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        resolveList
            .filter { it.activityInfo?.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { resolveInfo ->
                val pkg = resolveInfo.activityInfo.packageName
                val appInfo = resolveInfo.activityInfo.applicationInfo
                val label = resolveInfo.loadLabel(pm).toString().ifBlank { pkg }
                val pkgInfo = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, 0)
                    }
                } catch (_: Exception) {
                    null
                }

                val apkSize = try {
                    appInfo.sourceDir?.let { File(it).length() } ?: 0L
                } catch (_: Exception) {
                    0L
                }

                val icon = iconCache.getOrPut(pkg) {
                    drawableToImageBitmap(resolveInfo.loadIcon(pm))
                }

                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val category = classifyCategory(appInfo, pkg, label, isSystem)
                val accent = accentPalette[(pkg.hashCode() and 0x7FFFFFFF) % accentPalette.size]

                AppItem(
                    packageName = pkg,
                    label = label,
                    icon = icon,
                    category = category,
                    isSystemApp = isSystem,
                    versionName = pkgInfo?.versionName ?: "—",
                    firstInstallTime = pkgInfo?.firstInstallTime ?: 0L,
                    lastUpdateTime = pkgInfo?.lastUpdateTime ?: 0L,
                    apkSizeBytes = apkSize,
                    accentColor = accent,
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun readUsageStats24h(appsByPkg: Map<String, AppItem>): List<UsageAppEntry> =
        withContext(Dispatchers.IO) {
            if (!hasUsageAccess()) return@withContext emptyList()
            val usm = context.getSystemService(UsageStatsManager::class.java) ?: return@withContext emptyList()
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            val end = System.currentTimeMillis()
            val stats = try {
                usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            } catch (_: Exception) {
                emptyList()
            } ?: emptyList()

            val aggregated = stats
                .filter { it.totalTimeInForeground > 1000L && it.packageName != context.packageName }
                .groupBy { it.packageName }
                .mapNotNull { (pkg, entries) ->
                    val app = appsByPkg[pkg] ?: return@mapNotNull null
                    val totalTime = entries.sumOf { it.totalTimeInForeground }
                    val lastUsed = entries.maxOfOrNull { it.lastTimeUsed } ?: 0L
                    Triple(app, totalTime, lastUsed)
                }
                .sortedByDescending { it.second }
                .take(12)

            val totalMs = aggregated.sumOf { it.second }.coerceAtLeast(1L)
            aggregated.map { (app, timeMs, lastUsed) ->
                UsageAppEntry(
                    packageName = app.packageName,
                    label = app.label,
                    icon = app.icon,
                    screenTimeMillis = timeMs,
                    launchCount = app.launchCount,
                    lastTimeUsed = lastUsed,
                    accentColor = app.accentColor,
                    shareFraction = (timeMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f),
                )
            }
        }

    suspend fun readSystemTelemetry(
        totalInstalledApps: Int,
        userAppsCount: Int,
        systemAppsCount: Int,
    ): SystemTelemetry = withContext(Dispatchers.IO) {
        val nowMs = SystemClock.elapsedRealtime()
        val refreshSlowMetrics = (nowMs - lastSlowRefreshMs) > 10_000L || lastSlowRefreshMs == 0L

        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRam = memInfo.totalMem.coerceAtLeast(1L)
        val availRam = memInfo.availMem.coerceAtLeast(0L)
        val ramPercent = ((totalRam - availRam).toFloat() / totalRam.toFloat()).coerceIn(0f, 1f)

        val runtime = Runtime.getRuntime()
        val jvmUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024f * 1024f)
        val jvmMaxMb = (runtime.maxMemory() / (1024f * 1024f)).coerceAtLeast(1f)
        val processMemMb = runtime.totalMemory() / (1024f * 1024f)

        if (refreshSlowMetrics) {
            lastSlowRefreshMs = nowMs
            val statFs = try {
                StatFs(Environment.getDataDirectory().path)
            } catch (_: Exception) {
                null
            }
            cachedStorageTotal = statFs?.totalBytes?.coerceAtLeast(1L) ?: 1L
            cachedStorageAvail = statFs?.availableBytes?.coerceAtLeast(0L) ?: 0L
            cachedStoragePct = ((cachedStorageTotal - cachedStorageAvail).toFloat() / cachedStorageTotal.toFloat()).coerceIn(0f, 1f)

            val batteryIntent = try {
                context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            } catch (_: Exception) {
                null
            }
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            cachedBatteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else cachedBatteryPct
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            cachedIsCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            cachedChargeSource = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "Priz (AC)"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Kablosuz"
                else -> if (cachedIsCharging) "Şarjda" else "Pil"
            }
            cachedBatteryTemp = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
            cachedBatteryVolt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
            val health = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            cachedBatteryHealth = when (health) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Sağlıklı"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Aşırı Sıcak"
                BatteryManager.BATTERY_HEALTH_COLD -> "Soğuk"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Zayıf"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Yüksek Voltaj"
                else -> "İyi"
            }
            cachedBatteryTech = batteryIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty().ifBlank { "Li-ion" }

            if (cachedMaxFreqMhz == 0 && canReadMaxFreq) {
                val freq = readCpuFreqMhz("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
                if (freq > 0) cachedMaxFreqMhz = freq else canReadMaxFreq = false
            }

            cachedThermalLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val pm = context.getSystemService(PowerManager::class.java)
                when (pm?.currentThermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> "Serin"
                    PowerManager.THERMAL_STATUS_LIGHT -> "Normal"
                    PowerManager.THERMAL_STATUS_MODERATE -> "Ilık"
                    PowerManager.THERMAL_STATUS_SEVERE -> "Sıcak"
                    PowerManager.THERMAL_STATUS_CRITICAL -> "Kritik"
                    PowerManager.THERMAL_STATUS_EMERGENCY -> "Acil"
                    else -> "Serin"
                }
            } else {
                if (cachedBatteryTemp > 41f) "Ilık" else "Serin"
            }

            val displayManager = context.getSystemService(DisplayManager::class.java)
            val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            val metrics = context.resources.displayMetrics
            cachedWidthPx = display?.mode?.physicalWidth ?: metrics.widthPixels
            cachedHeightPx = display?.mode?.physicalHeight ?: metrics.heightPixels
            cachedDensityDpi = metrics.densityDpi
            cachedRefreshRate = display?.refreshRate ?: 60f
        }

        val curFreqMhz = if (canReadCurFreq) {
            val freq = readCpuFreqMhz("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
            if (freq > 0) freq else {
                canReadCurFreq = false
                0
            }
        } else {
            0
        }
        val dtSec = ((nowMs - lastSampleTimeMs).coerceAtLeast(250L)) / 1000f
        val nowCpuMs = Process.getElapsedCpuTime()
        val cpuDeltaRatio = ((nowCpuMs - lastProcessCpuTimeMs).coerceAtLeast(0L) / (dtSec * 1000f * cachedCpuCores))
            .coerceIn(0f, 1f)
        lastProcessCpuTimeMs = nowCpuMs

        val freqLoad = if (cachedMaxFreqMhz > 0 && curFreqMhz > 0) {
            (curFreqMhz.toFloat() / cachedMaxFreqMhz.toFloat()).coerceIn(0.08f, 1f)
        } else {
            (ramPercent * 0.45f + cpuDeltaRatio * 0.55f).coerceIn(0.08f, 0.95f)
        }

        val rxNow = TrafficStats.getTotalRxBytes().takeIf { it >= 0 } ?: lastRxBytes
        val txNow = TrafficStats.getTotalTxBytes().takeIf { it >= 0 } ?: lastTxBytes
        val rxKbps = (((rxNow - lastRxBytes).coerceAtLeast(0L)) * 8f / 1000f) / dtSec
        val txKbps = (((txNow - lastTxBytes).coerceAtLeast(0L)) * 8f / 1000f) / dtSec
        lastRxBytes = rxNow
        lastTxBytes = txNow
        lastSampleTimeMs = nowMs

        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val netType = when {
            caps == null -> "Çevrimdışı"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Hücresel"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Bağlı"
        }
        val linkDownMbps = (caps?.linkDownstreamBandwidthKbps ?: 0) / 1000
        val linkUpMbps = (caps?.linkUpstreamBandwidthKbps ?: 0) / 1000

        SystemTelemetry(
            totalRamBytes = totalRam,
            availableRamBytes = availRam,
            usedRamPercent = ramPercent,
            processRamMb = processMemMb,
            jvmHeapUsedMb = jvmUsedMb,
            jvmHeapMaxMb = jvmMaxMb,
            isLowMemory = memInfo.lowMemory,
            totalStorageBytes = cachedStorageTotal,
            availableStorageBytes = cachedStorageAvail,
            usedStoragePercent = cachedStoragePct,
            batteryPercent = cachedBatteryPct,
            isCharging = cachedIsCharging,
            chargeSource = cachedChargeSource,
            batteryTempCelsius = cachedBatteryTemp,
            batteryVoltageMv = cachedBatteryVolt,
            batteryHealthLabel = cachedBatteryHealth,
            batteryTechnology = cachedBatteryTech,
            cpuCores = cachedCpuCores,
            cpuAbi = cachedCpuAbi,
            cpuMaxFreqMhz = cachedMaxFreqMhz,
            cpuCurrentFreqMhz = curFreqMhz,
            cpuLoadEstimate = freqLoad,
            thermalStatusLabel = cachedThermalLabel,
            networkType = netType,
            isNetworkConnected = connected,
            networkDownKbps = rxKbps,
            networkUpKbps = txKbps,
            sessionRxBytes = (rxNow - initialRxBytes).coerceAtLeast(0L),
            sessionTxBytes = (txNow - initialTxBytes).coerceAtLeast(0L),
            linkDownstreamMbps = linkDownMbps,
            linkUpstreamMbps = linkUpMbps,
            screenWidthPx = cachedWidthPx,
            screenHeightPx = cachedHeightPx,
            densityDpi = cachedDensityDpi,
            refreshRateHz = cachedRefreshRate,
            deviceModel = cachedModel,
            manufacturer = cachedManufacturer,
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            apiLevel = Build.VERSION.SDK_INT,
            uptimeMillis = nowMs,
            totalInstalledApps = totalInstalledApps,
            userAppsCount = userAppsCount,
            systemAppsCount = systemAppsCount,
        )
    }

    private fun readCpuFreqMhz(path: String): Int {
        return try {
            val khz = File(path).readText().trim().toLong()
            (khz / 1000L).toInt()
        } catch (_: Exception) {
            0
        }
    }

    private fun classifyCategory(
        appInfo: ApplicationInfo,
        pkg: String,
        label: String,
        isSystem: Boolean,
    ): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_PRODUCTIVITY,
                ApplicationInfo.CATEGORY_NEWS -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_MAPS -> return AppCategory.TOOLS
            }
        }
        val key = "$pkg $label".lowercase()
        return when {
            listOf("game", "play", "chess", "oyun", "craft").any { it in key } -> AppCategory.GAMES
            listOf("music", "video", "youtube", "photo", "camera", "gallery", "spotify", "media", "kamera", "galeri").any { it in key } -> AppCategory.MEDIA
            listOf("message", "chat", "mail", "gmail", "whatsapp", "telegram", "phone", "dialer", "contact", "mesaj", "telefon", "rehber").any { it in key } -> AppCategory.SOCIAL
            listOf("doc", "note", "sheet", "calendar", "chrome", "browser", "drive", "takvim", "not", "tarayıcı").any { it in key } -> AppCategory.PRODUCTIVITY
            isSystem || listOf("settings", "ayarlar", "system", "store").any { it in key } -> AppCategory.SYSTEM
            else -> AppCategory.TOOLS
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            return if (bmp.width > 96 || bmp.height > 96) {
                Bitmap.createScaledBitmap(bmp, 96, 96, true).asImageBitmap()
            } else {
                bmp.asImageBitmap()
            }
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
        val targetW = width.coerceAtMost(96)
        val targetH = height.coerceAtMost(96)
        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
