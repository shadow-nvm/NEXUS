package com.agcst.nexus.core

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.sqrt

/**
 * Deliberate triple-shake detector. It requires three distinct acceleration peaks inside a
 * short window and ignores the noisy single jerks that happen when a phone is picked up,
 * dropped into a pocket or bumped on a table.
 */
class ShakeDetector(
    private val onShakePattern: () -> Unit,
) : SensorEventListener {

    private val peaks = ArrayDeque<Long>()
    private var lastPeakAt = 0L

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val now = SystemClock.elapsedRealtime()

        val x = event.values[0] / SensorManager.GRAVITY_EARTH
        val y = event.values[1] / SensorManager.GRAVITY_EARTH
        val z = event.values[2] / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(x * x + y * y + z * z)
        if (gForce < PEAK_G_FORCE) return

        // One physical shake produces several sensor samples; keep only the first in a burst.
        if (now - lastPeakAt < PEAK_DEBOUNCE_MS) return
        lastPeakAt = now
        peaks.addLast(now)
        while (peaks.isNotEmpty() && now - peaks.first() > PATTERN_WINDOW_MS) {
            peaks.removeFirst()
        }
        if (peaks.size >= REQUIRED_PEAKS) {
            peaks.clear()
            onShakePattern()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    /** Clears remembered peaks so a later listening session starts from zero. */
    fun reset() {
        peaks.clear()
        lastPeakAt = 0L
    }

    companion object {
        private const val PEAK_G_FORCE = 2.25
        private const val PEAK_DEBOUNCE_MS = 260L
        private const val PATTERN_WINDOW_MS = 1_900L
        private const val REQUIRED_PEAKS = 3
    }
}
