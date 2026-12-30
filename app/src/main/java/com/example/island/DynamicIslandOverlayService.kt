package com.example.island

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.Surface
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * System-wide floating Dynamic Island overlay working over ALL apps.
 * Adapts smoothly to Portrait & Landscape, uses pitch-black iPhone Dynamic Island aesthetic
 * (or glossy deep azure when Frutiger Aero theme is active), and includes NO telemetry/stats.
 */
class DynamicIslandOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.example.island.ACTION_START_OVERLAY"
        const val ACTION_STOP = "com.example.island.ACTION_STOP_OVERLAY"
        private const val CHANNEL_ID = "novadesk_dynamic_island_channel"
        private const val NOTIFICATION_ID = 4201
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var rootContainer: FrameLayout? = null
    private var capsuleView: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var isExpanded = false
    private var activeTab = IslandPanelTab.MEDIA
    private var latestSnapshot = DynamicIslandSnapshot()

    // Compact views
    private lateinit var compactRow: LinearLayout
    private lateinit var compactArtView: ImageView
    private lateinit var compactDotView: View
    private lateinit var compactTitleView: TextView
    private lateinit var compactRightText: TextView
    private lateinit var compactEqView: EqualizerBarsView

    // Expanded views
    private lateinit var expandedCol: LinearLayout
    private lateinit var tabRow: LinearLayout
    private lateinit var panelContainer: FrameLayout

    // Music panel widgets
    private lateinit var musicArtView: ImageView
    private lateinit var musicTitleView: TextView
    private lateinit var musicArtistView: TextView
    private lateinit var musicPlayBtn: TextView
    private lateinit var musicSeekBar: SeekBar
    private lateinit var musicPosLabel: TextView
    private lateinit var musicDurLabel: TextView
    private lateinit var musicVolSeek: SeekBar
    private lateinit var musicOutputBadge: TextView

    // Activity panel widgets
    private lateinit var timerLabel: TextView
    private lateinit var timerToggleBtn: TextView
    private lateinit var swLabel: TextView
    private lateinit var swToggleBtn: TextView

    // Alert panel widgets
    private lateinit var alertsList: LinearLayout

    // Controls panel widgets
    private lateinit var torchBtn: TextView
    private lateinit var ringerBtn: TextView
    private lateinit var statusLine: TextView

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            DynamicIslandHub.setTorchStateExternal(enabled)
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val ctx = context ?: return
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
                    val prev = latestSnapshot.isCharging
                    if (charging && !prev) {
                        DynamicIslandHub.showChargingBurst(pct, true)
                    } else {
                        DynamicIslandHub.refreshPermissionsAndDevice(ctx)
                    }
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    DynamicIslandHub.updateRinger(ctx)
                }
            }
        }
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            DynamicIslandHub.clearExpiredBanner()
            DynamicIslandHub.refreshPermissionsAndDevice(this@DynamicIslandOverlayService)
            if (latestSnapshot.timer.isRunning) {
                DynamicIslandHub.tickTimerOneSecond()
            }
            updateLiveClocksAndProgress()
            val delay = if (latestSnapshot.stopwatch.isRunning && isExpanded) 120L else 1000L
            handler.postDelayed(this, delay)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        createNotificationChannel()
        registerSystemReceivers()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            DynamicIslandHub.setOverlayServiceRunning(false)
            stopSelf()
            return START_NOT_STICKY
        }

        startAsForeground()
        if (rootContainer == null) {
            buildOverlayView()
            attachOverlay()
            observeHub()
            handler.post(tickRunnable)
        }
        DynamicIslandHub.setOverlayServiceRunning(true)
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyResponsiveLayout()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        try {
            unregisterReceiver(systemReceiver)
        } catch (_: Exception) {
        }
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            cm?.unregisterTorchCallback(torchCallback)
        } catch (_: Exception) {
        }
        detachOverlay()
        DynamicIslandHub.setOverlayServiceRunning(false)
        scope.cancel()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val notification = buildServiceNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.island_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildServiceNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, DynamicIslandOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.island_service_title))
            .setContentText(getString(R.string.island_service_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.island_service_stop), stopIntent)
            .build()
    }

    private fun registerSystemReceivers() {
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(systemReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(systemReceiver, filter)
            }
        } catch (_: Exception) {
        }
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            cm?.registerTorchCallback(torchCallback, handler)
        } catch (_: Exception) {
        }
    }

    private fun isLandscape(): Boolean {
        val dm = getSystemService(DisplayManager::class.java)
        val rot = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        return rot == Surface.ROTATION_90 || rot == Surface.ROTATION_270 ||
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun makePillDrawable(isAero: Boolean, expanded: Boolean): GradientDrawable {
        val bg = if (isAero) {
            intArrayOf(Color.parseColor("#EC042D4C"), Color.parseColor("#E607416A"))
        } else {
            intArrayOf(Color.parseColor("#F7000000"), Color.parseColor("#F50A0A0D"))
        }
        val strokeColor = if (isAero) Color.parseColor("#AAFFFFFF") else Color.parseColor("#3DFFFFFF")
        return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, bg).apply {
            cornerRadius = dp(if (expanded) 28 else 24).toFloat()
            setStroke(dp(1), strokeColor)
        }
    }

    private fun makeInnerCardDrawable(): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor("#1FFFFFFF"))
        cornerRadius = dp(18).toFloat()
        setStroke(dp(1), Color.parseColor("#24FFFFFF"))
    }

    private fun makeButtonDrawable(bgHex: String, radiusDp: Int = 14): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor(bgHex))
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun buildOverlayView() {
        val root = FrameLayout(this)
        val capsule = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = makePillDrawable(latestSnapshot.isAeroTheme, false)
            elevation = dp(12).toFloat()
            clipToOutline = true
        }

        // --- Compact Row ---
        compactRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(6), dp(12), dp(6))
            minimumHeight = dp(38)
            setOnClickListener {
                toggleExpanded()
            }
        }
        compactArtView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply { marginEnd = dp(8) }
            visibility = View.GONE
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2638BDF8"))
                cornerRadius = dp(12).toFloat()
            }
            clipToOutline = true
        }
        compactDotView = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(8) }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#34D399"))
            }
        }
        compactTitleView = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            }
        }
        compactRightText = TextView(this).apply {
            setTextColor(Color.parseColor("#D9FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { marginEnd = dp(6) }
        }
        compactEqView = EqualizerBarsView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(14))
        }
        compactRow.addView(compactArtView)
        compactRow.addView(compactDotView)
        compactRow.addView(compactTitleView)
        compactRow.addView(compactRightText)
        compactRow.addView(compactEqView)
        capsule.addView(compactRow)

        // --- Expanded Column ---
        expandedCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(12))
            visibility = View.GONE
        }

        // Top header bar with close button
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(8))
        }
        val titleBrand = TextView(this).apply {
            text = "Dynamic Island"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeBtn = TextView(this).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            background = makeButtonDrawable("#33FFFFFF", 20)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            setOnClickListener { setExpanded(false) }
        }
        header.addView(titleBrand)
        header.addView(closeBtn)
        expandedCol.addView(header)

        // Tab Row
        tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(8))
        }
        IslandPanelTab.entries.forEach { tab ->
            val tv = TextView(this).apply {
                text = tab.label
                tag = tab
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(6), dp(8), dp(6), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                    marginEnd = if (tab != IslandPanelTab.CONTROLS) dp(4) else 0
                }
                setOnClickListener {
                    activeTab = tab
                    renderExpandedTab()
                }
            }
            tabRow.addView(tv)
        }
        expandedCol.addView(tabRow)

        panelContainer = FrameLayout(this)
        panelContainer.addView(buildMusicPanel())
        panelContainer.addView(buildActivityPanel())
        panelContainer.addView(buildAlertsPanel())
        panelContainer.addView(buildControlsPanel())
        expandedCol.addView(panelContainer)

        capsule.addView(expandedCol)
        root.addView(
            capsule,
            FrameLayout.LayoutParams(dp(236), FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL),
        )

        rootContainer = root
        capsuleView = capsule
        applyResponsiveLayout()
    }

    private fun buildMusicPanel(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            tag = IslandPanelTab.MEDIA
            background = makeInnerCardDrawable()
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        musicArtView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = makeButtonDrawable("#3338BDF8", 12)
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply { marginEnd = dp(10) }
        }
        val infoCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        musicTitleView = TextView(this).apply {
            text = "Medya Yok"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        musicArtistView = TextView(this).apply {
            text = "Oynatmak için müzik uygulamasını aç"
            setTextColor(Color.parseColor("#B8FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        musicOutputBadge = TextView(this).apply {
            text = "Hoparlör"
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
        }
        infoCol.addView(musicTitleView)
        infoCol.addView(musicArtistView)
        infoCol.addView(musicOutputBadge)
        val openBtn = TextView(this).apply {
            text = "Aç"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#04111D"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = makeButtonDrawable("#38BDF8", 12)
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(34))
            setOnClickListener {
                setExpanded(false)
                DynamicIslandHub.openActiveMusicApp(this@DynamicIslandOverlayService)
            }
        }
        top.addView(musicArtView)
        top.addView(infoCol)
        top.addView(openBtn)
        card.addView(top)

        // Progress Scrubber
        musicSeekBar = SeekBar(this).apply {
            max = 1000
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser && latestSnapshot.media.durationMs > 0L) {
                        val ms = (latestSnapshot.media.durationMs * progress) / 1000L
                        DynamicIslandHub.seekTo(ms)
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        card.addView(musicSeekBar)

        val timeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        musicPosLabel = TextView(this).apply {
            text = "0:00"
            setTextColor(Color.parseColor("#99FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        musicDurLabel = TextView(this).apply {
            text = "0:00"
            setTextColor(Color.parseColor("#99FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        }
        timeRow.addView(musicPosLabel)
        timeRow.addView(musicDurLabel)
        card.addView(timeRow)

        // Transport Controls
        val ctrlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(4))
        }
        val prevBtn = TextView(this).apply {
            text = "⏮"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            background = makeButtonDrawable("#26FFFFFF", 22)
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(42)).apply { marginEnd = dp(16) }
            setOnClickListener { DynamicIslandHub.skipPrevious(this@DynamicIslandOverlayService) }
        }
        musicPlayBtn = TextView(this).apply {
            text = "▶"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#04111D"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            background = makeButtonDrawable("#38BDF8", 24)
            layoutParams = LinearLayout.LayoutParams(dp(56), dp(44))
            setOnClickListener { DynamicIslandHub.togglePlayPause(this@DynamicIslandOverlayService) }
        }
        val nextBtn = TextView(this).apply {
            text = "⏭"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            background = makeButtonDrawable("#26FFFFFF", 22)
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(42)).apply { marginStart = dp(16) }
            setOnClickListener { DynamicIslandHub.skipNext(this@DynamicIslandOverlayService) }
        }
        ctrlRow.addView(prevBtn)
        ctrlRow.addView(musicPlayBtn)
        ctrlRow.addView(nextBtn)
        card.addView(ctrlRow)

        // Volume slider
        val volRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val volIcon = TextView(this).apply {
            text = "🔊"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
        }
        musicVolSeek = SeekBar(this).apply {
            max = 100
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) DynamicIslandHub.setMediaVolume(this@DynamicIslandOverlayService, progress)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        volRow.addView(volIcon)
        volRow.addView(musicVolSeek)
        card.addView(volRow)

        return card
    }

    private fun buildActivityPanel(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            tag = IslandPanelTab.ACTIVITY
            background = makeInnerCardDrawable()
            setPadding(dp(12), dp(10), dp(12), dp(10))
            visibility = View.GONE
        }

        // Timer Row
        val timerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        timerLabel = TextView(this).apply {
            text = "⏱ 15:00"
            setTextColor(Color.parseColor("#FBBF24"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tReset = TextView(this).apply {
            text = "↺"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = makeButtonDrawable("#26FFFFFF", 18)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(38)).apply { marginEnd = dp(6) }
            setOnClickListener { DynamicIslandHub.resetTimer() }
        }
        timerToggleBtn = TextView(this).apply {
            text = "Başlat"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#04111D"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            background = makeButtonDrawable("#34D399", 18)
            layoutParams = LinearLayout.LayoutParams(dp(68), dp(38))
            setOnClickListener { DynamicIslandHub.toggleTimer() }
        }
        timerRow.addView(timerLabel)
        timerRow.addView(tReset)
        timerRow.addView(timerToggleBtn)
        card.addView(timerRow)

        val presetRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, dp(10))
        }
        listOf(5, 15, 25).forEachIndexed { idx, mins ->
            val p = TextView(this).apply {
                text = "${mins} dk"
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                typeface = Typeface.DEFAULT_BOLD
                background = makeButtonDrawable("#24FFFFFF", 12)
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                    if (idx < 2) marginEnd = dp(6)
                }
                setOnClickListener { DynamicIslandHub.setTimerPresetMinutes(mins) }
            }
            presetRow.addView(p)
        }
        card.addView(presetRow)

        // Stopwatch Row
        val swRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        swLabel = TextView(this).apply {
            text = "00:00.0"
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val swReset = TextView(this).apply {
            text = "↺"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = makeButtonDrawable("#26FFFFFF", 18)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(38)).apply { marginEnd = dp(6) }
            setOnClickListener { DynamicIslandHub.resetStopwatch() }
        }
        swToggleBtn = TextView(this).apply {
            text = "Kronometre"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#04111D"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            background = makeButtonDrawable("#38BDF8", 18)
            layoutParams = LinearLayout.LayoutParams(dp(84), dp(38))
            setOnClickListener { DynamicIslandHub.toggleStopwatch() }
        }
        swRow.addView(swLabel)
        swRow.addView(swReset)
        swRow.addView(swToggleBtn)
        card.addView(swRow)

        return card
    }

    private fun buildAlertsPanel(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            tag = IslandPanelTab.ALERTS
            background = makeInnerCardDrawable()
            setPadding(dp(12), dp(10), dp(12), dp(10))
            visibility = View.GONE
        }
        alertsList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        card.addView(alertsList)
        return card
    }

    private fun buildControlsPanel(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            tag = IslandPanelTab.CONTROLS
            background = makeInnerCardDrawable()
            setPadding(dp(12), dp(10), dp(12), dp(10))
            visibility = View.GONE
        }
        val gridRow1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(8))
        }
        torchBtn = TextView(this).apply {
            text = "Fener"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            background = makeButtonDrawable("#26FFFFFF", 14)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(6) }
            setOnClickListener { DynamicIslandHub.toggleTorch(this@DynamicIslandOverlayService) }
        }
        ringerBtn = TextView(this).apply {
            text = "Zil Açık"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            background = makeButtonDrawable("#26FFFFFF", 14)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginStart = dp(6) }
            setOnClickListener { DynamicIslandHub.cycleRingerMode(this@DynamicIslandOverlayService) }
        }
        gridRow1.addView(torchBtn)
        gridRow1.addView(ringerBtn)
        card.addView(gridRow1)

        val gridRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val camBtn = TextView(this).apply {
            text = "Kamera"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            background = makeButtonDrawable("#26FFFFFF", 14)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(6) }
            setOnClickListener {
                setExpanded(false)
                DynamicIslandHub.openCamera(this@DynamicIslandOverlayService)
            }
        }
        val stopBtn = TextView(this).apply {
            text = "Adacığı Kapat"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            background = makeButtonDrawable("#99FB7185", 14)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginStart = dp(6) }
            setOnClickListener { stopSelf() }
        }
        gridRow2.addView(camBtn)
        gridRow2.addView(stopBtn)
        card.addView(gridRow2)

        statusLine = TextView(this).apply {
            setTextColor(Color.parseColor("#B0FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        card.addView(statusLine)

        return card
    }

    private fun attachOverlay() {
        val wm = windowManager ?: return
        val root = rootContainer ?: return
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(if (isLandscape()) 6 else 10)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = lp
        try {
            wm.addView(root, lp)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun detachOverlay() {
        val wm = windowManager ?: return
        val root = rootContainer ?: return
        try {
            wm.removeView(root)
        } catch (_: Exception) {
        }
        rootContainer = null
        capsuleView = null
    }

    private fun toggleExpanded() = setExpanded(!isExpanded)

    private fun setExpanded(open: Boolean) {
        if (isExpanded == open) return
        isExpanded = open
        compactRow.visibility = if (open) View.GONE else View.VISIBLE
        expandedCol.visibility = if (open) View.VISIBLE else View.GONE
        capsuleView?.background = makePillDrawable(latestSnapshot.isAeroTheme, open)
        if (open) renderExpandedTab()
        applyResponsiveLayout(animate = true)
    }

    private fun applyResponsiveLayout(animate: Boolean = false) {
        val capsule = capsuleView ?: return
        val root = rootContainer ?: return
        val lp = layoutParams ?: return
        val land = isLandscape()
        val screenW = resources.displayMetrics.widthPixels
        val targetW = if (isExpanded) {
            minOf(screenW - dp(if (land) 48 else 24), dp(if (land) 460 else 360))
        } else {
            val hasBanner = latestSnapshot.banner.kind != IslandBannerKind.NONE
            minOf(screenW - dp(32), dp(if (hasBanner || land) 292 else 224))
        }
        val flp = capsule.layoutParams as? FrameLayout.LayoutParams ?: return
        if (animate) {
            val startW = flp.width.takeIf { it > 0 } ?: targetW
            ValueAnimator.ofInt(startW, targetW).apply {
                duration = 200L
                addUpdateListener { va ->
                    flp.width = va.animatedValue as Int
                    capsule.layoutParams = flp
                }
                start()
            }
        } else {
            flp.width = targetW
            capsule.layoutParams = flp
        }
        lp.y = dp(if (land) 6 else 10)
        try {
            windowManager?.updateViewLayout(root, lp)
        } catch (_: Exception) {
        }
    }

    private fun observeHub() {
        scope.launch {
            DynamicIslandHub.state.collectLatest { snap ->
                latestSnapshot = snap
                renderSnapshot(snap)
            }
        }
    }

    private fun renderSnapshot(snap: DynamicIslandSnapshot) {
        capsuleView?.background = makePillDrawable(snap.isAeroTheme, isExpanded)

        // Compact pill priority: Call > Banner > Timer > Stopwatch > Media > Idle Clock
        val banner = snap.banner
        when {
            snap.activeCall != null -> {
                showCompactIcon(snap.activeCall.appIcon, "#34D399")
                compactTitleView.text = snap.activeCall.title.ifBlank { "Gelen Arama" }
                compactRightText.text = "Arama"
                compactEqView.visibility = View.VISIBLE
                compactEqView.setActive(true, Color.parseColor("#34D399"))
            }
            banner.kind != IslandBannerKind.NONE -> {
                showCompactIcon(banner.icon, when (banner.kind) {
                    IslandBannerKind.CHARGING -> "#34D399"
                    IslandBannerKind.RINGER -> "#FBBF24"
                    IslandBannerKind.TORCH -> "#FDE047"
                    IslandBannerKind.TIMER_DONE -> "#FB7185"
                    else -> "#38BDF8"
                })
                compactTitleView.text = banner.title
                compactRightText.text = banner.subtitle.take(14)
                compactEqView.visibility = View.GONE
                compactEqView.setActive(false, Color.WHITE)
            }
            snap.timer.isRunning -> {
                showCompactIcon(null, "#FBBF24")
                compactTitleView.text = "Zamanlayıcı"
                compactRightText.text = snap.timer.formatted()
                compactEqView.visibility = View.GONE
            }
            snap.media.isPlaying -> {
                showCompactIcon(snap.media.albumArt, "#38BDF8")
                compactTitleView.text = snap.media.title.ifBlank { "Ses Çalıyor" }
                compactRightText.text = ""
                compactEqView.visibility = View.VISIBLE
                compactEqView.setActive(true, Color.parseColor("#38BDF8"))
            }
            else -> {
                showCompactIcon(null, if (snap.isCharging) "#34D399" else "#38BDF8")
                val cal = java.util.Calendar.getInstance()
                val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
                val m = cal.get(java.util.Calendar.MINUTE)
                compactTitleView.text = String.format("%02d:%02d", h, m)
                compactRightText.text = "%${snap.batteryPercent}${if (snap.isCharging) " ⚡" else ""}"
                compactEqView.visibility = View.GONE
            }
        }

        // Music panel
        if (snap.media.albumArt != null) {
            musicArtView.setImageBitmap(snap.media.albumArt)
        } else {
            musicArtView.setImageDrawable(null)
        }
        musicTitleView.text = snap.media.title.ifBlank { if (snap.media.isPlaying) "Aktif Ses" else "Medya Yok" }
        musicArtistView.text = listOf(snap.media.artist, snap.media.appLabel)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifBlank { "Çalan medya burada görünür" }
        musicOutputBadge.text = snap.media.outputLabel
        musicPlayBtn.text = if (snap.media.isPlaying) "⏸" else "▶"
        musicSeekBar.isEnabled = snap.media.durationMs > 0L
        musicVolSeek.progress = snap.media.volumePercent

        // Controls
        torchBtn.text = if (snap.isTorchOn) "Fener: Açık" else "Fener"
        torchBtn.background = makeButtonDrawable(if (snap.isTorchOn) "#D9FBBF24" else "#26FFFFFF", 14)
        torchBtn.setTextColor(if (snap.isTorchOn) Color.parseColor("#04111D") else Color.WHITE)
        ringerBtn.text = snap.ringerState.label
        statusLine.text = if (snap.hasNotificationAccess) {
            "Bildirim & Müzik Erişimi Aktif • Pil %${snap.batteryPercent}"
        } else {
            "Şarkı adı ve bildirimler için NovaDesk'ten bildirim izni verin"
        }

        renderAlerts(snap.notifications)
        updateLiveClocksAndProgress()
        if (!isExpanded) applyResponsiveLayout(animate = false)
    }

    private fun renderExpandedTab() {
        for (i in 0 until tabRow.childCount) {
            val child = tabRow.getChildAt(i) as? TextView ?: continue
            val isSelected = child.tag == activeTab
            child.background = makeButtonDrawable(if (isSelected) "#38BDF8" else "#1FFFFFFF", 12)
            child.setTextColor(if (isSelected) Color.parseColor("#04111D") else Color.WHITE)
        }
        for (i in 0 until panelContainer.childCount) {
            val child = panelContainer.getChildAt(i)
            child.visibility = if (child.tag == activeTab) View.VISIBLE else View.GONE
        }
    }

    private fun renderAlerts(items: List<IslandNotificationItem>) {
        alertsList.removeAllViews()
        if (items.isEmpty()) {
            alertsList.addView(
                TextView(this).apply {
                    text = if (latestSnapshot.hasNotificationAccess) {
                        "Yeni bildirim veya arama yok"
                    } else {
                        "Bildirimleri görmek için izin verin"
                    }
                    setTextColor(Color.parseColor("#B0FFFFFF"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    gravity = Gravity.CENTER
                    setPadding(0, dp(16), 0, dp(16))
                },
            )
            return
        }
        items.take(3).forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = makeButtonDrawable(if (item.isCall) "#4434D399" else "#1FFFFFFF", 14)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = dp(6) }
                setOnClickListener {
                    setExpanded(false)
                    DynamicIslandHub.openNotification(this@DynamicIslandOverlayService, item)
                }
            }
            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            textCol.addView(TextView(this).apply {
                text = "${item.appLabel} • ${item.title}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            if (item.text.isNotBlank()) {
                textCol.addView(TextView(this).apply {
                    text = item.text
                    setTextColor(Color.parseColor("#C8FFFFFF"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
            }
            val dismiss = TextView(this).apply {
                text = "✕"
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#CCFFFFFF"))
                layoutParams = LinearLayout.LayoutParams(dp(32), dp(32))
                setOnClickListener { DynamicIslandHub.dismissNotificationLocally(item.key) }
            }
            row.addView(textCol)
            row.addView(dismiss)
            alertsList.addView(row)
        }
    }

    private fun updateLiveClocksAndProgress() {
        val nowElapsed = SystemClock.elapsedRealtime()
        val media = latestSnapshot.media
        if (media.durationMs > 0L) {
            val pos = media.estimatedPositionMs(nowElapsed)
            musicSeekBar.progress = ((pos * 1000L) / media.durationMs).toInt().coerceIn(0, 1000)
            musicPosLabel.text = formatDuration(pos)
            musicDurLabel.text = formatDuration(media.durationMs)
        } else {
            musicSeekBar.progress = 0
            musicPosLabel.text = "0:00"
            musicDurLabel.text = "0:00"
        }

        timerLabel.text = "⏱ ${latestSnapshot.timer.formatted()}"
        timerToggleBtn.text = if (latestSnapshot.timer.isRunning) "Durdur" else "Başlat"
        timerToggleBtn.background = makeButtonDrawable(if (latestSnapshot.timer.isRunning) "#FB7185" else "#34D399", 18)

        swLabel.text = latestSnapshot.stopwatch.formatted(nowElapsed)
        swToggleBtn.text = if (latestSnapshot.stopwatch.isRunning) "Durdur" else "Başlat"
    }

    private fun showCompactIcon(bmp: Bitmap?, dotHex: String) {
        if (bmp != null) {
            compactArtView.setImageBitmap(bmp)
            compactArtView.visibility = View.VISIBLE
            compactDotView.visibility = View.GONE
        } else {
            compactArtView.visibility = View.GONE
            compactDotView.visibility = View.VISIBLE
            (compactDotView.background as? GradientDrawable)?.setColor(Color.parseColor(dotHex))
        }
    }

    private fun formatDuration(ms: Long): String {
        val totalSecs = (ms / 1000L).coerceAtLeast(0L)
        val m = totalSecs / 60L
        val s = totalSecs % 60L
        return String.format("%d:%02d", m, s)
    }

    private class EqualizerBarsView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#38BDF8") }
        private val rect = RectF()
        private var phase = 0f
        private var animating = false
        private val anim = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
            duration = 950L
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
        }

        fun setActive(active: Boolean, color: Int) {
            paint.color = color
            if (active && !animating) {
                animating = true
                anim.start()
            } else if (!active && animating) {
                animating = false
                anim.cancel()
            }
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val barW = w / 6f
            val gap = (w - barW * 4f) / 3f
            val seeds = floatArrayOf(0f, 1.3f, 2.5f, 0.7f)
            for (i in 0..3) {
                val frac = 0.28f + 0.68f * ((sin(phase + seeds[i]) + 1f) * 0.5f)
                val barH = h * frac
                val left = i * (barW + gap)
                val top = (h - barH) / 2f
                rect.set(left, top, left + barW, top + barH)
                canvas.drawRoundRect(rect, barW, barW, paint)
            }
        }
    }
}
