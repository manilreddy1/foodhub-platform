package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Build

object LocationServiceHelper {
    fun startService(context: Context, partnerId: String, activeOrderId: String? = null) {
        val intent = Intent(context, LocationForegroundService::class.java).apply {
            putExtra("PARTNER_ID", partnerId)
            if (activeOrderId != null) {
                putExtra("ACTIVE_ORDER_ID", activeOrderId)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stopService(context: Context) {
        val intent = Intent(context, LocationForegroundService::class.java)
        context.stopService(intent)
    }
}
