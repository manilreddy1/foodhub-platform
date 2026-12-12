package com.example.data.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName

data class Restaurant(
    val id: String = "",
    val name: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val email: String = "",
    val cuisine: String = "Indian, Fast Food",
    val city: String = "Bangalore",
    val gstNumber: String = "",
    val panNumber: String = "",
    val fssaiLicense: String = "",
    val address: String = "",
    val timing: String = "10:00 AM - 11:00 PM",
    val categories: List<String> = emptyList(),
    val isOnline: Boolean = true,
    val status: String = "CLOSED", // CLOSED, OPEN, APPROVED, PENDING_APPROVAL
    val approvalStatus: String = "PENDING", // PENDING, APPROVED, REJECTED
    @get:PropertyName("approved") @field:PropertyName("approved")
    val approved: Boolean = false, // Boolean flag used by admin panels
    val packagingCharge: Double = 15.0,
    val gstPercentage: Double = 5.0,
    val rating: Double = 0.0,
    val totalRatings: Int = 0,
    val imageUrl: String = "",
    val rejectionReason: String? = null,
    val password: String = "1234",
    val bankAccount: String = "",
    val ifscCode: String = "",
    val upiId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
) {
    @get:Exclude
    val isApproved: Boolean
        get() = status.equals("APPROVED", ignoreCase = true) ||
                approvalStatus.equals("APPROVED", ignoreCase = true) ||
                approved
}

data class MenuItem(
    val id: String = "",
    val restaurantId: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val category: String = "Main Course",
    val foodType: String = "VEG", // VEG, NON_VEG, EGG
    val isAvailable: Boolean = true,
    val imageUrl: String = "",
    val discountPercentage: Int = 0,
    val offerTag: String = "",
    val packagingChargeOverride: Double? = null
)

data class OrderItem(
    val itemId: String = "",
    val name: String = "",
    val quantity: Int = 1,
    val price: Double = 0.0,
    val foodType: String = "VEG",
    val notes: String = ""
)

data class Order(
    val id: String = "",
    val restaurantId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val items: List<OrderItem> = emptyList(),
    val subtotal: Double = 0.0,
    val taxes: Double = 0.0,
    val packagingCharge: Double = 0.0,
    val discount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val status: String = "PLACED", // NEW_ORDER, PREPARING, READY_FOR_PICKUP, OUT_FOR_DELIVERY, DELIVERED, CANCELLED
    val prepTimeMinutes: Int = 20,
    val deliveryPartnerName: String? = null,
    val deliveryPartnerPhone: String? = null,
    val pickupOtp: String = "",
    val handoverVerified: Boolean = false,
    val handoverNote: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val paymentMethod: String = "ONLINE", // ONLINE, COD
    val rejectionReason: String? = null
)

data class Coupon(
    val id: String = "",
    val code: String = "",
    val discountType: String = "PERCENTAGE", // PERCENTAGE, FLAT
    val value: Double = 20.0,
    val minOrderValue: Double = 200.0,
    val maxDiscount: Double = 100.0,
    val isActive: Boolean = true
)

data class Review(
    val id: String = "",
    val orderId: String = "",
    val customerName: String = "",
    val rating: Float = 5.0f,
    val comment: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val partnerReply: String? = null
)

data class Payout(
    val id: String = "",
    val amount: Double = 0.0,
    val dateFormatted: String = "",
    val status: String = "PAID", // PAID, PROCESSING, PENDING
    val bankAccountLast4: String = "4321",
    val ordersCount: Int = 0
)

data class OfferBanner(
    val id: String = "",
    val restaurantId: String = "",
    val imageUrl: String = "",
    val isActive: Boolean = true,
    val title: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String = "",
    val sender: String = "SUPPORT", // PARTNER, SUPPORT
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
