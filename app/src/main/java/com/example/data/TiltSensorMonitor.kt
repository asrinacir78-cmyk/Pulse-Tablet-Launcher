package com.example.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Lightweight accelerometer tilt monitor using SENSOR_DELAY_UI and a deadzone threshold
 * so resting devices emit zero unnecessary updates.
 */
class TiltSensorMonitor(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _tilt = MutableStateFlow(Offset.Zero)
    val tilt: StateFlow<Offset> = _tilt.asStateFlow()

    private var smoothX = 0f
    private var smoothY = 0f
    private var lastEmittedX = 0f
    private var lastEmittedY = 0f
    private var started = false
    private var enabled = true

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            stop()
            _tilt.value = Offset.Zero
        }
    }

    fun start() {
        if (!enabled || started || accelerometer == null) return
        sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
        started = true
    }

    fun stop() {
        if (!started) return
        sensorManager?.unregisterListener(this)
        started = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!enabled) return
        val rawX = event.values.getOrNull(0) ?: 0f
        val rawY = event.values.getOrNull(1) ?: 0f

        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val (remappedX, remappedY) = when (rotation) {
            Surface.ROTATION_90 -> -rawY to rawX
            Surface.ROTATION_180 -> -rawX to -rawY
            Surface.ROTATION_270 -> rawY to -rawX
            else -> rawX to rawY
        }

        val targetX = (remappedX / 7.5f).coerceIn(-1f, 1f)
        val targetY = (remappedY / 7.5f).coerceIn(-1f, 1f)
        val alpha = 0.14f
        smoothX += (targetX - smoothX) * alpha
        smoothY += (targetY - smoothY) * alpha

        if (abs(smoothX - lastEmittedX) > 0.015f || abs(smoothY - lastEmittedY) > 0.015f) {
            lastEmittedX = smoothX
            lastEmittedY = smoothY
            _tilt.value = Offset(smoothX, smoothY)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
