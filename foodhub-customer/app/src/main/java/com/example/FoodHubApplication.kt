package com.example

import android.app.Application
import android.util.Log
import com.example.util.FoodHubNotificationManager
import com.google.firebase.FirebaseApp

class FoodHubApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
                Log.d("FoodHubApp", "FirebaseApp initialized from default config")
            }

            FoodHubNotificationManager.createNotificationChannel(this)
        } catch (e: Throwable) {
            Log.e("FoodHubApp", "Failed during FoodHubApplication onCreate", e)
        }
    }
}
