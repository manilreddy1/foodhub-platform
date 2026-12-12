package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.model.OrderStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class InAppNotification(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis(),
    val iconType: String = "INFO", // ORDER, OTP, OFFER, SECURITY
    var isRead: Boolean = false
)

object FoodHubNotificationManager {

    const val CHANNEL_ID = "foodhub_order_updates_channel"
    const val CHANNEL_NAME = "Order Status Updates"
    const val CHANNEL_DESC = "Notifications for real-time food order status updates (Confirmation, Preparation, Delivery)"

    private val _notificationsList = MutableStateFlow<List<InAppNotification>>(emptyList())
    val notificationsList: StateFlow<List<InAppNotification>> = _notificationsList.asStateFlow()

    fun addInAppNotification(title: String, body: String, iconType: String = "INFO") {
        val newNotification = InAppNotification(title = title, body = body, iconType = iconType)
        _notificationsList.value = listOf(newNotification) + _notificationsList.value
    }

    fun markAllAsRead() {
        _notificationsList.value = _notificationsList.value.map { it.copy(isRead = true) }
    }

    fun clearNotifications() {
        _notificationsList.value = emptyList()
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableVibration(true)
                enableLights(true)
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showOrderStatusNotification(
        context: Context,
        orderId: String,
        status: OrderStatus,
        customTitle: String? = null,
        customBody: String? = null
    ) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_ORDER_ID", orderId)
        }

        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            orderId.hashCode(),
            intent,
            pendingIntentFlags
        )

        val title = customTitle ?: when (status.stepIndex) {
            0 -> if (status == OrderStatus.PREPARING) "Order Confirmed! 🍕" else "Order Received! 🍕"
            1 -> "Chef is Preparing Your Meal 👨‍🍳"
            2 -> if (status == OrderStatus.READY_FOR_PICKUP) "Driver at Restaurant 🛵" else "Order Ready for Pickup! 🛍️"
            3 -> "Out for Delivery! 🛵"
            4 -> "Order Delivered! Enjoy your meal 😋"
            else -> "Order Update ❌"
        }

        val body = customBody ?: when (status.stepIndex) {
            0 -> "Your order #$orderId has been placed and received by the restaurant."
            1 -> "Your delicious food is being prepared in the kitchen."
            2 -> "Your order is ready or executive has arrived at the restaurant."
            3 -> "The delivery partner is on the way to your address."
            4 -> "Your order has arrived. Tap to view summary or leave a review."
            else -> "Order #$orderId status: ${status.label}."
        }

        addInAppNotification(title, body, "ORDER")

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        val notificationId = (orderId + status.name).hashCode()
        notificationManager.notify(notificationId, builder.build())
    }

    fun showOtpNotification(context: Context, phone: String, otpCode: String) {
        createNotificationChannel(context)

        val title = "FoodHub Verification Code 🔐"
        val body = "Your OTP for +91 $phone is $otpCode. Valid for 5 minutes. Do not share this code with anyone."

        addInAppNotification(title, body, "OTP")

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        notificationManager.notify(999123, builder.build())
    }
}
