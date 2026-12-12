package com.example.model

enum class OrderStatus {
    PLACED,
    PREPARING,
    READY_FOR_PICKUP,
    ACCEPTED,
    AT_RESTAURANT,
    PICKED_UP,
    ON_THE_WAY,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED;

    companion object {
        fun fromString(value: String?): OrderStatus {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: PLACED
        }
    }
}

enum class KycStatus {
    NOT_SUBMITTED,
    PENDING,
    VERIFIED,
    REJECTED
}

data class OrderItem(
    val name: String = "",
    val quantity: Int = 1,
    val price: Double = 0.0,
    val isVeg: Boolean = true
)

data class OrderRequest(
    val id: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val customerLat: Double = 12.9716,
    val customerLng: Double = 77.5946,
    val restaurantName: String = "",
    val restaurantPhone: String = "",
    val restaurantAddress: String = "",
    val restaurantLat: Double = 12.9352,
    val restaurantLng: Double = 77.6245,
    val items: List<OrderItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val deliveryFee: Double = 45.0,
    val tip: Double = 20.0,
    val distanceKm: Double = 3.2,
    val status: OrderStatus = OrderStatus.PLACED,
    val pickupCode: String = "4821",
    val deliveryOtp: String = "8932",
    val deliveryPartnerId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class VehicleDetails(
    val vehicleType: String = "Electric Scooter", // Bike, Scooter, EV, Cycle
    val vehicleNumber: String = "KA-01-EQ-9842",
    val rcNumber: String = "RC98420111",
    val isVerified: Boolean = true
)

data class KycDetails(
    val dlNumber: String = "DL-142021009841",
    val aadhaarNumber: String = "XXXX-XXXX-9821",
    val status: KycStatus = KycStatus.VERIFIED,
    val bankAccount: String = "91823719284",
    val ifscCode: String = "HDFC0001892",
    val upiId: String = "partner.foodhub@upi"
)

data class PartnerProfile(
    val partnerId: String = "PARTNER_ACTIVE",
    val name: String = "Delivery Partner",
    val phone: String = "+91 98765 43210",
    val email: String = "partner@foodhub.com",
    val rating: Double = 5.0,
    val totalDeliveries: Int = 0,
    val isOnline: Boolean = true,
    val currentLat: Double = 12.9500,
    val currentLng: Double = 77.6100,
    val currentLocationAddress: String = "Detecting GPS location...",
    val activeOrderId: String? = null,
    val walletBalance: Double = 0.0,
    val todayEarnings: Double = 0.0,
    val todayTrips: Int = 0,
    val weeklyEarnings: Double = 0.0,
    val vehicleDetails: VehicleDetails = VehicleDetails(),
    val kycDetails: KycDetails = KycDetails()
)

data class EarningRecord(
    val id: String = "",
    val orderId: String = "",
    val dateStr: String = "",
    val timeStr: String = "",
    val baseFee: Double = 0.0,
    val distanceBonus: Double = 0.0,
    val peakIncentive: Double = 0.0,
    val tip: Double = 0.0,
    val total: Double = 0.0
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val tripsCount: Int,
    val rating: Double,
    val earnings: Double,
    val isCurrentUser: Boolean = false
)

enum class BatteryTrackingMode {
    PERFORMANCE,        // 5s update interval (Active delivery & moving)
    STATIONARY_SAVER,   // 15s update interval (Rider stopped / stationary)
    LOW_BATTERY_SAVER,  // 30s update interval (Battery < 20%)
    CRITICAL_SAVER      // 45s update interval (Battery < 20% & Stationary)
}

data class GpsBatteryModeState(
    val mode: BatteryTrackingMode = BatteryTrackingMode.PERFORMANCE,
    val updateIntervalMs: Long = 5000L,
    val batteryPercent: Int = 85,
    val isCharging: Boolean = false,
    val isLowBattery: Boolean = false,
    val isStationary: Boolean = false,
    val isManualSaverEnabled: Boolean = false,
    val speedKmh: Float = 0f,
    val modeLabel: String = "Performance (5s GPS)",
    val savedBatteryEnergyEstimatePct: Int = 0
)
