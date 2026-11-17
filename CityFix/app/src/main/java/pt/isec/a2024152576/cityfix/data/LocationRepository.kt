package pt.isec.a2024152576.cityfix.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

class LocationRepository(context: Context) {
    private val client = LocationServices.getFusedLocationProviderClient(context)
    private val geocoder = Geocoder(context, Locale.getDefault())

    @SuppressLint("MissingPermission")
    suspend fun current(): Location? = try {
        val cached = client.lastLocation.await()
        if (cached != null && System.currentTimeMillis() - cached.time < 5 * 60 * 1000L) {
            cached
        } else {
            withTimeoutOrNull(2500L) {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
            } ?: cached
        }
    } catch (e: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    suspend fun street(latitude: Double, longitude: Double): String? = withContext(Dispatchers.IO) {
        try {
            geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()?.thoroughfare
        } catch (e: Exception) {
            null
        }
    }
}
