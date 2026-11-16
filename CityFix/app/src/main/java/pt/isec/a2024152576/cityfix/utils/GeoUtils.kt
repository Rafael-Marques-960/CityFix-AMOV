package pt.isec.a2024152576.cityfix.utils

import android.content.Context
import android.location.Geocoder
import android.location.Location
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class AddressSuggestion(
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double
)

object GeoUtils {
    const val CENTER_LAT = 40.2096
    const val CENTER_LNG = -8.4195
    const val ANON_RADIUS_M = 10_000f
    const val PROXIMITY_RADIUS_M = 20f

    fun distance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, results)
        return results[0]
    }

    fun isInsideMunicipality(lat: Double, lng: Double): Boolean =
        distance(CENTER_LAT, CENTER_LNG, lat, lng) <= ANON_RADIUS_M

    suspend fun searchAddressSuggestions(context: Context, query: String, maxResults: Int = 5): List<AddressSuggestion> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext emptyList()
            try {
                if (!Geocoder.isPresent()) return@withContext emptyList()
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val results = geocoder.getFromLocationName(trimmed, maxResults) ?: emptyList()

                results.mapNotNull { address ->
                    val line = address.getAddressLine(0) ?: return@mapNotNull null
                    val title = address.thoroughfare ?: address.featureName ?: line.split(",").firstOrNull() ?: trimmed
                    val subtitleParts = listOfNotNull(address.subLocality, address.locality, address.adminArea, address.countryName)
                        .filter { it.isNotBlank() && it != title }
                        .distinct()
                    val subtitle = if (subtitleParts.isNotEmpty()) subtitleParts.joinToString(", ") else line
                    AddressSuggestion(
                        title = title,
                        subtitle = subtitle,
                        latitude = address.latitude,
                        longitude = address.longitude
                    )
                }.distinctBy { "${it.title}-${it.latitude}-${it.longitude}" }
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun findCoordinatesFromAddress(context: Context, address: String): Pair<Double, Double>? =
        withContext(Dispatchers.IO) {
            try {
                if (!Geocoder.isPresent()) return@withContext null
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val results = geocoder.getFromLocationName(address.trim(), 1)
                val item = results?.firstOrNull() ?: return@withContext null
                Pair(item.latitude, item.longitude)
            } catch (_: Exception) {
                null
            }
        }

    suspend fun findAddressFromCoordinates(context: Context, lat: Double, lng: Double): String? =
        withContext(Dispatchers.IO) {
            try {
                if (!Geocoder.isPresent()) return@withContext null
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val results = geocoder.getFromLocation(lat, lng, 1)
                val address = results?.firstOrNull() ?: return@withContext null
                address.getAddressLine(0) ?: address.thoroughfare
            } catch (_: Exception) {
                null
            }
        }
}
