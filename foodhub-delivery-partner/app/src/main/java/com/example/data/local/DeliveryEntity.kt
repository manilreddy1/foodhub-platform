package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "delivery_history")
data class DeliveryEntity(
    @PrimaryKey val orderId: String,
    val orderNumber: String,
    val restaurantName: String,
    val customerName: String,
    val customerAddress: String,
    val totalAmount: Double,
    val deliveryFee: Double,
    val tip: Double,
    val distanceKm: Double,
    val status: String,
    val completedAtTimestamp: Long
)
