package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.Address
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

class LocationManager(private val context: Context) {

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun hasLocationPermission(): Boolean {
        val fineLocation = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
        val coarseLocation = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION)
        return fineLocation == PackageManager.PERMISSION_GRANTED || coarseLocation == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentGpsLocation(): Address {

        if (!hasLocationPermission()) {
            return Address(
                label = "Location Permission Required",
                fullAddress = "Tap here to grant location permission for live address",
                landmark = "Permission Needed",
                latitude = 12.9716,
                longitude = 77.5946,
                isDefault = false
            )
        }

        return suspendCancellableCoroutine { continuation ->
            try {
                val locationRequest = com.google.android.gms.location.LocationRequest.Builder(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    1000L
                ).setMaxUpdates(1).build()

                val locationCallback = object : com.google.android.gms.location.LocationCallback() {
                    override fun onLocationResult(result: com.google.android.gms.location.LocationResult) {
                        fusedLocationClient.removeLocationUpdates(this)
                        val location = result.lastLocation
                        if (location != null) {
                            val addressString = getAddressFromCoordinates(location.latitude, location.longitude)
                            if (continuation.isActive) {
                                continuation.resume(
                                    Address(
                                        label = "Live Location",
                                        fullAddress = addressString,
                                        landmark = "GPS Live",
                                        latitude = location.latitude,
                                        longitude = location.longitude,
                                        isDefault = true
                                    )
                                )
                            }
                        } else {
                            if (continuation.isActive) {
                                continuation.resume(getDefaultFallbackAddress())
                            }
                        }
                    }
                }
                
                fusedLocationClient.requestLocationUpdates(
                    locationRequest,
                    locationCallback,
                    android.os.Looper.getMainLooper()
                ).addOnFailureListener {
                    if (continuation.isActive) {
                        continuation.resume(getDefaultFallbackAddress())
                    }
                }

                continuation.invokeOnCancellation {
                    fusedLocationClient.removeLocationUpdates(locationCallback)
                }

            } catch (e: Exception) {
                if (continuation.isActive) {
                    continuation.resume(getDefaultFallbackAddress())
                }
            }
        }
    }

    fun getAddressFromCoordinates(lat: Double, lng: Double): String {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val addresses = geocoder.getFromLocation(lat, lng, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    val line = addr.getAddressLine(0)
                    if (!line.isNullOrBlank()) line else "${addr.subLocality ?: addr.locality ?: "Location"}, ${addr.locality ?: "City"}"
                } else {
                    "Lat: %.4f, Lng: %.4f".format(lat, lng)
                }
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lng, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    val line = addr.getAddressLine(0)
                    if (!line.isNullOrBlank()) line else "${addr.subLocality ?: addr.locality ?: "Location"}, ${addr.locality ?: "City"}"
                } else {
                    "Lat: %.4f, Lng: %.4f".format(lat, lng)
                }
            }
        } catch (e: Exception) {
            "Lat: %.4f, Lng: %.4f".format(lat, lng)
        }
    }

    fun getDefaultFallbackAddress(): Address {
        return Address(
            label = "Current Location",
            fullAddress = "Select Delivery Address",
            landmark = "",
            latitude = 12.9716,
            longitude = 77.5946,
            isDefault = true
        )
    }

    private fun isEmulator(): Boolean {
        return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || Build.PRODUCT.contains("sdk_google")
                || Build.PRODUCT.contains("google_sdk")
                || Build.PRODUCT.contains("sdk")
                || Build.PRODUCT.contains("sdk_x86")
                || Build.PRODUCT.contains("sdk_gphone64_arm64")
                || Build.PRODUCT.contains("vbox86p")
                || Build.PRODUCT.contains("emulator")
                || Build.PRODUCT.contains("simulator")
    }
}

