package com.solarium.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.sqrt

data class MotionState(
    val tiltX: Float = 0f, // -1 (left) .. +1 (right)
    val tiltY: Float = 0f, // -1 (forward) .. +1 (back)
    val gravityZ: Float = 9.8f,
    val isFaceDownZen: Boolean = false,
    val sensorAvailable: Boolean = false,
)

/**
 * Native Android SensorManager controller:
 * - Drives physical water-line tilt and specular glass highlight via gravity/accelerometer
 * - Detects pocket double-shake to trigger eyes-free haptic Market Heartbeat
 * - Detects face-down desk placement (gravityZ < -8.2 m/s^2) to arm Zen Shield mode
 */
class MotionSensorController(
    context: Context,
    private val onPocketShake: () -> Unit,
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _state = MutableStateFlow(MotionState(sensorAvailable = accelSensor != null))
    val state: StateFlow<MotionState> = _state.asStateFlow()

    private var smoothX = 0f
    private var smoothY = 0f
    private var smoothZ = 9.8f
    private var lastShakeMs = 0L

    fun start() {
        val sensor = accelSensor ?: return
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    /** Allows touch-drag tilt on the glass dome when resting flat on a desk or emulator */
    fun nudgeInteractiveTilt(dx: Float, dy: Float) {
        smoothX = (smoothX + dx).coerceIn(-1f, 1f)
        smoothY = (smoothY + dy).coerceIn(-1f, 1f)
        _state.update { it.copy(tiltX = smoothX, tiltY = smoothY) }
    }

    fun settleInteractiveTilt() {
        smoothX *= 0.88f
        smoothY *= 0.88f
        _state.update { it.copy(tiltX = smoothX, tiltY = smoothY) }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val ax = event.values[0]
        val ay = event.values[1]
        val az = event.values[2]

        // Low-pass filter for silky water physics
        val alpha = 0.14f
        val normX = (-ax / 9.81f).coerceIn(-1f, 1f)
        val normY = ((ay - 4.5f) / 9.81f).coerceIn(-1f, 1f)
        smoothX += alpha * (normX - smoothX)
        smoothY += alpha * (normY - smoothY)
        smoothZ += 0.12f * (az - smoothZ)

        val faceDown = smoothZ < -8.2f
        _state.update {
            it.copy(
                tiltX = smoothX,
                tiltY = smoothY,
                gravityZ = smoothZ,
                isFaceDownZen = faceDown,
                sensorAvailable = true,
            )
        }

        // Pocket shake detection (eyes-free market heartbeat trigger)
        val mag = sqrt(ax * ax + ay * ay + az * az)
        val now = System.currentTimeMillis()
        if (mag > 18.2f && now - lastShakeMs > 1800L) {
            lastShakeMs = now
            onPocketShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
