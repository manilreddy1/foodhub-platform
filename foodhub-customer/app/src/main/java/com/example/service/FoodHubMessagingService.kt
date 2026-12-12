package com.example.service

import android.util.Log
import com.example.model.OrderStatus
import com.example.util.FoodHubNotificationManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class FoodHubMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New Firebase Cloud Messaging Registration Token: $token")
        // Store or register token with backend/firestore if needed
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM Message received from: ${remoteMessage.from}")

        val data = remoteMessage.data
        val orderId = data["orderId"] ?: "ord_latest"
        val statusStr = data["status"] ?: ""
        val title = remoteMessage.notification?.title ?: data["title"]
        val body = remoteMessage.notification?.body ?: data["body"]

        val status = OrderStatus.fromString(statusStr)

        FoodHubNotificationManager.showOrderStatusNotification(
            context = applicationContext,
            orderId = orderId,
            status = status,
            customTitle = title,
            customBody = body
        )
    }

    companion object {
        private const val TAG = "FoodHubMessagingService"
    }
}
