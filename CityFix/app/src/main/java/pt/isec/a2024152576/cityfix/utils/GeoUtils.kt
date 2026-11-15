package pt.isec.a2024152576.cityfix.utils

import android.location.Location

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
}