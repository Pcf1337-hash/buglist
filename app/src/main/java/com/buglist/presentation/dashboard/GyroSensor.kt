package com.buglist.presentation.dashboard

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.channels.Channel

/** Only this small drawing owns the sensor. No listeners on hidden screens or disabled motion. */
@Composable
internal fun rememberGyroPose(enabled: Boolean): State<GyroPose> {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val pose = remember { mutableStateOf(GyroPose()) }
    LaunchedEffect(context, lifecycle, enabled) {
        if (!enabled) { pose.value = GyroPose(); return@LaunchedEffect }
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val manager = context.getSystemService(SensorManager::class.java) ?: return@repeatOnLifecycle
            val rotation = manager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
                ?: manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val sensor = rotation ?: manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
                ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return@repeatOnLifecycle
            val input = GyroInput()
            val matrix = FloatArray(9)
            val angles = FloatArray(3)
            val wake = Channel<Unit>(Channel.CONFLATED)
            var target = GyroPose()
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.values.size < 3 || !event.values[0].isFinite() || !event.values[1].isFinite() || !event.values[2].isFinite()) return
                    val next = if (rotation != null) {
                        SensorManager.getRotationMatrixFromVector(matrix, event.values)
                        SensorManager.getOrientation(matrix, angles)
                        input.orientation(matrix[6], matrix[8], angles[0])
                    } else input.orientation(event.values[0] / SensorManager.GRAVITY_EARTH,
                        event.values[2] / SensorManager.GRAVITY_EARTH, 0f)
                    if (next != null && (kotlin.math.abs(next.x - target.x) + kotlin.math.abs(next.y - target.y) + kotlin.math.abs(next.turn - target.turn)) > .002f) {
                        target = next
                        wake.trySend(Unit)
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
            }
            val x = GyroAxis(); val y = GyroAxis(); val turn = GyroAxis()
            try {
                if (!manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)) return@repeatOnLifecycle
                while (true) {
                    wake.receive()
                    var previous = withFrameNanos { it }
                    do {
                        val active = withFrameNanos { now ->
                            val dt = (now - previous) / 1_000_000_000f
                            previous = now
                            val ax = x.advance(target.x, dt)
                            val ay = y.advance(target.y, dt)
                            val az = turn.advance(target.turn, dt)
                            pose.value = GyroPose(x.position, y.position, turn.position)
                            ax || ay || az
                        }
                    } while (active)
                }
            } finally {
                manager.unregisterListener(listener)
                wake.close()
                pose.value = GyroPose()
            }
        }
    }
    return pose
}
