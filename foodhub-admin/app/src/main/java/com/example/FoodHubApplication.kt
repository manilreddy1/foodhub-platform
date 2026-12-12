package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

class FoodHubApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
                Log.i("FoodHubApplication", "Successfully initialized default FirebaseApp")
            }
        } catch (e: Exception) {
            Log.e("FoodHubApplication", "Failed to initialize FirebaseApp: ${e.message}", e)
        }
    }
}
