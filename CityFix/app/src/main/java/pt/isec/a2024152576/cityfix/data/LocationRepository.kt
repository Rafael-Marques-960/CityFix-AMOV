package pt.isec.a2024152576.cityfix.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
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
        val tokenSource = CancellationTokenSource()
        val fresh = withTimeoutOrNull(5000L) {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token).await()
        }
        if (fresh != null) {
            fresh
        } else {
            tokenSource.cancel()
            val balancedSource = CancellationTokenSource()
            withTimeoutOrNull(3000L) {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, balancedSource.token).await()
            } ?: run {
                balancedSource.cancel()
                client.lastLocation.await()
            }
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
