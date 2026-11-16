package pt.isec.a2024152576.cityfix.services

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.sqrt

class ImpactDetector(context: Context, private val onImpact: () -> Unit) : SensorEventListener {

    companion object {
        const val IMPACT_THRESHOLD = 12f
        const val IMPACT_DEBOUNCE_MS = 10_000L
        const val GRAVITY_ALPHA = 0.8f
    }

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val linearSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var gravity: FloatArray? = null
    private var lastImpact = 0L

    fun start() {
        if (linearSensor != null) {
            sensorManager.registerListener(this, linearSensor, SensorManager.SENSOR_DELAY_GAME)
            if (gravitySensor != null) {
                sensorManager.registerListener(this, gravitySensor, SensorManager.SENSOR_DELAY_GAME)
            }
        } else if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GRAVITY -> gravity = event.values.clone()
            Sensor.TYPE_LINEAR_ACCELERATION -> {
                checkImpact(vertical(event.values[0], event.values[1], event.values[2]))
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val g = gravity ?: floatArrayOf(0f, 0f, 0f)
                for (i in 0..2) {
                    g[i] = GRAVITY_ALPHA * g[i] + (1 - GRAVITY_ALPHA) * event.values[i]
                }
                gravity = g
                checkImpact(
                    vertical(event.values[0] - g[0], event.values[1] - g[1], event.values[2] - g[2])
                )
            }
        }
    }

    private fun vertical(x: Float, y: Float, z: Float): Float {
        val g = gravity ?: return z
        val norm = sqrt(g[0] * g[0] + g[1] * g[1] + g[2] * g[2])
        if (norm == 0f) return z
        return (x * g[0] + y * g[1] + z * g[2]) / norm
    }

    private fun checkImpact(vertical: Float) {
        if (abs(vertical) <= IMPACT_THRESHOLD) return
        val now = System.currentTimeMillis()
        if (now - lastImpact < IMPACT_DEBOUNCE_MS) return
        lastImpact = now
        onImpact()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
