package com.example.island

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.session.MediaController
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AudioOutputType(val label: String) {
    SPEAKER("Hoparlör"),
    HEADSET("Kulaklık"),
    BLUETOOTH("Bluetooth"),
}

enum class RingerState(val label: String) {
    NORMAL("Zil Açık"),
    VIBRATE("Titreşim"),
    SILENT("Sessiz Mod"),
}

enum class IslandPanelTab(val label: String) {
    MEDIA("Müzik"),
    ACTIVITY("Canlı"),
    ALERTS("Bildirim"),
    CONTROLS("Araçlar"),
}

data class LiveMediaState(
    val hasSession: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val packageName: String = "",
    val appLabel: String = "",
    val albumArt: Bitmap? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val positionUpdatedAtMs: Long = 0L,
    val canSkipNext: Boolean = true,
    val canSkipPrevious: Boolean = true,
    val canSeek: Boolean = false,
    val volumePercent: Int = 50,
    val isMuted: Boolean = false,
    val outputType: AudioOutputType = AudioOutputType.SPEAKER,
) {
    val outputLabel: String get() = outputType.label

    fun estimatedPositionMs(nowElapsedRealtime: Long = SystemClock.elapsedRealtime()): Long {
        if (durationMs <= 0L) return positionMs.coerceAtLeast(0L)
        if (!isPlaying || positionUpdatedAtMs <= 0L) return positionMs.coerceIn(0L, durationMs)
        val delta = (nowElapsedRealtime - positionUpdatedAtMs).coerceAtLeast(0L)
        return (positionMs + delta).coerceIn(0L, durationMs)
    }

    fun progressFraction(nowElapsedRealtime: Long = SystemClock.elapsedRealtime()): Float {
        if (durationMs <= 0L) return 0f
        return (estimatedPositionMs(nowElapsedRealtime).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }
}

data class IslandNotificationItem(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val timestampMs: Long,
    val isOngoing: Boolean = false,
    val isCall: Boolean = false,
    val appIcon: Bitmap? = null,
    val contentIntent: PendingIntent? = null,
)

data class IslandTimerModel(
    val totalSeconds: Int = 15 * 60,
    val remainingSeconds: Int = 15 * 60,
    val isRunning: Boolean = false,
    val isFinishedAlert: Boolean = false,
) {
    val isActive: Boolean
        get() = isRunning || remainingSeconds < totalSeconds

    val progress: Float
        get() = if (totalSeconds > 0) (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f

    fun formatted(): String {
        val h = remainingSeconds / 3600
        val m = (remainingSeconds % 3600) / 60
        val s = remainingSeconds % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
    }
}

data class IslandStopwatchModel(
    val elapsedMillis: Long = 0L,
    val isRunning: Boolean = false,
    val startedAtElapsedMs: Long = 0L,
    val laps: List<Long> = emptyList(),
) {
    val isActive: Boolean
        get() = isRunning || elapsedMillis > 0L

    fun currentElapsed(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        return if (isRunning && startedAtElapsedMs > 0L) {
            elapsedMillis + (nowElapsedMs - startedAtElapsedMs).coerceAtLeast(0L)
        } else {
            elapsedMillis
        }
    }

    fun formatted(nowElapsedMs: Long = SystemClock.elapsedRealtime()): String {
        val total = currentElapsed(nowElapsedMs)
        val tenths = (total / 100L) % 10L
        val secs = (total / 1000L) % 60L
        val mins = (total / 60_000L) % 60L
        val hrs = total / 3_600_000L
        return when {
            hrs > 0L -> String.format("%d:%02d:%02d", hrs, mins, secs)
            else -> String.format("%02d:%02d.%d", mins, secs, tenths)
        }
    }
}

enum class IslandBannerKind {
    NONE,
    NOTIFICATION,
    CALL,
    CHARGING,
    RINGER,
    TORCH,
    TIMER_DONE,
}

data class IslandBanner(
    val kind: IslandBannerKind = IslandBannerKind.NONE,
    val title: String = "",
    val subtitle: String = "",
    val icon: Bitmap? = null,
    val expiresAtMs: Long = 0L,
    val notificationKey: String? = null,
)

data class DynamicIslandSnapshot(
    val media: LiveMediaState = LiveMediaState(),
    val notifications: List<IslandNotificationItem> = emptyList(),
    val activeCall: IslandNotificationItem? = null,
    val banner: IslandBanner = IslandBanner(),
    val timer: IslandTimerModel = IslandTimerModel(),
    val stopwatch: IslandStopwatchModel = IslandStopwatchModel(),
    val ringerState: RingerState = RingerState.NORMAL,
    val isTorchOn: Boolean = false,
    val hasTorch: Boolean = false,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isOverlayServiceRunning: Boolean = false,
    val isNotificationListenerConnected: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val isAeroTheme: Boolean = false,
    val is24HourClock: Boolean = true,
)

/**
 * Shared real-time state hub bridging NovaNotificationListenerService,
 * DynamicIslandOverlayService (system-wide over all apps), and the in-app Compose Dynamic Island.
 * Zero telemetry/stats by design — focuses strictly on iPhone Dynamic Island capabilities.
 */
object DynamicIslandHub {

    private val _state = MutableStateFlow(DynamicIslandSnapshot())
    val state: StateFlow<DynamicIslandSnapshot> = _state.asStateFlow()

    @Volatile
    var activeMediaController: MediaController? = null

    @Volatile
    private var torchCameraId: String? = null

    @Volatile
    private var wasCharging: Boolean? = null

    @Volatile
    private var lastRinger: RingerState? = null

    fun refreshPermissionsAndDevice(context: Context) {
        val hasOverlay = Settings.canDrawOverlays(context)
        val hasNotif = isNotificationAccessGranted(context)
        val hasTorch = ensureTorchCameraId(context) != null
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringer = readRinger(am)
        val (volPct, muted, output) = readAudioHardware(am)
        val (batPct, charging) = readBattery(context)

        val prevCharge = wasCharging
        wasCharging = charging
        val prevRinger = lastRinger
        lastRinger = ringer

        val now = System.currentTimeMillis()
        _state.update { s ->
            val chargeBanner = if (prevCharge != null && prevCharge != charging && charging) {
                IslandBanner(
                    kind = IslandBannerKind.CHARGING,
                    title = "Şarj Oluyor",
                    subtitle = "Pil %$batPct",
                    expiresAtMs = now + 3600L,
                )
            } else null

            val ringerBanner = if (prevRinger != null && prevRinger != ringer) {
                IslandBanner(
                    kind = IslandBannerKind.RINGER,
                    title = ringer.label,
                    subtitle = "Ses profili değişti",
                    expiresAtMs = now + 2800L,
                )
            } else null

            val nextBanner = chargeBanner ?: ringerBanner ?: s.banner.takeIf { it.expiresAtMs == 0L || it.expiresAtMs > now } ?: IslandBanner()

            s.copy(
                hasOverlayPermission = hasOverlay,
                hasNotificationAccess = hasNotif,
                hasTorch = hasTorch,
                ringerState = ringer,
                batteryPercent = batPct,
                isCharging = charging,
                banner = nextBanner,
                media = s.media.copy(
                    volumePercent = volPct,
                    isMuted = muted,
                    outputType = output,
                    isPlaying = if (s.media.hasSession) s.media.isPlaying else (am?.isMusicActive == true),
                ),
            )
        }
    }

    fun isNotificationAccessGranted(context: Context): Boolean {
        val enabled = NotificationManagerCompat.getEnabledListenerPackages(context)
        return enabled.contains(context.packageName)
    }

    fun setListenerConnected(connected: Boolean) {
        _state.update { it.copy(isNotificationListenerConnected = connected) }
    }

    fun setOverlayServiceRunning(running: Boolean) {
        _state.update { it.copy(isOverlayServiceRunning = running) }
    }

    fun syncThemeAndClock(isAero: Boolean, is24Hour: Boolean) {
        _state.update { it.copy(isAeroTheme = isAero, is24HourClock = is24Hour) }
    }

    fun updateMediaFromSession(media: LiveMediaState) {
        _state.update { s ->
            s.copy(
                media = media.copy(
                    volumePercent = s.media.volumePercent,
                    isMuted = s.media.isMuted,
                    outputType = s.media.outputType,
                ),
            )
        }
    }

    fun clearMediaSession(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val (volPct, muted, output) = readAudioHardware(am)
        _state.update {
            it.copy(
                media = LiveMediaState(
                    hasSession = false,
                    isPlaying = am?.isMusicActive == true,
                    volumePercent = volPct,
                    isMuted = muted,
                    outputType = output,
                ),
            )
        }
    }

    fun postNotification(item: IslandNotificationItem) {
        val now = System.currentTimeMillis()
        _state.update { s ->
            val updated = (listOf(item) + s.notifications.filterNot { it.key == item.key }).take(8)
            val call = if (item.isCall) item else s.activeCall
            val banner = if (item.isCall) {
                IslandBanner(
                    kind = IslandBannerKind.CALL,
                    title = item.title.ifBlank { item.appLabel },
                    subtitle = item.text.ifBlank { "Gelen arama" },
                    icon = item.appIcon,
                    expiresAtMs = 0L,
                    notificationKey = item.key,
                )
            } else if (!item.isOngoing) {
                IslandBanner(
                    kind = IslandBannerKind.NOTIFICATION,
                    title = item.title.ifBlank { item.appLabel },
                    subtitle = item.text.ifBlank { item.appLabel },
                    icon = item.appIcon,
                    expiresAtMs = now + 5200L,
                    notificationKey = item.key,
                )
            } else {
                s.banner
            }
            s.copy(
                notifications = updated,
                activeCall = call,
                banner = banner,
            )
        }
    }

    fun removeNotification(key: String) {
        _state.update { s ->
            val remaining = s.notifications.filterNot { it.key == key }
            val call = if (s.activeCall?.key == key) null else s.activeCall
            val banner = if (s.banner.notificationKey == key) IslandBanner() else s.banner
            s.copy(notifications = remaining, activeCall = call, banner = banner)
        }
    }

    fun dismissNotificationLocally(key: String) {
        removeNotification(key)
    }

    fun clearAllNotifications() {
        _state.update {
            it.copy(
                notifications = emptyList(),
                banner = if (it.banner.kind == IslandBannerKind.NOTIFICATION) IslandBanner() else it.banner,
            )
        }
    }

    fun clearExpiredBanner(nowMs: Long = System.currentTimeMillis()) {
        _state.update { s ->
            if (s.banner.kind != IslandBannerKind.NONE &&
                s.banner.kind != IslandBannerKind.CALL &&
                s.banner.expiresAtMs > 0L &&
                nowMs >= s.banner.expiresAtMs
            ) {
                s.copy(banner = IslandBanner())
            } else {
                s
            }
        }
    }

    fun showChargingBurst(percent: Int, isCharging: Boolean) {
        val now = System.currentTimeMillis()
        _state.update {
            it.copy(
                batteryPercent = percent,
                isCharging = isCharging,
                banner = if (isCharging) {
                    IslandBanner(
                        kind = IslandBannerKind.CHARGING,
                        title = "Şarj Oluyor",
                        subtitle = "Pil %$percent",
                        expiresAtMs = now + 3600L,
                    )
                } else {
                    it.banner
                },
            )
        }
    }

    fun updateRinger(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val r = readRinger(am)
        val now = System.currentTimeMillis()
        lastRinger = r
        _state.update {
            it.copy(
                ringerState = r,
                banner = IslandBanner(
                    kind = IslandBannerKind.RINGER,
                    title = r.label,
                    subtitle = "Ses profili",
                    expiresAtMs = now + 2600L,
                ),
            )
        }
    }

    fun cycleRingerMode(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            val next = when (am.ringerMode) {
                AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
                else -> AudioManager.RINGER_MODE_NORMAL
            }
            am.ringerMode = next
            updateRinger(context)
        } catch (_: SecurityException) {
            // Do Not Disturb access not granted on Android 6+; open sound settings
            openSystemIntent(context, Intent(Settings.ACTION_SOUND_SETTINGS))
        } catch (_: Exception) {
        }
    }

    fun toggleTorch(context: Context) {
        val camId = ensureTorchCameraId(context) ?: return
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val next = !_state.value.isTorchOn
        try {
            cm.setTorchMode(camId, next)
            val now = System.currentTimeMillis()
            _state.update {
                it.copy(
                    isTorchOn = next,
                    banner = IslandBanner(
                        kind = IslandBannerKind.TORCH,
                        title = if (next) "Fener Açık" else "Fener Kapalı",
                        subtitle = if (next) "Kapatmak için dokun" else "",
                        expiresAtMs = now + 2200L,
                    ),
                )
            }
        } catch (_: Exception) {
        }
    }

    fun setTorchStateExternal(enabled: Boolean) {
        _state.update { it.copy(isTorchOn = enabled) }
    }

    fun togglePlayPause(context: Context) {
        val ctrl = activeMediaController
        if (ctrl != null) {
            try {
                val pbState = ctrl.playbackState?.state
                if (pbState == android.media.session.PlaybackState.STATE_PLAYING ||
                    pbState == android.media.session.PlaybackState.STATE_BUFFERING
                ) {
                    ctrl.transportControls.pause()
                } else {
                    ctrl.transportControls.play()
                }
                return
            } catch (_: Exception) {
            }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun skipNext(context: Context) {
        val ctrl = activeMediaController
        if (ctrl != null) {
            try {
                ctrl.transportControls.skipToNext()
                return
            } catch (_: Exception) {
            }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun skipPrevious(context: Context) {
        val ctrl = activeMediaController
        if (ctrl != null) {
            try {
                ctrl.transportControls.skipToPrevious()
                return
            } catch (_: Exception) {
            }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun seekTo(positionMs: Long) {
        val ctrl = activeMediaController ?: return
        try {
            val safe = positionMs.coerceAtLeast(0L)
            ctrl.transportControls.seekTo(safe)
            _state.update { s ->
                s.copy(
                    media = s.media.copy(
                        positionMs = safe,
                        positionUpdatedAtMs = SystemClock.elapsedRealtime(),
                    ),
                )
            }
        } catch (_: Exception) {
        }
    }

    fun setMediaVolume(context: Context, percent: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val clamped = percent.coerceIn(0, 100)
        try {
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = ((clamped / 100f) * maxVol).toInt().coerceIn(0, maxVol)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        } catch (_: Exception) {
        }
        _state.update {
            it.copy(media = it.media.copy(volumePercent = clamped, isMuted = clamped == 0))
        }
    }

    fun openActiveMusicApp(context: Context) {
        val ctrl = activeMediaController
        if (ctrl != null) {
            try {
                val pi = ctrl.sessionActivity
                if (pi != null) {
                    pi.send()
                    return
                }
            } catch (_: Exception) {
            }
            val pkg = ctrl.packageName
            if (!pkg.isNullOrBlank()) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    openSystemIntent(context, launch)
                    return
                }
            }
        }
        val selector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
        openSystemIntent(context, selector)
    }

    fun openCamera(context: Context) {
        openSystemIntent(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
    }

    fun openNotification(context: Context, item: IslandNotificationItem) {
        try {
            val pi = item.contentIntent
            if (pi != null) {
                pi.send()
                removeNotification(item.key)
                return
            }
        } catch (_: Exception) {
        }
        val launch = context.packageManager.getLaunchIntentForPackage(item.packageName)
        if (launch != null) {
            openSystemIntent(context, launch)
            removeNotification(item.key)
        }
    }

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        openSystemIntent(context, intent)
    }

    fun openNotificationListenerSettings(context: Context) {
        openSystemIntent(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    fun toggleTimer() {
        _state.update { s ->
            val t = s.timer
            val rem = if (t.remainingSeconds <= 0) t.totalSeconds else t.remainingSeconds
            s.copy(
                timer = t.copy(
                    remainingSeconds = rem,
                    isRunning = !t.isRunning,
                    isFinishedAlert = false,
                ),
            )
        }
    }

    fun resetTimer() {
        _state.update { s ->
            val t = s.timer
            s.copy(
                timer = t.copy(
                    remainingSeconds = t.totalSeconds,
                    isRunning = false,
                    isFinishedAlert = false,
                ),
            )
        }
    }

    fun setTimerPresetMinutes(minutes: Int) {
        val secs = minutes.coerceIn(1, 180) * 60
        _state.update {
            it.copy(
                timer = IslandTimerModel(
                    totalSeconds = secs,
                    remainingSeconds = secs,
                    isRunning = false,
                    isFinishedAlert = false,
                ),
            )
        }
    }

    fun tickTimerOneSecond() {
        val now = System.currentTimeMillis()
        _state.update { s ->
            val t = s.timer
            if (!t.isRunning) return@update s
            if (t.remainingSeconds <= 1) {
                s.copy(
                    timer = t.copy(remainingSeconds = 0, isRunning = false, isFinishedAlert = true),
                    banner = IslandBanner(
                        kind = IslandBannerKind.TIMER_DONE,
                        title = "Zamanlayıcı Bitti",
                        subtitle = "Geri sayım tamamlandı",
                        expiresAtMs = now + 6000L,
                    ),
                )
            } else {
                s.copy(timer = t.copy(remainingSeconds = t.remainingSeconds - 1))
            }
        }
    }

    fun toggleStopwatch() {
        val nowElapsed = SystemClock.elapsedRealtime()
        _state.update { s ->
            val sw = s.stopwatch
            if (sw.isRunning) {
                s.copy(
                    stopwatch = sw.copy(
                        elapsedMillis = sw.currentElapsed(nowElapsed),
                        isRunning = false,
                        startedAtElapsedMs = 0L,
                    ),
                )
            } else {
                s.copy(
                    stopwatch = sw.copy(
                        isRunning = true,
                        startedAtElapsedMs = nowElapsed,
                    ),
                )
            }
        }
    }

    fun lapStopwatch() {
        val nowElapsed = SystemClock.elapsedRealtime()
        _state.update { s ->
            val sw = s.stopwatch
            if (!sw.isActive) return@update s
            val cur = sw.currentElapsed(nowElapsed)
            s.copy(stopwatch = sw.copy(laps = (listOf(cur) + sw.laps).take(6)))
        }
    }

    fun resetStopwatch() {
        _state.update { it.copy(stopwatch = IslandStopwatchModel()) }
    }

    fun startOverlayServiceIfPermitted(context: Context): Boolean {
        if (!Settings.canDrawOverlays(context)) return false
        return try {
            val intent = Intent(context, DynamicIslandOverlayService::class.java).apply {
                action = DynamicIslandOverlayService.ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun stopOverlayService(context: Context) {
        try {
            val intent = Intent(context, DynamicIslandOverlayService::class.java).apply {
                action = DynamicIslandOverlayService.ACTION_STOP
            }
            context.startService(intent)
        } catch (_: Exception) {
        }
    }

    fun getListenerComponent(context: Context): ComponentName =
        ComponentName(context, NovaNotificationListenerService::class.java)

    private fun openSystemIntent(context: Context, intent: Intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val now = SystemClock.uptimeMillis()
        try {
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now + 20L, now + 20L, KeyEvent.ACTION_UP, keyCode, 0))
        } catch (_: Exception) {
        }
    }

    private fun ensureTorchCameraId(context: Context): String? {
        torchCameraId?.let { return it }
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
        return try {
            val found = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            }
            torchCameraId = found
            found
        } catch (_: Exception) {
            null
        }
    }

    private fun readRinger(am: AudioManager?): RingerState = when (am?.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> RingerState.SILENT
        AudioManager.RINGER_MODE_VIBRATE -> RingerState.VIBRATE
        else -> RingerState.NORMAL
    }

    private fun readAudioHardware(am: AudioManager?): Triple<Int, Boolean, AudioOutputType> {
        if (am == null) return Triple(50, false, AudioOutputType.SPEAKER)
        val maxVol = try {
            am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        } catch (_: Exception) {
            15
        }
        val curVol = try {
            am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
        } catch (_: Exception) {
            0
        }
        val pct = ((curVol * 100f) / maxVol).toInt().coerceIn(0, 100)
        val output = try {
            val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            when {
                devices.any {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                } -> AudioOutputType.BLUETOOTH
                devices.any {
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                } -> AudioOutputType.HEADSET
                else -> AudioOutputType.SPEAKER
            }
        } catch (_: Exception) {
            AudioOutputType.SPEAKER
        }
        return Triple(pct, curVol == 0, output)
    }

    private fun readBattery(context: Context): Pair<Int, Boolean> {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            pct to charging
        } catch (_: Exception) {
            100 to false
        }
    }
}
