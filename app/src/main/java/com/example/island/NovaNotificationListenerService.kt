package com.example.island

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Real-time NotificationListenerService powering iPhone-style Dynamic Island:
 * - Reads active MediaSession title, artist, album, album art, duration, position & seek actions
 * - Streams live notifications and incoming/ongoing calls from all apps into DynamicIslandHub
 */
class NovaNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var currentController: MediaController? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachBestController(controllers)
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushMediaUpdate(currentController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushMediaUpdate(currentController)
        }

        override fun onSessionDestroyed() {
            currentController?.unregisterCallback(this)
            currentController = null
            DynamicIslandHub.activeMediaController = null
            DynamicIslandHub.clearMediaSession(this@NovaNotificationListenerService)
            refreshActiveSessions()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        DynamicIslandHub.setListenerConnected(true)
        DynamicIslandHub.refreshPermissionsAndDevice(this)
        try {
            mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val comp = ComponentName(this, NovaNotificationListenerService::class.java)
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsListener, comp)
            refreshActiveSessions()
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        DynamicIslandHub.setListenerConnected(false)
        detachMediaListeners()
    }

    override fun onDestroy() {
        detachMediaListeners()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        // Ignore noisy summary notifications
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = n.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()
            ?.trim()
            .orEmpty()

        val isCall = n.category == Notification.CATEGORY_CALL
        val isMediaStyle = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        if (isMediaStyle) {
            refreshActiveSessions()
            return
        }
        if (title.isEmpty() && text.isEmpty() && !isCall) return

        val appLabel = resolveAppLabel(sbn.packageName)
        val icon = resolveNotificationIcon(sbn)

        DynamicIslandHub.postNotification(
            IslandNotificationItem(
                key = sbn.key,
                packageName = sbn.packageName,
                appLabel = appLabel,
                title = title,
                text = text,
                timestampMs = sbn.postTime,
                isOngoing = sbn.isOngoing,
                isCall = isCall,
                appIcon = icon,
                contentIntent = n.contentIntent,
            ),
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        DynamicIslandHub.removeNotification(sbn.key)
    }

    private fun refreshActiveSessions() {
        try {
            val comp = ComponentName(this, NovaNotificationListenerService::class.java)
            val controllers = mediaSessionManager?.getActiveSessions(comp)
            attachBestController(controllers)
        } catch (_: Exception) {
        }
    }

    private fun attachBestController(controllers: List<MediaController>?) {
        if (controllers.isNullOrEmpty()) {
            detachController()
            DynamicIslandHub.clearMediaSession(this)
            return
        }
        val preferred = controllers.firstOrNull {
            val s = it.playbackState?.state
            s == PlaybackState.STATE_PLAYING || s == PlaybackState.STATE_BUFFERING
        } ?: controllers.firstOrNull()

        if (preferred?.sessionToken != currentController?.sessionToken) {
            detachController()
            currentController = preferred
            DynamicIslandHub.activeMediaController = preferred
            preferred?.registerCallback(controllerCallback)
        }
        pushMediaUpdate(preferred)
    }

    private fun pushMediaUpdate(controller: MediaController?) {
        if (controller == null) {
            DynamicIslandHub.clearMediaSession(this)
            return
        }
        val meta = controller.metadata
        val pb = controller.playbackState
        val state = pb?.state
        val isPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val pos = pb?.position?.coerceAtLeast(0L) ?: 0L
        val updatedAt = pb?.lastPositionUpdateTime?.takeIf { it > 0L } ?: SystemClock.elapsedRealtime()
        val actions = pb?.actions ?: 0L
        val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val scaledArt = rawArt?.let { downscaleBitmap(it, 192) }
        val appLabel = resolveAppLabel(controller.packageName)

        DynamicIslandHub.updateMediaFromSession(
            LiveMediaState(
                hasSession = true,
                isPlaying = isPlaying,
                title = title.ifBlank { appLabel },
                artist = artist,
                album = album,
                packageName = controller.packageName,
                appLabel = appLabel,
                albumArt = scaledArt,
                durationMs = duration,
                positionMs = pos,
                positionUpdatedAtMs = updatedAt,
                canSkipNext = actions == 0L || (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L,
                canSkipPrevious = actions == 0L || (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L,
                canSeek = (actions and PlaybackState.ACTION_SEEK_TO) != 0L && duration > 0L,
            ),
        )
    }

    private fun detachController() {
        try {
            currentController?.unregisterCallback(controllerCallback)
        } catch (_: Exception) {
        }
        currentController = null
        DynamicIslandHub.activeMediaController = null
    }

    private fun detachMediaListeners() {
        detachController()
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Exception) {
        }
    }

    private fun resolveAppLabel(pkg: String): String {
        return try {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(ai).toString()
        } catch (_: Exception) {
            pkg
        }
    }

    private fun resolveNotificationIcon(sbn: StatusBarNotification): Bitmap? {
        return try {
            val large = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                sbn.notification.getLargeIcon()?.loadDrawable(this)?.let { drawableToBitmap(it, 96) }
            } else null
            large ?: drawableToBitmap(packageManager.getApplicationIcon(sbn.packageName), 96)
        } catch (_: Exception) {
            null
        }
    }

    private fun downscaleBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        val tw = (w * ratio).toInt().coerceAtLeast(1)
        val th = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, tw, th, true)
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return downscaleBitmap(drawable.bitmap, sizePx)
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }
}
