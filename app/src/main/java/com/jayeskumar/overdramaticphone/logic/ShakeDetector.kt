package com.jayeskumar.overdramaticphone.logic

import kotlin.math.sqrt

/**
 * Turns raw accelerometer samples (m/s², including gravity) into discrete "shake" events.
 * Pure Kotlin, so it can be unit-tested without a phone or a sensor.
 */
class ShakeDetector(
    private val thresholdG: Float = 2.3f,
    private val cooldownMs: Long = 900L,
) {
    private var lastShakeMs = Long.MIN_VALUE / 2

    /** @return the shake intensity in g's above gravity if this sample counts as a new shake, else null. */
    fun onSample(x: Float, y: Float, z: Float, nowMs: Long): Float? {
        val g = sqrt(x * x + y * y + z * z) / GRAVITY
        if (g < thresholdG) return null
        if (nowMs - lastShakeMs < cooldownMs) return null
        lastShakeMs = nowMs
        return g - 1f
    }

    companion object {
        const val GRAVITY = 9.80665f
    }
}
