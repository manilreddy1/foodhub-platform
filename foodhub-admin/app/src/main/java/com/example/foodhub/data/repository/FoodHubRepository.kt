package com.example.foodhub.data.repository

import android.util.Log
import com.example.foodhub.data.model.*
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FoodHubRepository {

    val firestoreInstances: List<FirebaseFirestore>
        get() = listOf(FirebaseFirestore.getInstance())

    private val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    val firebaseAuth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    suspend fun firebaseSignIn(email: String, pass: String): Result<Pair<String, String>> {
        val auth = firebaseAuth
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, pass).await()
            val user = authResult.user
            if (user != null) {
                Result.success(Pair(user.uid, user.email ?: email))
            } else {
                Result.failure(Exception("Authentication failed: User profile null"))
            }
        } catch (e: Throwable) {
            Result.failure(Exception(e.message ?: "Firebase Sign In Failed", e))
        }
    }

    suspend fun firebaseSignUp(email: String, pass: String, fullName: String, role: String, portal: String): Result<Pair<String, String>> {
        val auth = firebaseAuth
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, pass).await()
            val user = authResult.user
            if (user != null) {
                // Update display name
                val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                    .setDisplayName(fullName)
                    .build()
                user.updateProfile(profileUpdates).await()

                // Store user record safely without client-controlled admin privilege escalation
                firestore.collection("users").document(user.uid).set(
                    mapOf(
                        "uid" to user.uid,
                        "email" to email,
                        "fullName" to fullName,
                        "role" to "CUSTOMER",
                        "requestedRole" to role,
                        "requestedPortal" to portal,
                        "isAdmin" to false,
                        "createdAt" to SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                    )
                ).await()

                Result.success(Pair(user.uid, user.email ?: email))
            } else {
                Result.failure(Exception("Account registration failed"))
            }
        } catch (e: Throwable) {
            Result.failure(Exception(e.message ?: "Firebase Sign Up Failed", e))
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val auth = firebaseAuth
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Throwable) {
            Result.failure(Exception(e.message ?: "Password reset failed", e))
        }
    }

    suspend fun verifyAdminAccess(): Boolean {
        val user = firebaseAuth.currentUser ?: return false
        return try {
            val tokenResult = user.getIdToken(false).await()
            val claims = tokenResult.claims
            if (claims["admin"] == true || claims["role"] == "SUPER_ADMIN") {
                return true
            }
            val userDoc = firestore.collection("users").document(user.uid).get().await()
            userDoc.getBoolean("isAdmin") == true
        } catch (e: Throwable) {
            Log.w("FoodHubRepository", "verifyAdminAccess check failed: ${e.message}")
            false
        }
    }

    fun signOutFirebase() {
        try {
            firebaseAuth.signOut()
        } catch (e: Exception) {
            Log.w("FoodHubRepository", "Sign out error: ${e.message}")
        }
    }

    private val repoJob = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + repoJob)
    private val listenerRegistrations = mutableListOf<ListenerRegistration>()

    fun cleanup() {
        listenerRegistrations.forEach { it.remove() }
        listenerRegistrations.clear()
        gpsSimulationJob?.cancel()
        repoJob.cancel()
    }

    private val remoteRestaurantsMap = java.util.concurrent.ConcurrentHashMap<String, Restaurant>()
    private val remotePartnersMap = java.util.concurrent.ConcurrentHashMap<String, DeliveryPartner>()

    // StateFlows for real-time app sync
    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _restaurants = MutableStateFlow<List<Restaurant>>(emptyList())
    val restaurants: StateFlow<List<Restaurant>> = _restaurants.asStateFlow()

    private val _customers = MutableStateFlow<List<Customer>>(emptyList())
    val customers: StateFlow<List<Customer>> = _customers.asStateFlow()

    private val _deliveryPartners = MutableStateFlow<List<DeliveryPartner>>(emptyList())
    val deliveryPartners: StateFlow<List<DeliveryPartner>> = _deliveryPartners.asStateFlow()

    private val _coupons = MutableStateFlow<List<Coupon>>(emptyList())
    val coupons: StateFlow<List<Coupon>> = _coupons.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _cityZones = MutableStateFlow<List<CityZone>>(emptyList())
    val cityZones: StateFlow<List<CityZone>> = _cityZones.asStateFlow()

    private val _supportTickets = MutableStateFlow<List<SupportTicket>>(emptyList())
    val supportTickets: StateFlow<List<SupportTicket>> = _supportTickets.asStateFlow()

    private val _appSettings = MutableStateFlow(AppSettings())
    val appSettings: StateFlow<AppSettings> = _appSettings.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLog>>(emptyList())
    val auditLogs: StateFlow<List<AuditLog>> = _auditLogs.asStateFlow()

    private val _systemHealth = MutableStateFlow(SystemHealth())
    val systemHealth: StateFlow<SystemHealth> = _systemHealth.asStateFlow()

    private val _isLiveGpsSimulating = MutableStateFlow(false)
    val isLiveGpsSimulating: StateFlow<Boolean> = _isLiveGpsSimulating.asStateFlow()

    private var gpsSimulationJob: Job? = null

    init {
                setupFirestoreListeners()
    }

    private fun setupFirestoreListeners() {
        if (firestoreInstances.isEmpty()) {
            Log.w("FoodHubRepository", "No Firestore instance available. Using local state.")
            return
        }

        // Listen to Orders across instances
        firestoreInstances.forEach { db ->
            val reg = db.collection("orders").addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        parseOrderDoc(doc)
                    }.sortedByDescending { it.timestamp }
                    _orders.value = list
                }
            }
            listenerRegistrations.add(reg)
        }

        // Listen to Restaurants across all databases and collections
        val restaurantCols = listOf(
            "restaurants", "restaurant_applications", "vendors", "partner_requests",
            "restaurant_requests", "vendor_requests", "partners", "onboarding",
            "registrations", "restaurants_pending", "pending_restaurants"
        )
        firestoreInstances.forEach { db ->
            restaurantCols.forEach { col ->
                db.collection(col).addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("FoodHubRepository", "Firestore snapshot error for collection '$col': ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot != null && !snapshot.isEmpty) {
                        for (doc in snapshot.documents) {
                            try {
                                val docId = doc.getString("restaurantId")
                                    ?: doc.getString("id")
                                    ?: doc.id

                                val isApprovedBool = doc.getBoolean("approved")
                                    ?: doc.getBoolean("isApproved")
                                    ?: doc.getBoolean("is_approved")
                                val docStatus = doc.getString("status")
                                val rawApprovalStr = doc.getString("approvalStatus")
                                    ?: doc.getString("approval_status")
                                    ?: doc.getString("adminApprovalStatus")
                                    ?: doc.getString("verificationStatus")
                                    ?: doc.getString("kycStatus")
                                    ?: doc.getString("stage")

                                val approvalStatusFinal = when {
                                    rawApprovalStr?.equals("APPROVED", ignoreCase = true) == true -> "APPROVED"
                                    rawApprovalStr?.equals("REJECTED", ignoreCase = true) == true -> "REJECTED"
                                    rawApprovalStr?.equals("PENDING", ignoreCase = true) == true -> "PENDING"
                                    rawApprovalStr?.contains("AWAITING", ignoreCase = true) == true -> "PENDING"
                                    rawApprovalStr?.equals("SUBMITTED", ignoreCase = true) == true -> "PENDING"
                                    isApprovedBool == true -> "APPROVED"
                                    isApprovedBool == false -> "PENDING"
                                    docStatus?.equals("APPROVED", ignoreCase = true) == true -> "APPROVED"
                                    else -> "PENDING"
                                }

                                val name = doc.getString("name")
                                    ?: doc.getString("restaurantName")
                                    ?: doc.getString("restaurant_name")
                                    ?: doc.getString("title")
                                    ?: "New Restaurant"

                                val cuisine = doc.getString("cuisine")
                                    ?: doc.getString("cuisines")
                                    ?: "Indian, Fast Food"

                                val address = doc.getString("address")
                                    ?: doc.getString("location")
                                    ?: "Bangalore"

                                val city = doc.getString("city") ?: "Bangalore"

                                val phone = doc.getString("phone")
                                    ?: doc.getString("ownerPhone")
                                    ?: "+91 98765 43210"

                                val fssai = doc.getString("fssaiLicense")
                                    ?: doc.getString("fssai")
                                    ?: "11223344556677"

                                val restObj = try { doc.toObject(Restaurant::class.java) } catch (e: Exception) {
                                    Log.w("FoodHubRepository", "Direct doc.toObject failed for ${doc.id}: ${e.message}")
                                    null
                                }

                                val item = if (restObj != null) {
                                    restObj.copy(
                                        id = docId,
                                        name = if (restObj.name.isBlank()) name else restObj.name,
                                        cuisine = if (restObj.cuisine.isBlank()) cuisine else restObj.cuisine,
                                        address = if (restObj.address.isBlank()) address else restObj.address,
                                        city = if (restObj.city.isBlank()) city else restObj.city,
                                        phone = if (restObj.phone.isBlank()) phone else restObj.phone,
                                        fssaiLicense = if (restObj.fssaiLicense.isBlank()) fssai else restObj.fssaiLicense,
                                        approvalStatus = approvalStatusFinal
                                    )
                                } else {
                                    Restaurant(
                                        id = docId,
                                        name = name,
                                        cuisine = cuisine,
                                        address = address,
                                        city = city,
                                        phone = phone,
                                        fssaiLicense = fssai,
                                        status = docStatus ?: "CLOSED",
                                        approvalStatus = approvalStatusFinal
                                    )
                                }
                                remoteRestaurantsMap["${col}_${doc.id}"] = item
                            } catch (e: Exception) {
                                Log.e("FoodHubRepository", "Error processing restaurant doc ${doc.id}: ${e.message}")
                            }
                        }
                        updateMergedRestaurants()
                    }
                }
            }
        }

        // Listen to Delivery Partners across databases and collections
        val partnerCols = listOf(
            "delivery_partners", "delivery_partner_applications", "driver_applications",
            "drivers", "delivery_requests", "riders", "fleet", "partner_applications"
        )
        firestoreInstances.forEach { db ->
            partnerCols.forEach { col ->
                db.collection(col).addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("FoodHubRepository", "Firestore snapshot error for collection '$col': ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot != null && !snapshot.isEmpty) {
                        for (doc in snapshot.documents) {
                            try {
                                val docId = doc.getString("partnerId")
                                    ?: doc.getString("driverId")
                                    ?: doc.getString("id")
                                    ?: doc.id

                                val rawApprovalStr = doc.getString("approvalStatus")
                                    ?: doc.getString("approval_status")
                                    ?: doc.getString("kycStatus")

                                val approvalStatusFinal = when {
                                    rawApprovalStr?.equals("APPROVED", ignoreCase = true) == true -> "APPROVED"
                                    rawApprovalStr?.equals("REJECTED", ignoreCase = true) == true -> "REJECTED"
                                    else -> "PENDING"
                                }

                                val name = doc.getString("name") ?: doc.getString("driverName") ?: "Delivery Partner"
                                val phone = doc.getString("phone") ?: "+91 98765 43210"
                                val vehicleType = doc.getString("vehicleType") ?: "BIKE"
                                val vehicleNumber = doc.getString("vehicleNumber") ?: "KA 01 EB 1234"

                                val partnerObj = try { doc.toObject(DeliveryPartner::class.java) } catch (e: Exception) {
                                    Log.w("FoodHubRepository", "Direct delivery partner doc.toObject failed for ${doc.id}: ${e.message}")
                                    null
                                }

                                val item = if (partnerObj != null) {
                                    partnerObj.copy(
                                        id = docId,
                                        name = if (partnerObj.name.isBlank()) name else partnerObj.name,
                                        phone = if (partnerObj.phone.isBlank()) phone else partnerObj.phone,
                                        vehicleType = if (partnerObj.vehicleType.isBlank()) vehicleType else partnerObj.vehicleType,
                                        vehicleNumber = if (partnerObj.vehicleNumber.isBlank()) vehicleNumber else partnerObj.vehicleNumber,
                                        approvalStatus = approvalStatusFinal
                                    )
                                } else {
                                    DeliveryPartner(
                                        id = docId,
                                        name = name,
                                        phone = phone,
                                        vehicleType = vehicleType,
                                        vehicleNumber = vehicleNumber,
                                        approvalStatus = approvalStatusFinal
                                    )
                                }
                                remotePartnersMap["${col}_${doc.id}"] = item
                            } catch (e: Exception) {
                                Log.e("FoodHubRepository", "Error processing delivery partner doc ${doc.id}: ${e.message}")
                            }
                        }
                        updateMergedPartners()
                    }
                }
            }
        }

        // Listen to Customers, Coupons, Categories, Support Tickets, App Settings
        firestoreInstances.forEach { db ->
            db.collection("customers").addSnapshotListener { snapshot, _ ->
                if (snapshot != null && !snapshot.isEmpty) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        try { doc.toObject(Customer::class.java)?.copy(id = doc.id) } catch (_: Exception) { null }
                    }
                    if (list.isNotEmpty()) _customers.value = list
                }
            }
            db.collection("coupons").addSnapshotListener { snapshot, _ ->
                if (snapshot != null && !snapshot.isEmpty) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        try { doc.toObject(Coupon::class.java)?.copy(id = doc.id) } catch (_: Exception) { null }
                    }
                    if (list.isNotEmpty()) _coupons.value = list
                }
            }
            db.collection("categories").addSnapshotListener { snapshot, _ ->
                if (snapshot != null && !snapshot.isEmpty) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        try { doc.toObject(Category::class.java)?.copy(id = doc.id) } catch (_: Exception) { null }
                    }
                    if (list.isNotEmpty()) _categories.value = list
                }
            }
            db.collection("cities_zones").addSnapshotListener { snapshot, _ ->
                if (snapshot != null && !snapshot.isEmpty) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        try { doc.toObject(CityZone::class.java)?.copy(id = doc.id) } catch (_: Exception) { null }
                    }
                    if (list.isNotEmpty()) _cityZones.value = list
                }
            }
            db.collection("support_tickets").addSnapshotListener { snapshot, _ ->
                if (snapshot != null && !snapshot.isEmpty) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        try { doc.toObject(SupportTicket::class.java)?.copy(id = doc.id) } catch (_: Exception) { null }
                    }
                    if (list.isNotEmpty()) _supportTickets.value = list
                }
            }
            db.collection("app_settings").document("config").addSnapshotListener { snapshot, _ ->
                if (snapshot != null && snapshot.exists()) {
                    try {
                        snapshot.toObject(AppSettings::class.java)?.let { _appSettings.value = it }
                    } catch (_: Exception) {}
                }
            }
            db.collection("audit_logs").addSnapshotListener { snapshot, _ ->
                if (snapshot != null && !snapshot.isEmpty) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        try { doc.toObject(AuditLog::class.java)?.copy(id = doc.id) } catch (_: Exception) { null }
                    }
                    if (list.isNotEmpty()) _auditLogs.value = list
                }
            }
        }
    }

    private fun parseOrderDoc(doc: DocumentSnapshot): Order? {
        try {
            val obj = doc.toObject(Order::class.java)
            if (obj != null) return obj.copy(id = doc.id)
        } catch (e: Exception) {
            Log.w("FoodHubRepository", "doc.toObject(Order) failed for ${doc.id}: ${e.message}")
        }

        return try {
            val createdAtRaw = doc.get("createdAt")
            val createdAtStr = when (createdAtRaw) {
                is String -> createdAtRaw
                is Long -> SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(createdAtRaw))
                is Number -> SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(createdAtRaw.toLong()))
                is com.google.firebase.Timestamp -> SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(createdAtRaw.toDate())
                else -> "Just now"
            }

            val timestampRaw = doc.get("timestamp")
            val timestampLong = when (timestampRaw) {
                is Long -> timestampRaw
                is Number -> timestampRaw.toLong()
                is com.google.firebase.Timestamp -> timestampRaw.toDate().time
                is String -> timestampRaw.toLongOrNull() ?: System.currentTimeMillis()
                else -> System.currentTimeMillis()
            }

            val totalAmount = doc.getDouble("totalAmount") ?: doc.getLong("totalAmount")?.toDouble() ?: 0.0
            val subtotal = doc.getDouble("subtotal") ?: doc.getLong("subtotal")?.toDouble() ?: 0.0
            val tax = doc.getDouble("tax") ?: doc.getLong("tax")?.toDouble() ?: 0.0
            val deliveryFee = doc.getDouble("deliveryFee") ?: doc.getLong("deliveryFee")?.toDouble() ?: 0.0
            val platformFee = doc.getDouble("platformFee") ?: doc.getLong("platformFee")?.toDouble() ?: 7.0
            val discount = doc.getDouble("discount") ?: doc.getLong("discount")?.toDouble() ?: 0.0

            Order(
                id = doc.id,
                customerId = doc.getString("customerId") ?: "",
                customerName = doc.getString("customerName") ?: doc.getString("userName") ?: "Customer",
                customerPhone = doc.getString("customerPhone") ?: doc.getString("userPhone") ?: "",
                restaurantId = doc.getString("restaurantId") ?: "",
                restaurantName = doc.getString("restaurantName") ?: "Restaurant",
                deliveryPartnerId = doc.getString("deliveryPartnerId") ?: doc.getString("driverId") ?: "",
                deliveryPartnerName = doc.getString("deliveryPartnerName") ?: doc.getString("driverName") ?: "",
                deliveryPartnerPhone = doc.getString("deliveryPartnerPhone") ?: doc.getString("driverPhone") ?: "",
                status = doc.getString("status") ?: "PLACED",
                subtotal = subtotal,
                tax = tax,
                deliveryFee = deliveryFee,
                platformFee = platformFee,
                discount = discount,
                totalAmount = totalAmount,
                paymentStatus = doc.getString("paymentStatus") ?: "PAID",
                paymentMethod = doc.getString("paymentMethod") ?: "UPI",
                deliveryAddress = doc.getString("deliveryAddress") ?: doc.getString("address") ?: "",
                createdAt = createdAtStr,
                timestamp = timestampLong
            )
        } catch (e: Exception) {
            Log.e("FoodHubRepository", "Manual parseOrderDoc failed for ${doc.id}: ${e.message}")
            null
        }
    }

    private fun updateMergedRestaurants() {
        val rawValues = remoteRestaurantsMap.values.toList()
        _restaurants.value = rawValues
            .groupBy { r ->
                val normalizedName = r.name.trim().lowercase()
                if (normalizedName.isNotBlank() && normalizedName != "new restaurant") {
                    "name_$normalizedName"
                } else if (r.fssaiLicense.isNotBlank() && r.fssaiLicense != "11223344556677") {
                    "fssai_${r.fssaiLicense}"
                } else if (r.id.isNotBlank()) {
                    "id_${r.id}"
                } else {
                    "rest_${r.hashCode()}"
                }
            }
            .map { (_, duplicates) ->
                duplicates.maxByOrNull { item ->
                    (if (item.approvalStatus == "APPROVED") 100 else 0) +
                    (if (item.fssaiLicense.isNotBlank() && item.fssaiLicense != "11223344556677") 20 else 0) +
                    (if (item.phone.isNotBlank() && item.phone != "+91 98765 43210") 10 else 0)
                }!!
            }
            .distinctBy { if (it.id.isNotBlank()) it.id else it.name.trim().lowercase() }
    }

    private fun updateMergedPartners() {
        val rawValues = remotePartnersMap.values.toList()
        _deliveryPartners.value = rawValues
            .groupBy { p ->
                val normalizedName = p.name.trim().lowercase()
                val normalizedPhone = p.phone.trim()
                if (normalizedName.isNotBlank() && normalizedName != "delivery partner") {
                    "name_$normalizedName"
                } else if (normalizedPhone.isNotBlank() && normalizedPhone != "+91 98765 43210") {
                    "phone_$normalizedPhone"
                } else if (p.id.isNotBlank()) {
                    "id_${p.id}"
                } else {
                    "partner_${p.hashCode()}"
                }
            }
            .map { (_, duplicates) ->
                duplicates.maxByOrNull { item ->
                    (if (item.approvalStatus == "APPROVED") 100 else 0) +
                    (if (item.phone.isNotBlank() && item.phone != "+91 98765 43210") 20 else 0)
                }!!
            }
            .distinctBy { if (it.id.isNotBlank()) it.id else it.name.trim().lowercase() }
    }

    private fun seedLocalStateDirectly() {
        // Keeps state clear for pure production mode until explicit seed requested
        _restaurants.value = emptyList()
        _deliveryPartners.value = emptyList()
        _customers.value = emptyList()
        _orders.value = emptyList()
        _coupons.value = emptyList()
        _categories.value = emptyList()
        _cityZones.value = emptyList()
        _supportTickets.value = emptyList()
        _auditLogs.value = emptyList()
    }

    fun seedSampleDataOnDemand() {
            }

    fun clearAllData() {
        scope.launch {
            try {
                val db = firestore
                if (db != null) {
                    val collections = listOf("orders", "restaurants", "customers", "delivery_partners", "coupons", "categories", "cities_zones", "support_tickets", "audit_logs")
                    for (col in collections) {
                        db.collection(col).get().addOnSuccessListener { snapshot ->
                            for (doc in snapshot.documents) {
                                doc.reference.delete()
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("FoodHubRepository", "Error clearing firestore data: ${e.message}")
            }
            _orders.value = emptyList()
            _restaurants.value = emptyList()
            _customers.value = emptyList()
            _deliveryPartners.value = emptyList()
            _coupons.value = emptyList()
            _categories.value = emptyList()
            _cityZones.value = emptyList()
            _supportTickets.value = emptyList()
            _auditLogs.value = emptyList()
            logAuditAction("DATA_WIPE", "All database collections wiped to production zero state")
        }
    }

    fun addRestaurant(restaurant: Restaurant) {
        scope.launch {
            val id = if (restaurant.id.isBlank()) "RST-${System.currentTimeMillis() % 10000}" else restaurant.id
            val item = restaurant.copy(id = id)
            firestoreInstances.forEach { db ->
                try {
                    db.collection("restaurants").document(id).set(item)
                    db.collection("restaurant_applications").document(id).set(item)
                } catch (e: Exception) {
                    Log.e("FoodHubRepository", "Error writing restaurant: ${e.message}")
                }
            }
            remoteRestaurantsMap[id] = item
            _restaurants.value = listOf(item) + _restaurants.value.filter { it.id != id }
            logAuditAction("RESTAURANT_CREATE", "${item.name} (${item.id})")
        }
    }

    fun deleteRestaurant(restaurantId: String) {
        scope.launch {
            firestoreInstances.forEach { db ->
                listOf("restaurants", "restaurant_applications", "vendors", "partner_requests").forEach { col ->
                    try {
                        db.collection(col).document(restaurantId).delete()
                    } catch (e: Exception) {
                        Log.e("FoodHubRepository", "Error deleting restaurant: ${e.message}")
                    }
                }
            }
            remoteRestaurantsMap.remove(restaurantId)
            _restaurants.value = _restaurants.value.filter { it.id != restaurantId }
            logAuditAction("RESTAURANT_DELETE", restaurantId)
        }
    }

    fun addDeliveryPartner(partner: DeliveryPartner) {
        scope.launch {
            val id = if (partner.id.isBlank()) "DRV-${System.currentTimeMillis() % 10000}" else partner.id
            val item = partner.copy(id = id)
            firestoreInstances.forEach { db ->
                try {
                    db.collection("delivery_partners").document(id).set(item)
                    db.collection("delivery_partner_applications").document(id).set(item)
                } catch (e: Exception) {
                    Log.e("FoodHubRepository", "Error writing delivery partner: ${e.message}")
                }
            }
            remotePartnersMap[id] = item
            _deliveryPartners.value = listOf(item) + _deliveryPartners.value.filter { it.id != id }
            logAuditAction("DELIVERY_PARTNER_CREATE", "${item.name} (${item.id})")
        }
    }

    fun deleteDeliveryPartner(partnerId: String) {
        scope.launch {
            firestoreInstances.forEach { db ->
                listOf("delivery_partners", "delivery_partner_applications", "driver_applications").forEach { col ->
                    try {
                        db.collection(col).document(partnerId).delete()
                    } catch (e: Exception) {
                        Log.e("FoodHubRepository", "Error deleting partner: ${e.message}")
                    }
                }
            }
            remotePartnersMap.remove(partnerId)
            _deliveryPartners.value = _deliveryPartners.value.filter { it.id != partnerId }
            logAuditAction("DELIVERY_PARTNER_DELETE", partnerId)
        }
    }

    fun addCustomer(customer: Customer) {
        scope.launch {
            val id = if (customer.id.isBlank()) "CUST-${System.currentTimeMillis() % 10000}" else customer.id
            val item = customer.copy(id = id)
            try {
                firestore.collection("customers")?.document(id)?.set(item)
            } catch (e: Exception) {
                Log.e("FoodHubRepository", "Error writing customer: ${e.message}")
            }
            _customers.value = listOf(item) + _customers.value.filter { it.id != id }
            logAuditAction("CUSTOMER_CREATE", "${item.name} (${item.id})")
        }
    }

    fun deleteCustomer(customerId: String) {
        scope.launch {
            try {
                firestore.collection("customers")?.document(customerId)?.delete()
            } catch (e: Exception) {
                Log.e("FoodHubRepository", "Error deleting customer: ${e.message}")
            }
            _customers.value = _customers.value.filter { it.id != customerId }
            logAuditAction("CUSTOMER_DELETE", customerId)
        }
    }

    fun addOrder(order: Order) {
        scope.launch {
            val id = if (order.id.isBlank()) "ORD-${System.currentTimeMillis() % 10000}" else order.id
            val item = order.copy(id = id)
            try {
                firestore.collection("orders")?.document(id)?.set(item)
            } catch (e: Exception) {
                Log.e("FoodHubRepository", "Error writing order: ${e.message}")
            }
            _orders.value = listOf(item) + _orders.value.filter { it.id != id }
            logAuditAction("ORDER_CREATE", "${item.id} for ${item.customerName}")
        }
    }

    fun deleteOrder(orderId: String) {
        scope.launch {
            try {
                firestore.collection("orders")?.document(orderId)?.delete()
            } catch (e: Exception) {
                Log.e("FoodHubRepository", "Error deleting order: ${e.message}")
            }
            _orders.value = _orders.value.filter { it.id != orderId }
            logAuditAction("ORDER_DELETE", orderId)
        }
    }

    
    // --- MUTATION METHODS WITH LIVE FIRESTORE SYNC ---

    fun updateOrderStatus(orderId: String, newStatus: String) {
        scope.launch {
            try {
                firestore.collection("orders")?.document(orderId)?.update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to getCurrentTimestampFormatted()
                    )
                )
                // Local optimistic update
                _orders.value = _orders.value.map {
                    if (it.id == orderId) it.copy(status = newStatus) else it
                }
                logAuditAction("ORDER_STATUS_UPDATE", "$orderId -> $newStatus")
            } catch (e: Exception) {
                Log.e("FoodHubRepository", "Error updating order: ${e.message}")
                _orders.value = _orders.value.map {
                    if (it.id == orderId) it.copy(status = newStatus) else it
                }
            }
        }
    }

    fun updateRestaurantStatus(restaurantId: String, isOpen: Boolean, approvalStatus: String? = null) {
        scope.launch {
            val updates = mutableMapOf<String, Any>("status" to if (isOpen) "OPEN" else "CLOSED")
            approvalStatus?.let {
                updates["approvalStatus"] = it
                updates["approval_status"] = it
                updates["adminApprovalStatus"] = it
                updates["approved"] = (it == "APPROVED")
                updates["isApproved"] = (it == "APPROVED")
            }

            val targetCols = listOf(
                "restaurants", "restaurant_applications", "vendors", "partner_requests",
                "restaurant_requests", "vendor_requests", "partners", "onboarding",
                "registrations", "restaurants_pending", "pending_restaurants"
            )

            firestoreInstances.forEach { db ->
                targetCols.forEach { col ->
                    try {
                        db.collection(col).document(restaurantId).update(updates)
                    } catch (_: Exception) {}
                }
            }

            _restaurants.value = _restaurants.value.map {
                if (it.id == restaurantId) {
                    it.copy(
                        status = if (isOpen) "OPEN" else "CLOSED",
                        approvalStatus = approvalStatus ?: it.approvalStatus
                    )
                } else it
            }
            logAuditAction("RESTAURANT_UPDATE", "$restaurantId open=$isOpen approval=$approvalStatus")
        }
    }

    fun updateRestaurantCommission(restaurantId: String, commissionRate: Double) {
        scope.launch {
            try {
                firestoreInstances.forEach { db ->
                    listOf("restaurants", "restaurant_applications", "vendors").forEach { col ->
                        try {
                            db.collection(col).document(restaurantId).update("commissionRate", commissionRate)
                        } catch (_: Exception) {}
                    }
                }
                _restaurants.value = _restaurants.value.map {
                    if (it.id == restaurantId) it.copy(commissionRate = commissionRate) else it
                }
                logAuditAction("COMMISSION_UPDATE", "$restaurantId -> $commissionRate%")
            } catch (e: Exception) {
                _restaurants.value = _restaurants.value.map {
                    if (it.id == restaurantId) it.copy(commissionRate = commissionRate) else it
                }
            }
        }
    }

    fun updateDeliveryPartnerStatus(partnerId: String, status: String, approvalStatus: String? = null) {
        scope.launch {
            val updates = mutableMapOf<String, Any>("status" to status)
            approvalStatus?.let {
                updates["approvalStatus"] = it
                updates["approval_status"] = it
                updates["kycStatus"] = if (it == "APPROVED") "VERIFIED" else "PENDING"
                updates["approved"] = (it == "APPROVED")
                updates["isApproved"] = (it == "APPROVED")
            }

            firestoreInstances.forEach { db ->
                listOf("delivery_partners", "delivery_partner_applications", "driver_applications").forEach { col ->
                    try {
                        db.collection(col).document(partnerId).update(updates)
                    } catch (_: Exception) {}
                }
            }

            _deliveryPartners.value = _deliveryPartners.value.map {
                if (it.id == partnerId) {
                    it.copy(
                        status = status,
                        approvalStatus = approvalStatus ?: it.approvalStatus
                    )
                } else it
            }
            logAuditAction("DELIVERY_PARTNER_UPDATE", "$partnerId -> status=$status")
        }
    }

    fun updateCustomerStatus(customerId: String, newStatus: String) {
        scope.launch {
            try {
                firestore.collection("customers")?.document(customerId)?.update("status", newStatus)
                _customers.value = _customers.value.map {
                    if (it.id == customerId) it.copy(status = newStatus) else it
                }
                logAuditAction("CUSTOMER_STATUS_TOGGLE", "$customerId -> $newStatus")
            } catch (e: Exception) {
                _customers.value = _customers.value.map {
                    if (it.id == customerId) it.copy(status = newStatus) else it
                }
            }
        }
    }

    fun addCustomerWalletBalance(customerId: String, amount: Double) {
        scope.launch {
            try {
                val customer = _customers.value.find { it.id == customerId }
                val newBal = (customer?.walletBalance ?: 0.0) + amount
                firestore.collection("customers")?.document(customerId)?.update("walletBalance", newBal)
                _customers.value = _customers.value.map {
                    if (it.id == customerId) it.copy(walletBalance = newBal) else it
                }
                logAuditAction("WALLET_TOPUP", "$customerId +₹$amount")
            } catch (e: Exception) {
                val customer = _customers.value.find { it.id == customerId }
                val newBal = (customer?.walletBalance ?: 0.0) + amount
                _customers.value = _customers.value.map {
                    if (it.id == customerId) it.copy(walletBalance = newBal) else it
                }
            }
        }
    }

    fun createCoupon(coupon: Coupon) {
        scope.launch {
            try {
                val docId = if (coupon.id.isBlank()) "CPN-${System.currentTimeMillis() % 10000}" else coupon.id
                val item = coupon.copy(id = docId)
                firestore.collection("coupons")?.document(docId)?.set(item)
                _coupons.value = _coupons.value + item
                logAuditAction("COUPON_CREATE", "Code: ${item.code}")
            } catch (e: Exception) {
                val docId = "CPN-${System.currentTimeMillis() % 10000}"
                val item = coupon.copy(id = docId)
                _coupons.value = _coupons.value + item
            }
        }
    }

    fun toggleCouponActive(couponId: String, isActive: Boolean) {
        scope.launch {
            try {
                firestore.collection("coupons")?.document(couponId)?.update("isActive", isActive)
                _coupons.value = _coupons.value.map {
                    if (it.id == couponId) it.copy(isActive = isActive) else it
                }
                logAuditAction("COUPON_TOGGLE", "$couponId active=$isActive")
            } catch (e: Exception) {
                _coupons.value = _coupons.value.map {
                    if (it.id == couponId) it.copy(isActive = isActive) else it
                }
            }
        }
    }

    fun addCategory(name: String, iconName: String) {
        scope.launch {
            val id = "CAT-${_categories.value.size + 1}"
            val cat = Category(id, name, iconName, 0, true)
            try {
                firestore.collection("categories")?.document(id)?.set(cat)
                _categories.value = _categories.value + cat
                logAuditAction("CATEGORY_ADD", name)
            } catch (e: Exception) {
                _categories.value = _categories.value + cat
            }
        }
    }

    fun addCityZone(cityName: String, zoneName: String) {
        scope.launch {
            val id = "ZONE-${_cityZones.value.size + 1}"
            val zone = CityZone(id, cityName, zoneName, 120, 80, true)
            try {
                firestore.collection("cities_zones")?.document(id)?.set(zone)
                _cityZones.value = _cityZones.value + zone
                logAuditAction("CITY_ZONE_ADD", "$cityName - $zoneName")
            } catch (e: Exception) {
                _cityZones.value = _cityZones.value + zone
            }
        }
    }

    fun updateAppSettings(settings: AppSettings) {
        scope.launch {
            try {
                firestore.collection("app_settings")?.document("config")?.set(settings)
                _appSettings.value = settings
                logAuditAction("SETTINGS_UPDATE", "Platform Fee ₹${settings.platformFee}")
            } catch (e: Exception) {
                _appSettings.value = settings
            }
        }
    }

    fun resolveSupportTicket(ticketId: String, notes: String) {
        scope.launch {
            try {
                firestore.collection("support_tickets")?.document(ticketId)?.update(
                    mapOf("status" to "RESOLVED", "adminNotes" to notes)
                )
                _supportTickets.value = _supportTickets.value.map {
                    if (it.id == ticketId) it.copy(status = "RESOLVED", adminNotes = notes) else it
                }
                logAuditAction("TICKET_RESOLVE", ticketId)
            } catch (e: Exception) {
                _supportTickets.value = _supportTickets.value.map {
                    if (it.id == ticketId) it.copy(status = "RESOLVED", adminNotes = notes) else it
                }
            }
        }
    }

    fun processRefund(orderId: String, amount: Double) {
        scope.launch {
            try {
                firestore.collection("orders")?.document(orderId)?.update(
                    mapOf("paymentStatus" to "REFUNDED", "status" to "CANCELLED")
                )
                _orders.value = _orders.value.map {
                    if (it.id == orderId) it.copy(paymentStatus = "REFUNDED", status = "CANCELLED") else it
                }
                logAuditAction("REFUND_PROCESSED", "$orderId amount ₹$amount")
            } catch (e: Exception) {
                _orders.value = _orders.value.map {
                    if (it.id == orderId) it.copy(paymentStatus = "REFUNDED", status = "CANCELLED") else it
                }
            }
        }
    }

    fun sendFCMBroadcast(targetAudience: String, title: String, body: String) {
        scope.launch {
            try {
                val broadcastDoc = mapOf(
                    "target" to targetAudience,
                    "title" to title,
                    "body" to body,
                    "sentAt" to getCurrentTimestampFormatted(),
                    "status" to "DELIVERED"
                )
                firestore.collection("fcm_broadcasts")?.add(broadcastDoc)
                logAuditAction("FCM_BROADCAST_SENT", "Target: $targetAudience | Title: $title")
            } catch (e: Exception) {
                logAuditAction("FCM_BROADCAST_SENT", "Target: $targetAudience | Title: $title")
            }
        }
    }

    // --- REALTIME GPS SIMULATION FOR LIVE DELIVERY TRACKING MAP ---

    fun toggleLiveGpsSimulation(enabled: Boolean, orderId: String = "ORD-8001") {
        _isLiveGpsSimulating.value = enabled
        if (enabled) {
            gpsSimulationJob?.cancel()
            gpsSimulationJob = scope.launch {
                val order = _orders.value.find { it.id == orderId } ?: _orders.value.firstOrNull() ?: return@launch
                var currLat = order.driverLat
                var currLng = order.driverLng
                val destLat = order.customerLat
                val destLng = order.customerLng

                val steps = 15
                for (i in 1..steps) {
                    if (!_isLiveGpsSimulating.value) break
                    delay(2500) // update every 2.5s
                    val progress = i.toDouble() / steps
                    currLat = order.restaurantLat + progress * (destLat - order.restaurantLat)
                    currLng = order.restaurantLng + progress * (destLng - order.restaurantLng)

                    // Update Firestore and Delivery Partner GPS in real-time
                    val updatedOrder = order.copy(
                        driverLat = currLat,
                        driverLng = currLng,
                        status = if (i == steps) "DELIVERED" else "OUT_FOR_DELIVERY"
                    )

                    try {
                        firestore.collection("orders")?.document(order.id)?.update(
                            mapOf("driverLat" to currLat, "driverLng" to currLng)
                        )
                        firestore.collection("delivery_partners")?.document(order.deliveryPartnerId)?.update(
                            mapOf("currentLat" to currLat, "currentLng" to currLng)
                        )
                    } catch (_: Exception) {}

                    // Local update for live map responsiveness
                    _orders.value = _orders.value.map {
                        if (it.id == order.id) updatedOrder else it
                    }
                    _deliveryPartners.value = _deliveryPartners.value.map {
                        if (it.id == order.deliveryPartnerId) it.copy(currentLat = currLat, currentLng = currLng) else it
                    }
                }
                _isLiveGpsSimulating.value = false
            }
        } else {
            gpsSimulationJob?.cancel()
            gpsSimulationJob = null
        }
    }

    fun logAuditAction(action: String, target: String) {
        val log = AuditLog(
            id = "LOG-${System.currentTimeMillis() % 10000}",
            adminEmail = "super.admin@foodhub.com",
            action = action,
            target = target,
            timestamp = getCurrentTimeOnlyFormatted(),
            ipAddress = "103.21.142.10"
        )
        try {
            firestore.collection("audit_logs")?.document(log.id)?.set(log)
        } catch (_: Exception) {}
        _auditLogs.value = listOf(log) + _auditLogs.value
    }

    private fun getCurrentTimestampFormatted(): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
    }

    private fun getCurrentTimeOnlyFormatted(): String {
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
    }
}
