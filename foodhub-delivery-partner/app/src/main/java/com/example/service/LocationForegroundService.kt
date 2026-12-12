package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import android.location.Location
import com.example.data.location.LocationHelper
import com.example.data.remote.FirebaseService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

class LocationForegroundService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var locationHelper: LocationHelper
    private lateinit var firebaseService: FirebaseService
    private var partnerId: String? = null
    private var activeOrderId: String? = null

    override fun onCreate() {
        super.onCreate()
        locationHelper = LocationHelper(this)
        firebaseService = FirebaseService()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        partnerId = intent?.getStringExtra("PARTNER_ID") ?: partnerId
        activeOrderId = intent?.getStringExtra("ACTIVE_ORDER_ID") ?: activeOrderId
        
        val notification = createNotification()
        startForeground(1, notification)

        startLocationUpdates()

        return START_STICKY
    }

    private fun startLocationUpdates() {
        serviceScope.launch {
            try {
                locationHelper.getLocationUpdates().collectLatest { location: Location ->
                    val lat = location.latitude
                    val lng = location.longitude
                    val pId = partnerId
                    if (!pId.isNullOrBlank()) {
                        firebaseService.updatePartnerLocation(pId, lat, lng, activeOrderId)
                    }
                }
            } catch (e: Exception) {
                Log.e("LocationService", "Error in location updates: ${e.message}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "LOCATION_SERVICE_CHANNEL",
                "Live Tracking Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, "LOCATION_SERVICE_CHANNEL")
            .setContentTitle("FoodHub Live Tracking")
            .setContentText("Updating live GPS location to customers")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
    }
}
