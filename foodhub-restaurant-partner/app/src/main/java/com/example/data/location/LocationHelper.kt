package com.example.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.util.Log
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

data class RealLocationResult(
    val latitude: Double,
    val longitude: Double,
    val fullAddress: String,
    val cityName: String,
    val isRealGps: Boolean
)

class LocationHelper(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): RealLocationResult {
        return try {
            val location: Location? = suspendCancellableCoroutine { continuation ->
                val locationRequest = com.google.android.gms.location.LocationRequest.Builder(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    1000L
                ).setMaxUpdates(1).build()

                val locationCallback = object : com.google.android.gms.location.LocationCallback() {
                    override fun onLocationResult(result: com.google.android.gms.location.LocationResult) {
                        fusedLocationClient.removeLocationUpdates(this)
                        if (continuation.isActive) continuation.resume(result.lastLocation)
                    }
                }

                fusedLocationClient.requestLocationUpdates(
                    locationRequest,
                    locationCallback,
                    android.os.Looper.getMainLooper()
                ).addOnFailureListener { e ->
                    Log.e("LocationHelper", "Failed to fetch GPS location: ${e.message}")
                    if (continuation.isActive) continuation.resume(null)
                }

                continuation.invokeOnCancellation {
                    fusedLocationClient.removeLocationUpdates(locationCallback)
                }
            }

            if (location != null) {
                val addressString = geocodeLocation(location.latitude, location.longitude)
                RealLocationResult(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    fullAddress = addressString,
                    cityName = extractCityFromAddress(addressString),
                    isRealGps = true
                )
            } else {
                fallbackDefaultLocation()
            }
        } catch (e: Exception) {
            Log.e("LocationHelper", "Location error: ${e.message}")
            fallbackDefaultLocation()
        }
    }

    fun geocodeLocation(lat: Double, lng: Double): String {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val addressLines = (0..address.maxAddressLineIndex).mapNotNull { address.getAddressLine(it) }
                if (addressLines.isNotEmpty()) {
                    addressLines.joinToString(", ")
                } else {
                    "${address.locality ?: address.subAdminArea ?: "Location"}, ${address.adminArea ?: ""}, Lat: $lat, Lng: $lng"
                }
            } else {
                "Lat: %.4f, Lng: %.4f".format(lat, lng)
            }
        } catch (e: Exception) {
            Log.w("LocationHelper", "Geocoder exception: ${e.message}")
            "GPS Coords: %.4f, %.4f".format(lat, lng)
        }
    }

    private fun extractCityFromAddress(address: String): String {
        val parts = address.split(",")
        return if (parts.size >= 2) parts[1].trim() else "Current City"
    }

    private fun fallbackDefaultLocation(): RealLocationResult {
        return RealLocationResult(
            latitude = 12.9716,
            longitude = 77.5946,
            fullAddress = "Indiranagar 100ft Road, Bengaluru, Karnataka, India",
            cityName = "Bengaluru",
            isRealGps = false
        )
    }
}
