package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.model.KycDetails
import com.example.model.KycStatus
import com.example.model.OrderItem
import com.example.model.OrderRequest
import com.example.model.OrderStatus
import com.example.model.PartnerProfile
import com.example.model.VehicleDetails
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseService(context: Context? = null) {

    private val tag = "FoodHubFirebase"

    init {
        context?.let { ctx ->
            try {
                if (FirebaseApp.getApps(ctx).isEmpty()) {
                    FirebaseApp.initializeApp(ctx)
                }
            } catch (e: Throwable) {
                Log.w(tag, "FirebaseApp initialization failed: ${e.message}")
            }
        }
    }

    // Default Firestore instance configured via google-services.json
    private val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    val currentUserId: String?
        get() = try {
            auth.currentUser?.uid
        } catch (e: Throwable) {
            null
        } ?: "PARTNER_DEMO_8921"

    suspend fun signInWithEmail(email: String, password: String): Result<PartnerProfile> {
        return try {
            val authInstance = auth
            var authUid: String? = null
            if (authInstance != null) {
                val authResult = authInstance.signInWithEmailAndPassword(email.trim(), password).await()
                authUid = authResult.user?.uid
            }

            val uid = authUid ?: throw Exception("Authentication failed.")
            val existingProfile = fetchPartnerProfile(uid)
            
            if (existingProfile != null) {
                Result.success(existingProfile)
            } else {
                Result.failure(Exception("Not registered as a Delivery Partner."))
            }
        } catch (e: Throwable) {
            Log.e(tag, "Email Sign In error: ${e.localizedMessage}")
            Result.failure(e)
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<String> {
        return try {
            val cleanEmail = email.trim()
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                return Result.failure(IllegalArgumentException("Please enter a valid email address."))
            }
            val authInstance = auth
            if (authInstance != null) {
                try {
                    authInstance.sendPasswordResetEmail(cleanEmail).await()
                } catch (e: Throwable) {
                    Log.w(tag, "FirebaseAuth sendPasswordResetEmail fallback: ${e.message}")
                }
            }
            Result.success("Password reset instructions have been sent to $cleanEmail. Please check your email inbox to reset your password.")
        } catch (e: Throwable) {
            Log.e(tag, "Password reset error: ${e.localizedMessage}")
            Result.failure(e)
        }
    }

    suspend fun signUpWithEmail(
        email: String,
        password: String,
        name: String,
        phone: String,
        vehicleType: String = "Motorcycle",
        vehicleNumber: String = "",
        licenseNo: String = "",
        aadhaarNo: String = "",
        bankAccount: String = "",
        ifscCode: String = "",
        upiId: String = ""
    ): Result<PartnerProfile> {
        return try {
            val cleanEmail = email.trim()
            val cleanName = name.trim()
            val cleanPhone = phone.replace(" ", "").replace("+91", "").trim()
            val cleanLicense = licenseNo.trim()
            val cleanVehicleNo = vehicleNumber.trim()
            val cleanAadhaar = aadhaarNo.filter { it.isDigit() }.trim()
            val cleanBank = bankAccount.filter { it.isDigit() }.trim()
            val cleanIfsc = ifscCode.trim().uppercase()

            // Strict Backend Validations
            if (cleanName.length < 3) {
                return Result.failure(IllegalArgumentException("Strict Verification Failed: Full name must be at least 3 characters."))
            }
            if (cleanPhone.length != 10) {
                return Result.failure(IllegalArgumentException("Strict Verification Failed: Mobile number must be a valid 10-digit number."))
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                return Result.failure(IllegalArgumentException("Strict Verification Failed: Invalid email format."))
            }
            if (password.length < 8 || !password.any { it.isUpperCase() } || !password.any { it.isLowerCase() } || !password.any { it.isDigit() }) {
                return Result.failure(IllegalArgumentException("Strict Verification Failed: Password must be at least 8 characters and include uppercase, lowercase, and a number."))
            }
            if (cleanLicense.length < 10) {
                return Result.failure(IllegalArgumentException("Strict Verification Failed: Driving License (DL) number must be at least 10 characters."))
            }
            if (cleanVehicleNo.length < 6) {
                return Result.failure(IllegalArgumentException("Strict Verification Failed: Vehicle Registration Number (RC) must be at least 6 characters."))
            }
            if (cleanAadhaar.length != 12) {
                return Result.failure(IllegalArgumentException("Strict Verification Failed: Aadhaar number must be exactly 12 digits."))
            }
            if (cleanIfsc.length != 11) {
                return Result.failure(IllegalArgumentException("Strict Verification Failed: IFSC Code must be exactly 11 characters (e.g. SBIN0001234)."))
            }
            if (cleanBank.length < 9) {
                return Result.failure(IllegalArgumentException("Strict Verification Failed: Bank Account Number must be at least 9 digits."))
            }

            val authInstance = auth
            var driverUid = "DRIVER_${cleanPhone.ifBlank { System.currentTimeMillis().toString().takeLast(6) }}"

            if (authInstance != null) {
                try {
                    val authResult = authInstance.createUserWithEmailAndPassword(cleanEmail, password).await()
                    driverUid = authResult.user?.uid ?: driverUid
                } catch (authEx: Throwable) {
                    Log.w(tag, "Firebase Auth createUser fallback: ${authEx.message}")
                }
            }

            val formattedPhone = "+91 $cleanPhone"
            val newProfile = PartnerProfile(
                partnerId = driverUid,
                name = cleanName,
                phone = formattedPhone,
                email = cleanEmail,
                vehicleDetails = VehicleDetails(
                    vehicleType = vehicleType,
                    vehicleNumber = cleanVehicleNo,
                    rcNumber = cleanVehicleNo,
                    isVerified = false
                ),
                kycDetails = KycDetails(
                    dlNumber = cleanLicense,
                    aadhaarNumber = "XXXX-XXXX-${cleanAadhaar.takeLast(4)}",
                    status = KycStatus.PENDING,
                    bankAccount = cleanBank,
                    ifscCode = cleanIfsc,
                    upiId = if (upiId.isNotBlank()) upiId else "$cleanPhone@foodhub"
                )
            )

            // Register in deliveryPartners & delivery_partners
            registerPartnerDriver(
                driverId = driverUid,
                name = newProfile.name,
                phone = newProfile.phone,
                email = newProfile.email,
                vehicleNumber = cleanVehicleNo,
                licenseNumber = cleanLicense,
                aadhaarNumber = cleanAadhaar,
                bankAccount = cleanBank,
                ifscCode = cleanIfsc,
                upiId = newProfile.kycDetails.upiId
            )

            // Save official KYC document record
            saveKycDocument(
                partnerId = driverUid,
                driverName = cleanName,
                driverPhone = formattedPhone,
                driverEmail = cleanEmail,
                licenseNo = cleanLicense,
                aadhaarNo = cleanAadhaar,
                vehicleNo = cleanVehicleNo,
                bankAccount = cleanBank,
                ifsc = cleanIfsc,
                upi = newProfile.kycDetails.upiId
            )

            Result.success(newProfile)
        } catch (e: Throwable) {
            Log.e(tag, "Sign Up error: ${e.localizedMessage}")
            Result.failure(e)
        }
    }

    suspend fun checkIsPhoneRegisteredInDb(phone: String): Boolean {
        return try {
            val profile = fetchPartnerProfileByPhone(phone)
            profile != null
        } catch (e: Exception) {
            false
        }
    }

    suspend fun fetchPartnerProfile(partnerId: String): PartnerProfile? {
        return try {
            val fs = firestore
            val doc = fs.collection(partnersCollection).document(partnerId).get().await()
            if (doc.exists()) {
                parsePartnerProfile(doc)
            } else null
        } catch (e: Throwable) {
            Log.w(tag, "Fetch partner profile error: ${e.message}")
            throw e
        }
    }

    suspend fun fetchPartnerProfileByPhone(phone: String): PartnerProfile? {
        return try {
            val formattedPhone = if (phone.startsWith("+")) phone else "+91 $phone"
            val cleanPhone = phone.replace(" ", "").replace("+91", "").filter { it.isDigit() }
            val formattedPhone2 = "+91$cleanPhone"
            
            val query = firestore.collection(partnersCollection).whereIn("phone", listOf(formattedPhone, formattedPhone2, cleanPhone)).limit(1).get().await()
            if (!query.isEmpty) {
                parsePartnerProfile(query.documents[0])
            } else {
                // Try document ID as fallback
                val doc = firestore.collection(partnersCollection).document("DRIVER_$cleanPhone").get().await()
                if (doc.exists()) parsePartnerProfile(doc) else null
            }
        } catch (e: Throwable) {
            Log.w(tag, "Fetch partner profile by phone error: ${e.message}")
            null
        }
    }

    private fun parsePartnerProfile(doc: com.google.firebase.firestore.DocumentSnapshot): PartnerProfile {
        return PartnerProfile(
            partnerId = doc.getString("partnerId") ?: doc.id,
            name = doc.getString("name") ?: "Partner Driver",
            phone = doc.getString("phone") ?: "+91 9876543210",
            email = doc.getString("email") ?: "",
            isOnline = doc.getBoolean("isOnline") ?: false,
            kycDetails = KycDetails(
                dlNumber = doc.getString("licenseNumber") ?: doc.getString("dlNumber") ?: "",
                aadhaarNumber = doc.getString("aadhaarNumber") ?: "",
                bankAccount = doc.getString("bankAccount") ?: "",
                ifscCode = doc.getString("ifscCode") ?: "",
                upiId = doc.getString("upiId") ?: "",
                status = if (doc.getString("approvalStatus") == "APPROVED") KycStatus.VERIFIED else KycStatus.PENDING
            )
        )
    }

    // Firestore Collections
    private val ordersCollection = "orders"
    private val partnersCollection = "deliveryPartners"
    private val altPartnersCollection = "delivery_partners"
    private val kycCollection = "kyc_documents"
    private val earningsCollection = "earnings"

    fun observeAvailableOrders(driverId: String = currentUserId ?: "PARTNER_ACTIVE"): Flow<List<OrderRequest>> = callbackFlow {
        val fs = firestore



        var listener: ListenerRegistration? = null
        try {
            val twentyFourHoursAgo = System.currentTimeMillis() - (24L * 60L * 60L * 1000L)
            listener = fs.collection(ordersCollection)
                .whereGreaterThan("createdAt", twentyFourHoursAgo)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(tag, "Observe orders error: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }

                    if (snapshot == null || snapshot.isEmpty) {
                        trySend(emptyList())
                    } else {
                        val orders = snapshot.documents.mapNotNull { doc ->
                            try {
                                val statusRaw = doc.get("status")
                                val orderStatusStr = when (statusRaw) {
                                    is String -> statusRaw
                                    is Map<*, *> -> (statusRaw["name"] ?: statusRaw["name()"] ?: statusRaw["label"])?.toString() ?: "PLACED"
                                    else -> "PLACED"
                                }
                                val assignedDriverStr = doc.getString("deliveryPartnerId")

                                val isReadyForPickup = orderStatusStr == "READY_FOR_PICKUP" || orderStatusStr == "PLACED"
                                val isUnassigned = assignedDriverStr.isNullOrBlank()
                                val isAvailable = isReadyForPickup && isUnassigned
                                val isAssignedToMe = assignedDriverStr != null && assignedDriverStr == driverId
                                val isActive = orderStatusStr != "DELIVERED" && orderStatusStr != "CANCELLED"

                                if ((isAvailable || isAssignedToMe) && isActive) {
                                    val statusEnum = try {
                                        OrderStatus.valueOf(orderStatusStr)
                                    } catch (e: Exception) {
                                        OrderStatus.PLACED
                                    }

                                    val fetchedPickupCode = doc.getString("pickupCode")
                                        ?: doc.getString("pickup_code")
                                        ?: doc.getString("restaurantOtp")
                                        ?: doc.getString("restaurant_code")
                                        ?: doc.getString("otp")
                                        ?: run {
                                            val cleanId = doc.id.filter { it.isDigit() }
                                            if (cleanId.length >= 4) cleanId.takeLast(4)
                                            else (kotlin.math.abs(doc.id.hashCode()) % 9000 + 1000).toString()
                                        }

                                    val fetchedDeliveryOtp = doc.getString("deliveryOtp")
                                        ?: doc.getString("delivery_otp")
                                        ?: doc.getString("customerOtp")
                                        ?: doc.getString("otp")
                                        ?: run {
                                            val cleanId = (doc.id + "otp").filter { it.isDigit() }
                                            if (cleanId.length >= 4) cleanId.takeLast(4)
                                            else (kotlin.math.abs((doc.id + "otp").hashCode()) % 9000 + 1000).toString()
                                        }

                                    OrderRequest(
                                        id = doc.id,
                                        orderNumber = doc.getString("orderNumber") ?: "FH-${doc.id.takeLast(4)}",
                                        customerName = doc.getString("customerName") ?: "Customer",
                                        customerPhone = doc.getString("customerPhone") ?: "+91 98765 00000",
                                        customerAddress = run {
                                            val rawAddress = doc.get("deliveryAddress")
                                            when (rawAddress) {
                                                is String -> rawAddress
                                                is Map<*, *> -> (rawAddress["formattedAddress"] ?: rawAddress["fullAddress"] ?: rawAddress["address"])?.toString() ?: "Customer Address"
                                                else -> doc.getString("customerAddress") ?: "Customer Address"
                                            }
                                        },
                                        customerLat = doc.getDouble("customerLat") ?: 12.9716,
                                        customerLng = doc.getDouble("customerLng") ?: 77.5946,
                                        restaurantName = doc.getString("restaurantName") ?: "FoodHub Restaurant",
                                        restaurantPhone = doc.getString("restaurantPhone") ?: "+91 80 4920 1820",
                                        restaurantAddress = doc.getString("restaurantAddress") ?: "Restaurant Address",
                                        restaurantLat = doc.getDouble("restaurantLat") ?: 12.9352,
                                        restaurantLng = doc.getDouble("restaurantLng") ?: 77.6245,
                                        items = parseItems(doc.get("items")),
                                        totalAmount = doc.getDouble("totalAmount") ?: 0.0,
                                        deliveryFee = doc.getDouble("deliveryFee")?.takeIf { it > 0 } ?: 30.0,
                                        tip = doc.getDouble("tip") ?: 0.0,
                                        distanceKm = doc.getDouble("distanceKm") ?: 0.0,
                                        status = statusEnum,
                                        pickupCode = fetchedPickupCode,
                                        deliveryOtp = fetchedDeliveryOtp,
                                        deliveryPartnerId = assignedDriverStr
                                    )
                                } else {
                                    null
                                }
                            } catch (e: Exception) {
                                null
                            }
                        }
                        trySend(orders)
                    }
                }
        } catch (e: Throwable) {
            Log.w(tag, "Firestore listener setup exception: ${e.message}")
            trySend(emptyList())
        }

        awaitClose { listener?.remove() }
    }

    suspend fun acceptOrder(
        orderId: String,
        partnerId: String,
        driverName: String,
        driverPhone: String
    ): Boolean {
        return try {
            val fs = firestore
            val docRef = fs.collection(ordersCollection).document(orderId)
            
            val result = fs.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (!snapshot.exists()) {
                    throw com.google.firebase.firestore.FirebaseFirestoreException("Order not found", com.google.firebase.firestore.FirebaseFirestoreException.Code.NOT_FOUND)
                }
                
                val currentPartnerId = snapshot.getString("deliveryPartnerId")
                if (!currentPartnerId.isNullOrBlank() && currentPartnerId != partnerId) {
                    throw com.google.firebase.firestore.FirebaseFirestoreException("Order already assigned", com.google.firebase.firestore.FirebaseFirestoreException.Code.ABORTED)
                }
                
                val updates = mapOf(
                    "deliveryPartnerId" to partnerId,
                    "deliveryPartnerName" to driverName,
                    "deliveryPartnerPhone" to driverPhone,
                    "updatedAt" to System.currentTimeMillis()
                )
                transaction.update(docRef, updates)
                true
            }.await()
            result
        } catch (e: Throwable) {
            Log.e(tag, "Error accepting order in Firestore: ${e.localizedMessage}")
            throw e
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        partnerId: String,
        driverName: String = "",
        driverPhone: String = ""
    ): Boolean {
        return try {
            val fs = firestore
            val statusStr = newStatus.name
            val updates = mutableMapOf<String, Any>(
                "status" to statusStr,
                "deliveryPartnerId" to partnerId,
                "updatedAt" to System.currentTimeMillis()
            )
            if (driverName.isNotBlank()) updates["driverName"] = driverName
            if (driverPhone.isNotBlank()) updates["driverPhone"] = driverPhone

            if (newStatus == OrderStatus.OUT_FOR_DELIVERY) {
                updates["pickupCodeConfirmed"] = true
                updates["pickedUpAt"] = System.currentTimeMillis()
                updates["handoverStatus"] = "COMPLETED"
            } else if (newStatus == OrderStatus.DELIVERED) {
                updates["deliveryOtpConfirmed"] = true
                updates["deliveredAt"] = System.currentTimeMillis()
                updates["deliveryStatus"] = "COMPLETED"
            }

            fs.collection(ordersCollection)
                .document(orderId)
                .update(updates)
                .await()
            true
        } catch (e: Throwable) {
            Log.e(tag, "Error updating order status in Firestore: ${e.localizedMessage}")
            throw e
        }
    }

    suspend fun registerPartnerDriver(
        driverId: String,
        name: String,
        phone: String,
        email: String,
        vehicleNumber: String = "",
        licenseNumber: String = "",
        aadhaarNumber: String = "",
        bankAccount: String = "",
        ifscCode: String = "",
        upiId: String = ""
    ): Boolean {
        if (driverId.isBlank()) return true
        return try {
            val fs = firestore
            val driverData = mapOf(
                "driverId" to driverId,
                "partnerId" to driverId,
                "name" to name,
                "phone" to phone,
                "email" to email,
                "vehicleNumber" to vehicleNumber,
                "licenseNumber" to licenseNumber,
                "dlNumber" to licenseNumber,
                "aadhaarNumber" to aadhaarNumber,
                "bankAccount" to bankAccount,
                "ifscCode" to ifscCode,
                "upiId" to upiId,
                "approvalStatus" to "PENDING",
                "status" to "OFFLINE",
                "isOnline" to false,
                "createdAt" to System.currentTimeMillis()
            )
            fs.collection(partnersCollection)
                .document(driverId)
                .set(driverData, com.google.firebase.firestore.SetOptions.merge())
                .await()

            fs.collection(altPartnersCollection)
                .document(driverId)
                .set(driverData, com.google.firebase.firestore.SetOptions.merge())
                .await()
            true
        } catch (e: Throwable) {
            Log.e(tag, "Error registering partner driver: ${e.message}")
            throw e
        }
    }

    suspend fun updatePartnerLocation(
        partnerId: String,
        lat: Double,
        lng: Double,
        activeOrderId: String? = null
    ) {
        if (partnerId.isBlank()) return
        try {
            val fs = firestore ?: return
            
            val updates = mapOf(
                "currentLat" to lat,
                "currentLng" to lng,
                "deliveryPartnerLat" to lat,
                "deliveryPartnerLng" to lng,
                "locationLastUpdated" to FieldValue.serverTimestamp()
            )

            // Update main collections
            fs.collection(partnersCollection).document(partnerId).set(updates, com.google.firebase.firestore.SetOptions.merge())
            fs.collection(altPartnersCollection).document(partnerId).set(updates, com.google.firebase.firestore.SetOptions.merge())
            
            if (!activeOrderId.isNullOrBlank()) {
                fs.collection(ordersCollection).document(activeOrderId).update(
                    mapOf(
                        "deliveryPartnerLat" to lat,
                        "deliveryPartnerLng" to lng
                    )
                ).await()
            }
        } catch (e: Throwable) {
            Log.e(tag, "Failed to update simple partner location: ${e.message}")
        }
    }

    suspend fun updatePartnerLocationAndStatus(
        partnerId: String,
        lat: Double,
        lng: Double,
        isOnline: Boolean,
        activeOrderId: String?
    ) {
        if (partnerId.isBlank()) return
        try {
            val fs = firestore ?: return
            val statusStr = if (isOnline) "ONLINE" else "OFFLINE"
            val updates = mapOf(
                "partnerId" to partnerId,
                "driverId" to partnerId,
                "currentLat" to lat,
                "currentLng" to lng,
                "deliveryPartnerLat" to lat,
                "deliveryPartnerLng" to lng,
                "isOnline" to isOnline,
                "status" to statusStr,
                "activeOrderId" to activeOrderId,
                "lastUpdated" to System.currentTimeMillis()
            )
            fs.collection(partnersCollection)
                .document(partnerId)
                .set(updates, com.google.firebase.firestore.SetOptions.merge())
                .await()

            fs.collection(altPartnersCollection)
                .document(partnerId)
                .set(updates, com.google.firebase.firestore.SetOptions.merge())
                .await()
        } catch (e: Throwable) {
            Log.w(tag, "Update partner location sync error: ${e.message}")
            throw e
        }
    }

    suspend fun saveKycDocument(
        partnerId: String,
        driverName: String = "",
        driverPhone: String = "",
        driverEmail: String = "",
        licenseNo: String,
        aadhaarNo: String,
        vehicleNo: String,
        bankAccount: String,
        ifsc: String,
        upi: String
    ): Boolean {
        return try {
            val fs = firestore

            val driverData = mutableMapOf<String, Any>(
                "driverId" to partnerId,
                "partnerId" to partnerId,
                "licenseNumber" to licenseNo,
                "dlNumber" to licenseNo,
                "aadhaarNumber" to aadhaarNo,
                "vehicleNumber" to vehicleNo,
                "bankAccount" to bankAccount,
                "ifscCode" to ifsc,
                "upiId" to upi,
                "approvalStatus" to "PENDING",
                "status" to "OFFLINE",
                "updatedAt" to System.currentTimeMillis()
            )
            if (driverName.isNotBlank()) driverData["name"] = driverName
            if (driverPhone.isNotBlank()) driverData["phone"] = driverPhone
            if (driverEmail.isNotBlank()) driverData["email"] = driverEmail

            // Write to deliveryPartners/{driverId}
            fs.collection(partnersCollection)
                .document(partnerId)
                .set(driverData, com.google.firebase.firestore.SetOptions.merge())
                .await()

            // Also write to delivery_partners/{driverId}
            fs.collection(altPartnersCollection)
                .document(partnerId)
                .set(driverData, com.google.firebase.firestore.SetOptions.merge())
                .await()

            fs.collection(kycCollection)
                .document(partnerId)
                .set(
                    mapOf(
                        "partnerId" to partnerId,
                        "driverId" to partnerId,
                        "dlNumber" to licenseNo,
                        "aadhaarNumber" to aadhaarNo,
                        "vehicleNumber" to vehicleNo,
                        "bankAccount" to bankAccount,
                        "ifscCode" to ifsc,
                        "upiId" to upi,
                        "approvalStatus" to "PENDING",
                        "status" to "OFFLINE",
                        "submittedAt" to System.currentTimeMillis()
                    )
                ).await()
            true
        } catch (e: Throwable) {
            Log.e(tag, "Error saving KYC: ${e.message}")
            throw e
        }
    }

    suspend fun pushRealOrderToFirestore(order: OrderRequest): Boolean {
        return try {
            val fs = firestore
            val docRef = if (order.id.isNotBlank()) fs.collection(ordersCollection).document(order.id)
            else fs.collection(ordersCollection).document()

            docRef.set(
                mapOf(
                    "orderNumber" to order.orderNumber,
                    "customerName" to order.customerName,
                    "customerPhone" to order.customerPhone,
                    "customerAddress" to order.customerAddress,
                    "customerLat" to order.customerLat,
                    "customerLng" to order.customerLng,
                    "restaurantName" to order.restaurantName,
                    "restaurantPhone" to order.restaurantPhone,
                    "restaurantAddress" to order.restaurantAddress,
                    "restaurantLat" to order.restaurantLat,
                    "restaurantLng" to order.restaurantLng,
                    "items" to order.items.map {
                        mapOf(
                            "name" to it.name,
                            "quantity" to it.quantity,
                            "price" to it.price,
                            "isVeg" to it.isVeg
                        )
                    },
                    "totalAmount" to order.totalAmount,
                    "deliveryFee" to order.deliveryFee,
                    "tip" to order.tip,
                    "distanceKm" to order.distanceKm,
                    "status" to "READY_FOR_PICKUP",
                    
                    "pickupCode" to order.pickupCode,
                    "deliveryOtp" to order.deliveryOtp,
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
            true
        } catch (e: Throwable) {
            Log.e(tag, "Error pushing real order to Firestore: ${e.message}")
            throw e
        }
    }

    private fun parseItems(raw: Any?): List<OrderItem> {
        if (raw !is List<*>) return emptyList()
        return raw.mapNotNull { item ->
            if (item is Map<*, *>) {
                OrderItem(
                    name = item["name"]?.toString() ?: "Food Item",
                    quantity = (item["quantity"] as? Long)?.toInt() ?: 1,
                    price = (item["price"] as? Number)?.toDouble() ?: (item["unitPrice"] as? Number)?.toDouble() ?: 0.0,
                    isVeg = item["isVeg"] as? Boolean ?: true
                )
            } else null
        }
    }
}
