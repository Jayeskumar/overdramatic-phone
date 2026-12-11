package com.jayeskumar.overdramaticphone.device

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.jayeskumar.overdramaticphone.logic.ShakeDetector

data class BatteryReading(val percent: Int, val charging: Boolean)

private fun Intent.toBatteryReading(): BatteryReading? {
    val level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return null
    val status = getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL ||
        getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
    return BatteryReading((level * 100f / scale).toInt().coerceIn(0, 100), charging)
}

/** Registers for ACTION_BATTERY_CHANGED (a sticky broadcast, so the current value arrives immediately). */
@Composable
fun BatteryListener(onBattery: (percent: Int, charging: Boolean) -> Unit) {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onBattery)
    DisposableEffect(context) {
        var last: BatteryReading? = null
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val reading = intent?.toBatteryReading() ?: return
                if (reading != last) {
                    last = reading
                    callback(reading.percent, reading.charging)
                }
            }
        }
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        sticky?.toBatteryReading()?.let {
            last = it
            callback(it.percent, it.charging)
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
}

/** Listens to the accelerometer and reports shakes (intensity in g's above gravity). */
@Composable
fun ShakeListener(enabled: Boolean, onShake: (intensity: Float) -> Unit) {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onShake)
    DisposableEffect(context, enabled) {
        if (!enabled) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val detector = ShakeDetector()
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.values.size < 3) return
                    val intensity = detector.onSample(
                        event.values[0], event.values[1], event.values[2], SystemClock.elapsedRealtime(),
                    )
                    if (intensity != null) callback(intensity)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accelerometer != null) {
                sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose { sensorManager?.unregisterListener(listener) }
        }
    }
}
