package com.example.foodhub.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class SecurityNotification(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val message: String,
    val otpCode: String? = null,
    val timestamp: String = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date()),
    val isUnread: Boolean = true
)

@Immutable
data class AuthSession(
    val sessionId: String = "SES-" + (System.currentTimeMillis() % 10000),
    val portal: String = "ADMIN_PORTAL", // ADMIN_PORTAL, RESTAURANT_PORTAL, DELIVERY_PORTAL, CUSTOMER_PORTAL
    val userIdentifier: String = "admin@foodhub.com",
    val role: String = "SUPER_ADMIN",
    val ipAddress: String = "103.21.142.10",
    val deviceName: String = "Android Workstation (Encrypted)",
    val loginTime: String = "Just now",
    val is2FaVerified: Boolean = true
)

@Immutable
data class AdminUser(
    val id: String = "",
    val name: String = "Admin User",
    val email: String = "admin@foodhub.com",
    val role: String = "SUPER_ADMIN", // SUPER_ADMIN, OPS_ADMIN, FINANCE_LEAD, SUPPORT_LEAD
    val avatarUrl: String = ""
)

@Immutable
data class Customer(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val status: String = "ACTIVE", // ACTIVE, BLOCKED
    val walletBalance: Double = 0.0,
    val kycStatus: String = "VERIFIED", // VERIFIED, PENDING, REJECTED
    val kycDocUrl: String = "",
    val totalOrders: Int = 0,
    val city: String = "Bangalore",
    val rating: Double = 4.8,
    val createdAt: String = "2026-01-15"
)

@Immutable
data class Restaurant(
    val id: String = "",
    val name: String = "",
    val cuisine: String = "Indian, North Indian",
    val rating: Double = 4.5,
    val address: String = "MG Road, Indiranagar",
    val city: String = "Bangalore",
    val zoneId: String = "BANGALORE_EAST",
    val status: String = "OPEN", // OPEN, CLOSED
    val approvalStatus: String = "PENDING", // APPROVED, PENDING, REJECTED
    val commissionRate: Double = 18.0, // Percentage
    val fssaiLicense: String = "FSSAI-12948291048",
    val phone: String = "+91 98765 43210",
    val imageUrl: String = "",
    val menuCount: Int = 24,
    val revenue: Double = 124500.0,
    val lat: Double = 12.9716,
    val lng: Double = 77.5946
)

@Immutable
data class MenuItem(
    val id: String = "",
    val restaurantId: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val category: String = "Main Course",
    val isVeg: Boolean = true,
    val isAvailable: Boolean = true,
    val imageUrl: String = ""
)

@Immutable
data class DeliveryPartner(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val vehicleType: String = "BIKE", // BIKE, SCOOTER, EV
    val vehicleNumber: String = "KA 01 EB 4821",
    val status: String = "ONLINE", // ONLINE, OFFLINE, ON_DELIVERY
    val approvalStatus: String = "PENDING", // APPROVED, PENDING, REJECTED
    val kycStatus: String = "VERIFIED", // VERIFIED, PENDING
    val rating: Double = 4.9,
    val currentLat: Double = 12.9750,
    val currentLng: Double = 77.5990,
    val walletBalance: Double = 850.0,
    val todayEarnings: Double = 1420.0,
    val totalDeliveries: Int = 342,
    val city: String = "Bangalore"
)

@Immutable
data class OrderItem(
    val name: String = "",
    val quantity: Int = 1,
    val price: Double = 0.0,
    val isVeg: Boolean = true
)

@Immutable
data class Order(
    val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val deliveryPartnerId: String = "",
    val deliveryPartnerName: String = "",
    val deliveryPartnerPhone: String = "",
    val status: String = "PLACED", // PLACED, ACCEPTED, PREPARING, READY, OUT_FOR_DELIVERY, DELIVERED, CANCELLED
    val items: List<OrderItem> = emptyList(),
    val subtotal: Double = 0.0,
    val tax: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val platformFee: Double = 7.0,
    val discount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentStatus: String = "PAID", // PAID, REFUNDED, PENDING
    val paymentMethod: String = "UPI", // UPI, CARD, COD, WALLET
    val deliveryAddress: String = "12th Main, HSR Layout, Sector 1, Bangalore",
    val customerLat: Double = 12.9121,
    val customerLng: Double = 77.6445,
    val restaurantLat: Double = 12.9250,
    val restaurantLng: Double = 77.6321,
    val driverLat: Double = 12.9180,
    val driverLng: Double = 77.6380,
    val createdAt: String = "Just now",
    val timestamp: Long = System.currentTimeMillis()
)

@Immutable
data class Coupon(
    val id: String = "",
    val code: String = "",
    val discountPercent: Double = 20.0,
    val maxDiscount: Double = 100.0,
    val minOrderValue: Double = 299.0,
    val validUntil: String = "2026-12-31",
    val isActive: Boolean = true,
    val usageCount: Int = 1420
)

@Immutable
data class Category(
    val id: String = "",
    val name: String = "",
    val iconName: String = "fastfood",
    val itemCount: Int = 0,
    val isActive: Boolean = true
)

@Immutable
data class CityZone(
    val id: String = "",
    val cityName: String = "Bangalore",
    val zoneName: String = "Indiranagar & HSR",
    val activeRestaurantsCount: Int = 450,
    val activePartnersCount: Int = 320,
    val isActive: Boolean = true
)

@Immutable
data class SupportTicket(
    val id: String = "",
    val ticketNo: String = "TCK-8921",
    val userRole: String = "CUSTOMER", // CUSTOMER, RESTAURANT, DELIVERY
    val userName: String = "Rohan Sharma",
    val userPhone: String = "+91 98123 45678",
    val issueSubject: String = "Order Delayed / Items Missing",
    val description: String = "Order #ORD-9821 arrived cold and missing extra dips.",
    val status: String = "OPEN", // OPEN, IN_PROGRESS, RESOLVED
    val priority: String = "HIGH", // HIGH, MEDIUM, LOW
    val createdAt: String = "10 mins ago",
    val adminNotes: String = ""
)

@Immutable
data class AppSettings(
    val platformFee: Double = 7.0,
    val baseDeliveryCharge: Double = 35.0,
    val defaultCommissionRate: Double = 18.0,
    val minWithdrawalAmount: Double = 500.0,
    val taxPercentage: Double = 5.0
)

@Immutable
data class AuditLog(
    val id: String = "",
    val adminEmail: String = "admin@foodhub.com",
    val action: String = "RESTAURANT_APPROVE",
    val target: String = "RST-402 (Truffles Bakery)",
    val timestamp: String = "10:42 AM",
    val ipAddress: String = "103.21.142.10"
)

@Immutable
data class SystemHealth(
    val cloudFunctionsLatencyMs: Int = 142,
    val firestoreReadsPerSec: Int = 8920,
    val activeConnections: Int = 14280,
    val uptimePercent: Double = 99.98,
    val status: String = "HEALTHY" // HEALTHY, WARNING
)
