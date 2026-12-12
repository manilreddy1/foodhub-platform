package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class LocationHelper(private val context: Context) {

    private val tag = "FoodHubLocation"
    private val fusedLocationClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isLocationEnabled(): Boolean {
        return try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
            locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        } catch (e: Throwable) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun getLocationUpdates(intervalMs: Long = 5000L): Flow<Location> = callbackFlow {
        if (!hasLocationPermission() || !isLocationEnabled()) {
            Log.d(tag, "Location permission not granted or location provider disabled, using fallback location flow")
            awaitClose { }
            return@callbackFlow
        }

        val priority = Priority.PRIORITY_HIGH_ACCURACY
        val locationRequest = LocationRequest.Builder(
            priority,
            intervalMs
        ).setMinUpdateIntervalMillis(2000L).build()

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (location in result.locations) {
                    trySend(location)
                }
            }
        }

        var updatesRequested = false

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
            updatesRequested = true
            fusedLocationClient.lastLocation
                .addOnSuccessListener { lastLoc ->
                    if (lastLoc != null) {
                        trySend(lastLoc)
                    }
                }
                .addOnFailureListener { err ->
                    Log.w(tag, "FusedLocationClient lastLocation notice: ${err.message}")
                }
        } catch (e: Throwable) {
            Log.w(tag, "Location updates request handled: ${e.message}")
        }

        awaitClose {
            if (updatesRequested) {
                try {
                    fusedLocationClient.removeLocationUpdates(locationCallback)
                } catch (e: Throwable) {
                    Log.w(tag, "Error removing location updates: ${e.message}")
                }
            }
        }
    }

    data class AdaptiveLocationUpdate(
        val location: Location,
        val gpsBatteryState: com.example.model.GpsBatteryModeState
    )

    fun getSystemBatteryInfo(): Triple<Int, Boolean, Boolean> {
        return try {
            val intentFilter = android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus = context.registerReceiver(null, intentFilter)
            val level = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1) ?: -1
            val pct = if (level >= 0 && scale > 0) (level * 100 / scale.toFloat()).toInt() else 85
            val status = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING || status == android.os.BatteryManager.BATTERY_STATUS_FULL
            val isLow = pct <= 20 && !isCharging
            Triple(pct, isCharging, isLow)
        } catch (e: Throwable) {
            Triple(85, false, false)
        }
    }

    @SuppressLint("MissingPermission")
    fun getAdaptiveLocationUpdates(
        isManualSaver: Boolean = false,
        simulatedLowBatteryPct: Int? = null,
        simulatedStationary: Boolean? = null
    ): Flow<AdaptiveLocationUpdate> = callbackFlow {
        var lastLocation: Location? = null
        var stationaryCount = 0

        val (sysPct, sysCharging, sysLow) = getSystemBatteryInfo()
        val finalBatteryPct = simulatedLowBatteryPct ?: sysPct
        val finalIsCharging = if (simulatedLowBatteryPct != null) false else sysCharging
        val finalIsLow = finalBatteryPct <= 20 && !finalIsCharging

        val initialModeState = computeGpsBatteryMode(
            batteryPct = finalBatteryPct,
            isCharging = finalIsCharging,
            isLowBattery = finalIsLow,
            isStationary = simulatedStationary ?: false,
            manualSaver = isManualSaver,
            speedKmh = 0f
        )

        if (!hasLocationPermission() || !isLocationEnabled()) {
            Log.d(tag, "Location permission not granted or location provider disabled for adaptive flow, running fallback ticker")
            val tickerJob = launch(Dispatchers.Default) {
                var currentLat = 12.9716
                var currentLng = 77.5946
                while (isActive) {
                    delay(initialModeState.updateIntervalMs)
                    val (curSysPct, curSysCharging, curSysLow) = getSystemBatteryInfo()
                    val bPct = simulatedLowBatteryPct ?: curSysPct
                    val bCharging = if (simulatedLowBatteryPct != null) false else curSysCharging
                    val bLow = bPct <= 20 && !bCharging
                    val modeState = computeGpsBatteryMode(
                        batteryPct = bPct,
                        isCharging = bCharging,
                        isLowBattery = bLow,
                        isStationary = simulatedStationary ?: true,
                        manualSaver = isManualSaver,
                        speedKmh = 0f
                    )
                    val simLoc = Location("fallback_provider").apply {
                        latitude = currentLat
                        longitude = currentLng
                        accuracy = 10f
                        time = System.currentTimeMillis()
                    }
                    trySend(AdaptiveLocationUpdate(simLoc, modeState))
                }
            }
            awaitClose { tickerJob.cancel() }
            return@callbackFlow
        }

        val priority = Priority.PRIORITY_HIGH_ACCURACY

        val locationRequest = LocationRequest.Builder(
            priority,
            initialModeState.updateIntervalMs
        ).setMinUpdateIntervalMillis(2000L).build()

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val (currentSysPct, currentSysCharging, currentSysLow) = getSystemBatteryInfo()
                val batteryPct = simulatedLowBatteryPct ?: currentSysPct
                val isCharging = if (simulatedLowBatteryPct != null) false else currentSysCharging
                val isLowBattery = batteryPct <= 20 && !isCharging

                for (location in result.locations) {
                    val speedKmh = if (location.hasSpeed()) location.speed * 3.6f else 0f
                    val distanceMoved = lastLocation?.distanceTo(location) ?: 0f

                    val isStationaryDetected = if (simulatedStationary != null) {
                        simulatedStationary
                    } else {
                        if (distanceMoved < 4.0f && speedKmh < 1.0f) {
                            stationaryCount++
                        } else {
                            stationaryCount = 0
                        }
                        stationaryCount >= 2
                    }

                    lastLocation = location

                    val modeState = computeGpsBatteryMode(
                        batteryPct = batteryPct,
                        isCharging = isCharging,
                        isLowBattery = isLowBattery,
                        isStationary = isStationaryDetected,
                        manualSaver = isManualSaver,
                        speedKmh = speedKmh
                    )

                    trySend(AdaptiveLocationUpdate(location, modeState))
                }
            }
        }

        var updatesRequested = false

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
            updatesRequested = true
            fusedLocationClient.lastLocation
                .addOnSuccessListener { lastLoc ->
                    if (lastLoc != null) {
                        val (currentSysPct, currentSysCharging, currentSysLow) = getSystemBatteryInfo()
                        val batteryPct = simulatedLowBatteryPct ?: currentSysPct
                        val isCharging = if (simulatedLowBatteryPct != null) false else currentSysCharging
                        val isLowBattery = batteryPct <= 20 && !isCharging
                        val modeState = computeGpsBatteryMode(
                            batteryPct = batteryPct,
                            isCharging = isCharging,
                            isLowBattery = isLowBattery,
                            isStationary = simulatedStationary ?: false,
                            manualSaver = isManualSaver,
                            speedKmh = 0f
                        )
                        trySend(AdaptiveLocationUpdate(lastLoc, modeState))
                    }
                }
                .addOnFailureListener { err ->
                    Log.w(tag, "Adaptive lastLocation notice: ${err.message}")
                }
        } catch (e: Throwable) {
            Log.w(tag, "Adaptive location updates request exception: ${e.message}")
        }

        awaitClose {
            if (updatesRequested) {
                try {
                    fusedLocationClient.removeLocationUpdates(locationCallback)
                } catch (e: Throwable) {
                    Log.w(tag, "Error removing adaptive location updates: ${e.message}")
                }
            }
        }
    }

    fun computeGpsBatteryMode(
        batteryPct: Int,
        isCharging: Boolean,
        isLowBattery: Boolean,
        isStationary: Boolean,
        manualSaver: Boolean,
        speedKmh: Float
    ): com.example.model.GpsBatteryModeState {
        val effectiveLow = isLowBattery || manualSaver
        val mode = when {
            effectiveLow && isStationary -> com.example.model.BatteryTrackingMode.CRITICAL_SAVER
            effectiveLow -> com.example.model.BatteryTrackingMode.LOW_BATTERY_SAVER
            isStationary -> com.example.model.BatteryTrackingMode.STATIONARY_SAVER
            else -> com.example.model.BatteryTrackingMode.PERFORMANCE
        }

        val (intervalMs, label, energySaved) = when (mode) {
            com.example.model.BatteryTrackingMode.PERFORMANCE -> Triple(5000L, "Performance Mode (5s GPS)", 0)
            com.example.model.BatteryTrackingMode.STATIONARY_SAVER -> Triple(15000L, "Stationary Saver (15s GPS)", 35)
            com.example.model.BatteryTrackingMode.LOW_BATTERY_SAVER -> Triple(30000L, "Low Battery Saver (30s GPS)", 60)
            com.example.model.BatteryTrackingMode.CRITICAL_SAVER -> Triple(45000L, "Eco Critical Saver (45s GPS)", 80)
        }

        return com.example.model.GpsBatteryModeState(
            mode = mode,
            updateIntervalMs = intervalMs,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            isLowBattery = isLowBattery,
            isStationary = isStationary,
            isManualSaverEnabled = manualSaver,
            speedKmh = speedKmh,
            modeLabel = label,
            savedBatteryEnergyEstimatePct = energySaved
        )
    }


    suspend fun getAddressFromLocation(lat: Double, lng: Double): String = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                var resultAddress = ""
                geocoder.getFromLocation(lat, lng, 1) { addresses ->
                    if (addresses.isNotEmpty()) {
                        val addr = addresses[0]
                        val feature = addr.featureName ?: ""
                        val locality = addr.locality ?: addr.subLocality ?: ""
                        val adminArea = addr.adminArea ?: ""
                        resultAddress = listOfNotNull(feature, locality, adminArea)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                    }
                }
                if (resultAddress.isNotBlank()) return@withContext resultAddress
            }
            
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            if (!addresses.isNullOrEmpty()) {
                val addr = addresses[0]
                val line0 = addr.getAddressLine(0)
                if (!line0.isNullOrBlank()) return@withContext line0
                
                val feature = addr.featureName ?: ""
                val locality = addr.locality ?: addr.subLocality ?: ""
                val adminArea = addr.adminArea ?: ""
                val joined = listOfNotNull(feature, locality, adminArea)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                if (joined.isNotBlank()) return@withContext joined
            }
        } catch (e: Exception) {
            Log.w(tag, "Reverse geocoding failed: ${e.message}")
        }
        return@withContext String.format(Locale.US, "GPS: %.4f, %.4f", lat, lng)
    }
}
