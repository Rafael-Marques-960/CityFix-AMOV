package pt.isec.a2024152576.cityfix.services

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

class ImpactDetector(context: Context, private val onImpact: () -> Unit) : SensorEventListener {

    companion object {
        const val MAX_ACCELERATION = 35.0f
        const val MIN_ACCELERATION = 0.5f
        const val IMPACT_DEBOUNCE_MS = 10_000L
    }

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var lastImpact = 0L

    fun start() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val magnitude = sqrt(x * x + y * y + z * z)
        if (magnitude > MAX_ACCELERATION || magnitude < MIN_ACCELERATION) {
            val now = System.currentTimeMillis()
            if (now - lastImpact >= IMPACT_DEBOUNCE_MS) {
                lastImpact = now
                onImpact()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
