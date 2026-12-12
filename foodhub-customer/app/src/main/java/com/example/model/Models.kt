package com.example.model

import com.google.firebase.firestore.Exclude
import java.util.UUID

data class UserProfile(
    val uid: String = "",
    val customId: String = "", // e.g. CUST-789, REST-101, ADMIN-001
    val restaurantId: String = "", // Associated unique Restaurant ID if Manager/Owner
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val role: String = "CUSTOMER", // CUSTOMER, ADMIN, MANAGER
    val defaultAddress: Address? = null,
    val savedAddresses: List<Address> = emptyList(),
    val walletBalance: Double = 0.0,
    val favoriteRestaurantIds: List<String> = emptyList(),
    val favoriteFoodIds: List<String> = emptyList()
)

data class OfferBanner(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val subtitle: String = "",
    val couponCode: String = "",
    val colorHex: String = "#FF6D00",
    val isActive: Boolean = true
)

data class Address(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Home", // Home, Work, Other
    val fullAddress: String = "",
    val landmark: String = "",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val isDefault: Boolean = true
)

data class Restaurant(
    val id: String = "",
    val restaurantCode: String = "", // Unique ID code e.g. REST-101
    val ownerId: String = "", // Unique ID of assigned restaurant manager/owner
    val name: String = "",
    val description: String = "",
    val logoUrl: String = "",
    val bannerUrl: String = "",
    val rating: Double = 0.0,
    val ratingCount: Int = 0,
    val deliveryTimeMinutes: Int = 0,
    val deliveryFee: Double = 0.0,
    val minOrderAmount: Double = 0.0,
    val categories: List<String> = emptyList(), // e.g. ["Biryani", "Burgers", "Pizza"]
    val address: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val isOpen: Boolean = true,
    val status: String = "OPEN", // OPEN, CLOSED
    val tags: List<String> = emptyList(),
    val discountOffer: String = "",
    val approvalStatus: String = "APPROVED" // APPROVED, PENDING, REJECTED
)

data class MenuItem(
    val id: String = "",
    val restaurantId: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val imageUrl: String = "",
    val category: String = "Main Course",
    val isVeg: Boolean = true,
    val isBestseller: Boolean = false,
    val isAvailable: Boolean = true,
    val customizationGroups: List<CustomizationGroup> = emptyList()
)

data class CustomizationGroup(
    val id: String = "",
    val title: String = "",
    val minSelect: Int = 0,
    val maxSelect: Int = 1,
    val options: List<CustomizationOption> = emptyList()
)

data class CustomizationOption(
    val id: String = "",
    val name: String = "",
    val price: Double = 0.0
)

data class CartItem(
    val id: String = UUID.randomUUID().toString(),
    val menuItem: MenuItem,
    val selectedCustomizations: List<CustomizationOption> = emptyList(),
    val quantity: Int = 1,
    val specialInstructions: String = ""
) {
    val unitPrice: Double
        get() = menuItem.price + selectedCustomizations.sumOf { it.price }

    val totalPrice: Double
        get() = unitPrice * quantity
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PLACED("Order Placed", 0),
    PREPARING("Preparing Food", 1),
    READY_FOR_PICKUP("Ready for Pickup", 2),
    ACCEPTED("Driver Assigned", 2),
    AT_RESTAURANT("Driver at Restaurant", 2),
    PICKED_UP("Order Picked Up", 3),
    ON_THE_WAY("On the Way", 3),
    OUT_FOR_DELIVERY("Out for Delivery", 3),
    DELIVERED("Delivered", 4),
    CANCELLED("Cancelled", -1);

    companion object {
        fun fromString(value: String?): OrderStatus {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: PLACED
        }
    }
}

data class Order(
    val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val restaurantAddress: String = "",
    val deliveryAddress: Address = Address(),
    val items: List<OrderItem> = emptyList(),
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 35.0,
    val tax: Double = 18.0,
    val discount: Double = 0.0,
    val tip: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = "Online Payment", // UPI, Card, Wallet, COD
    val paymentStatus: String = "Paid", // Paid, Pending, Refunded
    val status: OrderStatus = OrderStatus.PLACED,
    val createdAt: Long = System.currentTimeMillis(),
    val estimatedDeliveryMinutes: Int = 30,
    val deliveryPartnerId: String = "",
    val deliveryPartnerName: String = "",
    val deliveryPartnerPhone: String = "",
    val deliveryPartnerLat: Double = 0.0,
    val deliveryPartnerLng: Double = 0.0,
    val isRated: Boolean = false,
    val userRating: Double = 0.0,
    val userReview: String = "",
    @get:Exclude val deliveryOtp: String = ""
)

data class OrderItem(
    val menuItemId: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val quantity: Int = 1,
    val customizationsSummary: String = "",
    val isVeg: Boolean = true
)

data class Coupon(
    val code: String,
    val description: String,
    val discountPercent: Int,
    val maxDiscount: Double,
    val minOrderAmount: Double
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val orderId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "CUSTOMER", // CUSTOMER, DELIVERY_PARTNER, SUPPORT
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class Review(
    val id: String = UUID.randomUUID().toString(),
    val restaurantId: String = "",
    val userName: String = "",
    val rating: Double = 5.0,
    val comment: String = "",
    val dateString: String = "Just now"
)

data class WalletTransaction(
    val id: String = UUID.randomUUID().toString(),
    val type: String = "CREDIT", // CREDIT, DEBIT
    val title: String = "Cashback Received",
    val amount: Double = 50.0,
    val dateString: String = "Today",
    val orderId: String? = null
)
