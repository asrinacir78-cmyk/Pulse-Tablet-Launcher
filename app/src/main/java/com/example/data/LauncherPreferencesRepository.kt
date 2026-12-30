package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "novadesk_launcher_prefs",
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val MOTION = stringPreferencesKey("motion_profile")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val PARTICLES = booleanPreferencesKey("show_particles")
        val TILT_PARALLAX = booleanPreferencesKey("enable_tilt_parallax")
        val BOOT_HUD = booleanPreferencesKey("boot_hud_enabled")
        val DYNAMIC_ISLAND = booleanPreferencesKey("dynamic_island_enabled")
        val GRID_OFFSET = intPreferencesKey("grid_columns_offset")
        val DOCKED = stringPreferencesKey("docked_packages")
        val FAVORITES = stringPreferencesKey("favorite_packages")
        val RECENTS = stringPreferencesKey("recent_packages")
        val LAUNCH_COUNTS = stringPreferencesKey("launch_counts_json")
    }

    val preferencesFlow: Flow<LauncherPreferences> = context.launcherDataStore.data.map { prefs ->
        val docked = prefs[Keys.DOCKED]
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        val favorites = prefs[Keys.FAVORITES]
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()

        val recents = prefs[Keys.RECENTS]
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        val counts = parseCounts(prefs[Keys.LAUNCH_COUNTS])

        LauncherPreferences(
            wallpaper = WallpaperTheme.fromId(prefs[Keys.WALLPAPER]),
            motionProfile = MotionProfile.fromId(prefs[Keys.MOTION]),
            is24HourClock = prefs[Keys.CLOCK_24H] ?: true,
            showParticles = prefs[Keys.PARTICLES] ?: true,
            enableTiltParallax = prefs[Keys.TILT_PARALLAX] ?: true,
            bootHudEnabled = prefs[Keys.BOOT_HUD] ?: true,
            dynamicIslandEnabled = prefs[Keys.DYNAMIC_ISLAND] ?: true,
            gridColumnsOffset = (prefs[Keys.GRID_OFFSET] ?: 0).coerceIn(-1, 1),
            dockedPackages = docked,
            favoritePackages = favorites,
            recentPackages = recents,
            launchCounts = counts,
        )
    }

    suspend fun setWallpaper(wallpaper: WallpaperTheme) {
        context.launcherDataStore.edit { it[Keys.WALLPAPER] = wallpaper.id }
    }

    suspend fun setMotionProfile(profile: MotionProfile) {
        context.launcherDataStore.edit { it[Keys.MOTION] = profile.id }
    }

    suspend fun set24HourClock(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.CLOCK_24H] = enabled }
    }

    suspend fun setShowParticles(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.PARTICLES] = enabled }
    }

    suspend fun setTiltParallax(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.TILT_PARALLAX] = enabled }
    }

    suspend fun setBootHudEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.BOOT_HUD] = enabled }
    }

    suspend fun setDynamicIslandEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.DYNAMIC_ISLAND] = enabled }
    }

    suspend fun setGridColumnsOffset(offset: Int) {
        context.launcherDataStore.edit { it[Keys.GRID_OFFSET] = offset.coerceIn(-1, 1) }
    }

    suspend fun toggleDockPackage(packageName: String, maxDockItems: Int = 7) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.DOCKED]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableList()
                ?: mutableListOf()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                if (current.size >= maxDockItems) {
                    current.removeAt(0)
                }
                current.add(packageName)
            }
            prefs[Keys.DOCKED] = current.joinToString(",")
        }
    }

    suspend fun seedDefaultDockIfEmpty(packages: List<String>) {
        if (packages.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            if (prefs[Keys.DOCKED].isNullOrBlank()) {
                prefs[Keys.DOCKED] = packages.distinct().take(6).joinToString(",")
            }
        }
    }

    suspend fun toggleFavorite(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.FAVORITES] = current.joinToString(",")
        }
    }

    suspend fun recordAppLaunch(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val counts = parseCounts(prefs[Keys.LAUNCH_COUNTS]).toMutableMap()
            counts[packageName] = (counts[packageName] ?: 0) + 1
            val json = JSONObject()
            counts.forEach { (k, v) -> json.put(k, v) }
            prefs[Keys.LAUNCH_COUNTS] = json.toString()

            val recents = prefs[Keys.RECENTS]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it != packageName }
                ?.toMutableList()
                ?: mutableListOf()
            recents.add(0, packageName)
            prefs[Keys.RECENTS] = recents.take(12).joinToString(",")
        }
    }

    private fun parseCounts(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, json.optInt(key, 0))
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
