package pt.isec.a2024152576.cityfix.services

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.model.IncidentRow
import pt.isec.a2024152576.cityfix.utils.GeoUtils
import pt.isec.a2024152576.cityfix.utils.NotificationHelper

class ProximityService : Service() {

    companion object {
        const val EXIT_RADIUS_M = 30f
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val locationClient by lazy { LocationServices.getFusedLocationProviderClient(this) }
    private val repository by lazy { (applicationContext as CityFixApp).incidentRepository }

    @Volatile
    private var incidents: List<IncidentRow> = emptyList()
    private val notified = mutableSetOf<Long>()

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            checkProximity(location)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val notification = NotificationHelper.serviceNotification(this)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NotificationHelper.SERVICE_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(NotificationHelper.SERVICE_ID, notification)
            }
        } catch (e: Exception) {
            stopSelf()
            return
        }

        serviceScope.launch {
            val supabase = (applicationContext as CityFixApp).supabase
            supabase.auth.awaitInitialization()
            if (supabase.auth.currentUserOrNull() == null) {
                stopSelf()
                return@launch
            }
            loadIncidents()
            repository.incidentChanges()
                .catch { }
                .collect { loadIncidents() }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
            .setMinUpdateIntervalMillis(2000)
            .build()
        try {
            locationClient.requestLocationUpdates(request, locationCallback, mainLooper)
        } catch (e: SecurityException) {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        locationClient.removeLocationUpdates(locationCallback)
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun loadIncidents() {
        repository.activeIncidentRows().onSuccess { incidents = it }
    }

    private fun checkProximity(location: Location) {
        for (incident in incidents) {
            val distance = GeoUtils.distance(
                location.latitude, location.longitude, incident.latitude, incident.longitude
            )
            if (distance <= GeoUtils.PROXIMITY_RADIUS_M && incident.id !in notified) {
                notified.add(incident.id)
                serviceScope.launch {
                    repository.markOperatorNear(incident.id).onFailure { notified.remove(incident.id) }
                }
            } else if (distance > EXIT_RADIUS_M) {
                notified.remove(incident.id)
            }
        }
    }
}
