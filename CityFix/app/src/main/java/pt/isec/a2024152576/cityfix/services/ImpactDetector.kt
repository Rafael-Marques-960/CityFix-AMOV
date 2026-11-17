package pt.isec.a2024152576.cityfix.services

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlin.math.abs
import kotlin.math.sqrt

class ImpactDetector(private val context: Context, private val onImpact: () -> Unit) : SensorEventListener {

    companion object {
        const val IMPACT_THRESHOLD = 20.0f
        const val IMPACT_DEBOUNCE_MS = 10_000L
        const val MIN_SPEED_MPS = 1.5f
        const val FIX_TIMEOUT_MS = 10_000L
        const val LOCATION_INTERVAL_MS = 2000L
        const val LOCATION_MIN_INTERVAL_MS = 1000L
        const val GRAVITY_FILTER_ALPHA = 0.8f
    }

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val locationClient = LocationServices.getFusedLocationProviderClient(context)

    private val gravity = FloatArray(3)
    private var hasGravity = false
    private var lastImpact = 0L

    private var lastFix: Location? = null
    private var lastFixTime = 0L
    private var moving = false
    private var locationActive = false

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            updateMoving(location)
        }
    }

    fun start() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gravitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        if (hasLocationPermission()) {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, LOCATION_INTERVAL_MS)
                .setMinUpdateIntervalMillis(LOCATION_MIN_INTERVAL_MS)
                .build()
            try {
                locationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
                locationActive = true
            } catch (e: SecurityException) {
            }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        locationClient.removeLocationUpdates(locationCallback)
        lastFix = null
        lastFixTime = 0L
        moving = false
        locationActive = false
        hasGravity = false
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun updateMoving(location: Location) {
        val now = System.currentTimeMillis()
        val previous = lastFix
        val bySpeed = location.hasSpeed() && location.speed >= MIN_SPEED_MPS
        val byDistance = previous != null && now > lastFixTime &&
                location.distanceTo(previous) / ((now - lastFixTime) / 1000f) >= MIN_SPEED_MPS
        moving = bySpeed || byDistance
        lastFix = location
        lastFixTime = now
    }

    private fun isMoving(): Boolean {
        if (!locationActive) return true
        if (System.currentTimeMillis() - lastFixTime > FIX_TIMEOUT_MS) return false
        return moving
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_GRAVITY) {
            gravity[0] = event.values[0]
            gravity[1] = event.values[1]
            gravity[2] = event.values[2]
            hasGravity = true
            return
        }
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val ax = event.values[0]
        val ay = event.values[1]
        val az = event.values[2]

        if (gravitySensor == null) {
            if (!hasGravity) {
                gravity[0] = ax
                gravity[1] = ay
                gravity[2] = az
                hasGravity = true
            } else {
                gravity[0] = GRAVITY_FILTER_ALPHA * gravity[0] + (1 - GRAVITY_FILTER_ALPHA) * ax
                gravity[1] = GRAVITY_FILTER_ALPHA * gravity[1] + (1 - GRAVITY_FILTER_ALPHA) * ay
                gravity[2] = GRAVITY_FILTER_ALPHA * gravity[2] + (1 - GRAVITY_FILTER_ALPHA) * az
            }
        }
        if (!hasGravity) return

        val g = sqrt(gravity[0] * gravity[0] + gravity[1] * gravity[1] + gravity[2] * gravity[2])
        if (g < 0.1f) return

        val vertical = (ax * gravity[0] + ay * gravity[1] + az * gravity[2]) / g
        val verticalLinear = vertical - g

        if (abs(verticalLinear) > IMPACT_THRESHOLD && isMoving()) {
            val now = System.currentTimeMillis()
            if (now - lastImpact >= IMPACT_DEBOUNCE_MS) {
                lastImpact = now
                onImpact()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
