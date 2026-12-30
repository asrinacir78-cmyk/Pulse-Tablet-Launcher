package com.example.data

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent

/**
 * Zero-permission, Google Play Creator Program-compliant media state & control helper.
 * Uses AudioManager (isMusicActive, getDevices, STREAM_MUSIC volume, and media key dispatch)
 * without declaring BIND_NOTIFICATION_LISTENER_SERVICE.
 */
data class IslandMediaState(
    val isAudioPlaying: Boolean = false,
    val volumePercent: Int = 50,
    val isMuted: Boolean = false,
    val outputLabel: String = "Hoparlör",
)

data class IslandTimerState(
    val totalSeconds: Int = 15 * 60,
    val remainingSeconds: Int = 15 * 60,
    val isRunning: Boolean = false,
) {
    val isActive: Boolean
        get() = isRunning || remainingSeconds < totalSeconds

    val progress: Float
        get() = if (totalSeconds > 0) (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f

    fun formatted(): String {
        val m = remainingSeconds / 60
        val s = remainingSeconds % 60
        return String.format("%02d:%02d", m, s)
    }
}

class MediaPlaybackHelper(private val context: Context) {

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun readState(): IslandMediaState {
        val am = audioManager ?: return IslandMediaState()
        val isPlaying = try {
            am.isMusicActive
        } catch (_: Exception) {
            false
        }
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
                } -> "Bluetooth"
                devices.any {
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                } -> "Kulaklık"
                else -> "Hoparlör"
            }
        } catch (_: Exception) {
            "Ses"
        }
        return IslandMediaState(
            isAudioPlaying = isPlaying,
            volumePercent = pct,
            isMuted = curVol == 0,
            outputLabel = output,
        )
    }

    fun sendPlayPause() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)

    fun sendNext() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)

    fun sendPrevious() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    fun setVolumePercent(percent: Int) {
        val am = audioManager ?: return
        try {
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = ((percent.coerceIn(0, 100) / 100f) * maxVol).toInt().coerceIn(0, maxVol)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        } catch (_: Exception) {
        }
    }

    fun openMusicAppFallback() {
        try {
            val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val am = audioManager ?: return
        val now = SystemClock.uptimeMillis()
        try {
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now + 20L, now + 20L, KeyEvent.ACTION_UP, keyCode, 0))
        } catch (_: Exception) {
        }
    }
}
