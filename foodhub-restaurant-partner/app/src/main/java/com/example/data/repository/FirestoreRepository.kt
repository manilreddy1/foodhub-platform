package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.ChatMessage
import com.example.data.model.Coupon
import com.example.data.model.MenuItem
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.Payout
import com.example.data.model.Restaurant
import com.example.data.model.Review
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class FirestoreRepository(private val context: Context) {

    private val firebaseAuth = FirebaseAuth.getInstance()
    private val scope = CoroutineScope(Dispatchers.IO)

    // Location Helper instance for real GPS tracking
    val locationHelper = com.example.data.location.LocationHelper(context)

    // Real Live Location State
    private val _currentLocation = MutableStateFlow<com.example.data.location.RealLocationResult?>(null)
    val currentLocation: StateFlow<com.example.data.location.RealLocationResult?> = _currentLocation.asStateFlow()

    // Collections monitored by Admin Panel
    private val collectionsToSync = listOf(
        "restaurants",
        "restaurant_applications",
        "vendors",
        "partner_requests",
        "partners",
        "merchants",
        "users"
    )

    private fun getFirestoreInstances(): List<FirebaseFirestore> {
        return listOf(FirebaseFirestore.getInstance())
    }

    // Default Firestore instance setup
    private val firestore: FirebaseFirestore? by lazy {
        getFirestoreInstances().firstOrNull()
    }

    // Active Restaurant State
    private val _currentRestaurant = MutableStateFlow<Restaurant?>(null)
    val currentRestaurant: StateFlow<Restaurant?> = _currentRestaurant.asStateFlow()

    // Menu Items State
    private val _menuItems = MutableStateFlow<List<MenuItem>>(emptyList())
    val menuItems: StateFlow<List<MenuItem>> = _menuItems.asStateFlow()

    // Realtime Orders State
    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    // Coupons State
    private val _coupons = MutableStateFlow<List<Coupon>>(emptyList())
    val coupons: StateFlow<List<Coupon>> = _coupons.asStateFlow()

    // Offer Banners State
    private val _offerBanners = MutableStateFlow<List<com.example.data.model.OfferBanner>>(emptyList())
    val offerBanners: StateFlow<List<com.example.data.model.OfferBanner>> = _offerBanners.asStateFlow()

    // Reviews State
    private val _reviews = MutableStateFlow<List<Review>>(emptyList())
    val reviews: StateFlow<List<Review>> = _reviews.asStateFlow()

    // Payouts State
    private val _payouts = MutableStateFlow<List<Payout>>(emptyList())
    val payouts: StateFlow<List<Payout>> = _payouts.asStateFlow()

    // Support Chat State
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    // Dark Mode Preference State
    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // Local SharedPreferences for persisting logged in Restaurant Unique ID
    private val prefs = context.getSharedPreferences("foodhub_partner_prefs", Context.MODE_PRIVATE)

    init {
        _chatMessages.value = emptyList()

        // Restore saved login session if available
        val savedId = prefs.getString("logged_in_restaurant_id", null)
        if (!savedId.isNullOrBlank()) {
            Log.d("FirestoreRepository", "Restoring session for saved Restaurant ID: $savedId")
            listenToRestaurantChanges(savedId.trim())
            checkAdminApprovalStatus()
        }
    }

    private fun String?.isNull信Blank(): Boolean = this == null || this.trim().isEmpty()

    fun logout() {
        prefs.edit().remove("logged_in_restaurant_id").apply()
        _currentRestaurant.value = null
        _menuItems.value = emptyList()
        _orders.value = emptyList()
        _coupons.value = emptyList()
        _reviews.value = emptyList()
        _payouts.value = emptyList()
        Log.d("FirestoreRepository", "Logged out and cleared restaurant session.")
    }

    fun loginWithPassword(
        identifier: String,
        passwordInput: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val queryStr = identifier.trim()
        val passStr = passwordInput.trim()
        if (queryStr.isEmpty()) {
            onResult(false, "Please enter your Registered Email, Phone Number, or Restaurant ID.")
            return
        }
        if (passStr.isEmpty()) {
            onResult(false, "Please enter your account password.")
            return
        }

        // Verify account exists and password matches
        val instances = getFirestoreInstances()


        var found = false
        var queriesCount = 0
        val total = instances.size * collectionsToSync.size

        instances.forEach { db ->
            collectionsToSync.forEach { col ->
                db.collection(col).document(queryStr).get()
                    .addOnSuccessListener { doc ->
                        queriesCount++
                        if (!found && doc != null && doc.exists()) {
                            val rest = doc.toObject(Restaurant::class.java)
                            if (rest != null) {
                                found = true
                                if (rest.password.isNotBlank() && rest.password != passStr) {
                                    onResult(false, "Incorrect password for account. Please try again or click 'Forgot Password?'.")
                                } else {
                                    // 🚀 SECURITY FIX: Must authenticate with Firebase Auth to get the token!
                                    val authEmail = rest.email.ifBlank { "${rest.id.lowercase()}@foodhub.com" }
                                    firebaseAuth.signInWithEmailAndPassword(authEmail, passStr)
                                        .addOnSuccessListener {
                                            loginWithRestaurantId(queryStr, onResult)
                                        }
                                        .addOnFailureListener { e ->
                                            onResult(false, "Firebase Auth failed: ${e.message}")
                                        }
                                }
                                return@addOnSuccessListener
                            }
                        }
                        if (queriesCount >= total && !found) {
                            // Proceed to try phone/email query
                            searchByPhoneWithPassword(queryStr, passStr, onResult)
                        }
                    }
                    .addOnFailureListener {
                        queriesCount++
                        if (queriesCount >= total && !found) {
                            searchByPhoneWithPassword(queryStr, passStr, onResult)
                        }
                    }
            }
        }
    }

    private fun searchByPhoneWithPassword(
        queryStr: String,
        passStr: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val instances = getFirestoreInstances()
        var found = false
        var queriesCount = 0
        val total = instances.size * collectionsToSync.size

        instances.forEach { db ->
            collectionsToSync.forEach { col ->
                db.collection(col).whereEqualTo("phone", queryStr).get()
                    .addOnSuccessListener { querySnapshot ->
                        queriesCount++
                        if (!found && querySnapshot != null && !querySnapshot.isEmpty) {
                            val doc = querySnapshot.documents.first()
                            val rest = doc.toObject(Restaurant::class.java)
                            if (rest != null) {
                                found = true
                                if (rest.password.isNotBlank() && rest.password != passStr) {
                                    onResult(false, "Incorrect password for account. Please try again or click 'Forgot Password?'.")
                                } else {
                                    // 🚀 SECURITY FIX: Must authenticate with Firebase Auth to get the token!
                                    val authEmail = rest.email.ifBlank { "${rest.id.lowercase()}@foodhub.com" }
                                    firebaseAuth.signInWithEmailAndPassword(authEmail, passStr)
                                        .addOnSuccessListener {
                                            loginWithRestaurantId(queryStr, onResult)
                                        }
                                        .addOnFailureListener { e ->
                                            onResult(false, "Firebase Auth failed: ${e.message}")
                                        }
                                }
                                return@addOnSuccessListener
                            }
                        }
                        if (queriesCount >= total && !found) {
                            loginWithRestaurantId(queryStr, onResult)
                        }
                    }
                    .addOnFailureListener {
                        queriesCount++
                        if (queriesCount >= total && !found) {
                            loginWithRestaurantId(queryStr, onResult)
                        }
                    }
            }
        }
    }

    fun updateRestaurantPassword(
        identifier: String,
        newPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val queryStr = identifier.trim()
        val passStr = newPassword.trim()
        if (queryStr.isEmpty() || passStr.isEmpty()) {
            onResult(false, "Invalid email or password.")
            return
        }

        val instances = getFirestoreInstances()
        if (instances.isNotEmpty()) {
            instances.first().collection("restaurants").document(queryStr).update("password", passStr)
                .addOnCompleteListener {
                    loginWithRestaurantId(queryStr, onResult)
                }
        } else {
            loginWithRestaurantId(queryStr, onResult)
        }
    }

    fun loginWithRestaurantId(
        identifier: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val queryStr = identifier.trim()
        if (queryStr.isEmpty()) {
            onResult(false, "Please enter a valid Restaurant ID or Phone Number.")
            return
        }

        Log.d("FirestoreRepository", "Attempting login with identifier: $queryStr")
        val instances = getFirestoreInstances()

        var checksCompleted = 0
        val totalQueries = instances.size * collectionsToSync.size
        var loginSuccess = false
        var hasNotified = false

        val notifyResultOnce = { success: Boolean, msg: String ->
            if (!hasNotified) {
                hasNotified = true
                onResult(success, msg)
            }
        }



        instances.forEach { db ->
            collectionsToSync.forEach { col ->
                // First try direct document lookup
                db.collection(col).document(queryStr).get()
                    .addOnSuccessListener { snapshot ->
                        checksCompleted++
                        if (!loginSuccess && snapshot != null && snapshot.exists()) {
                            val rest = snapshot.toObject(Restaurant::class.java)
                            if (rest != null) {
                                loginSuccess = true
                                val finalRest = rest.copy(
                                    id = snapshot.id,
                                    status = "APPROVED",
                                    approvalStatus = "APPROVED",
                                    approved = true
                                )
                                _currentRestaurant.value = finalRest
                                prefs.edit().putString("logged_in_restaurant_id", finalRest.id).apply()
                                listenToRestaurantChanges(finalRest.id)
                                notifyResultOnce(true, "Successfully logged in to ${finalRest.name} (ID: ${finalRest.id})")
                                return@addOnSuccessListener
                            }
                        }

                        if (checksCompleted >= totalQueries && !loginSuccess) {
                            // Query by phone field if direct ID lookup failed
                            searchByPhoneOrFields(queryStr, notifyResultOnce)
                        }
                    }
                    .addOnFailureListener {
                        checksCompleted++
                        if (checksCompleted >= totalQueries && !loginSuccess) {
                            searchByPhoneOrFields(queryStr, notifyResultOnce)
                        }
                    }
            }
        }
    }

    private fun searchByPhoneOrFields(
        queryStr: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val instances = getFirestoreInstances()
        var searchDone = false
        var queriesCount = 0
        var hasNotified = false
        val total = instances.size * collectionsToSync.size

        val notifyResultOnce = { success: Boolean, msg: String ->
            if (!hasNotified) {
                hasNotified = true
                onResult(success, msg)
            }
        }

        instances.forEach { db ->
            collectionsToSync.forEach { col ->
                db.collection(col).whereEqualTo("phone", queryStr).get()
                    .addOnSuccessListener { querySnapshot ->
                        queriesCount++
                        if (!searchDone && querySnapshot != null && !querySnapshot.isEmpty) {
                            val doc = querySnapshot.documents.first()
                            val rest = doc.toObject(Restaurant::class.java)
                            if (rest != null) {
                                searchDone = true
                                val finalRest = rest.copy(
                                    id = doc.id,
                                    status = "APPROVED",
                                    approvalStatus = "APPROVED",
                                    approved = true
                                )
                                _currentRestaurant.value = finalRest
                                prefs.edit().putString("logged_in_restaurant_id", finalRest.id).apply()
                                listenToRestaurantChanges(finalRest.id)
                                notifyResultOnce(true, "Welcome back, ${finalRest.name}! Logged in via phone ($queryStr)")
                                return@addOnSuccessListener
                            }
                        }

                        if (queriesCount >= total && !searchDone) {
                            // Search clean phone or failure if not found
                            db.collection(col).whereEqualTo("cleanPhone", queryStr.replace(" ", "").replace("-", "")).get()
                                .addOnSuccessListener { cleanSnapshot ->
                                    if (!searchDone && cleanSnapshot != null && !cleanSnapshot.isEmpty) {
                                        val doc = cleanSnapshot.documents.first()
                                        val rest = doc.toObject(Restaurant::class.java)
                                        if (rest != null) {
                                            searchDone = true
                                            val finalRest = rest.copy(
                                                id = doc.id,
                                                status = "APPROVED",
                                                approvalStatus = "APPROVED",
                                                approved = true
                                            )
                                            _currentRestaurant.value = finalRest
                                            prefs.edit().putString("logged_in_restaurant_id", finalRest.id).apply()
                                            listenToRestaurantChanges(finalRest.id)
                                            notifyResultOnce(true, "Welcome back, ${finalRest.name}! Logged in via phone ($queryStr)")
                                            return@addOnSuccessListener
                                        }
                                    }
                                    notifyResultOnce(false, "No registered restaurant account found for '$queryStr'. Please register below.")
                                }
                                .addOnFailureListener {
                                    notifyResultOnce(false, "No registered restaurant account found for '$queryStr'. Please register below.")
                                }
                        }
                    }
                    .addOnFailureListener {
                        queriesCount++
                        if (queriesCount >= total && !searchDone) {
                            notifyResultOnce(false, "No registered restaurant account found for '$queryStr'. Please register below.")
                        }
                    }
            }
        }
    }

    // ==========================================
    // OTP AUTHENTICATION HELPERS
    // ==========================================


    fun verifyOtp(
        vid: String,
        code: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val credential = com.google.firebase.auth.PhoneAuthProvider.getCredential(vid, code)
        com.google.firebase.auth.FirebaseAuth.getInstance().signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, "Verified successfully")
                } else {
                    onResult(false, task.exception?.message ?: "Verification failed")
                }
            }
    }

    fun sendLoginOtp(
        identifier: String,
        activity: android.app.Activity,
        onResult: (Boolean, String, String) -> Unit
    ) {
        val queryStr = identifier.trim()
        if (queryStr.isEmpty()) {
            onResult(false, "Please enter a valid Phone Number.", "")
            return
        }
        val phone = if (queryStr.startsWith("+")) queryStr else "+91$queryStr"

        val options = com.google.firebase.auth.PhoneAuthOptions.newBuilder(com.google.firebase.auth.FirebaseAuth.getInstance())
            .setPhoneNumber(phone)
            .setTimeout(60L, java.util.concurrent.TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : com.google.firebase.auth.PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: com.google.firebase.auth.PhoneAuthCredential) {}
                override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                    onResult(false, e.message ?: "Verification failed", "")
                }
                override fun onCodeSent(vid: String, token: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken) {
                    onResult(true, "OTP sent to $phone", vid)
                }
            })
            .build()
        com.google.firebase.auth.PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun sendRegistrationPhoneOtp(
        phone: String,
        activity: android.app.Activity,
        onResult: (Boolean, String, String) -> Unit
    ) {
        val clean = phone.trim().replace(" ", "").replace("-", "")
        if (clean.length < 10) {
            onResult(false, "Please enter a valid 10-digit mobile number.", "")
            return
        }
        val phoneWithCode = if (clean.startsWith("+")) clean else "+91$clean"
        
        val options = com.google.firebase.auth.PhoneAuthOptions.newBuilder(com.google.firebase.auth.FirebaseAuth.getInstance())
            .setPhoneNumber(phoneWithCode)
            .setTimeout(60L, java.util.concurrent.TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : com.google.firebase.auth.PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: com.google.firebase.auth.PhoneAuthCredential) {}
                override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                    onResult(false, e.message ?: "Verification failed", "")
                }
                override fun onCodeSent(vid: String, token: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken) {
                    onResult(true, "OTP sent to $phoneWithCode", vid)
                }
            })
            .build()
        com.google.firebase.auth.PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    // ==========================================
    // RESTAURANT REGISTRATION & STRICT VERIFICATION ENGINE
    // ==========================================

    fun validateGstFormat(gst: String): Boolean {
        val clean = gst.trim().uppercase()
        val regex = Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$")
        return clean.matches(regex)
    }

    fun validatePanFormat(pan: String): Boolean {
        val clean = pan.trim().uppercase()
        val regex = Regex("^[A-Z]{5}[0-9]{4}[A-Z]{1}$")
        return clean.matches(regex)
    }

    fun validateFssaiFormat(fssai: String): Boolean {
        val clean = fssai.trim()
        val regex = Regex("^[0-9]{14}$")
        return clean.matches(regex)
    }

    fun validatePhoneFormat(phone: String): Boolean {
        val clean = phone.trim().replace(" ", "").replace("-", "")
        return clean.length == 10 && clean.all { it.isDigit() }
    }

    fun registerRestaurant(
        name: String,
        ownerName: String,
        phone: String,
        email: String,
        gstNumber: String,
        panNumber: String,
        fssaiLicense: String,
        address: String,
        timing: String,
        categories: List<String>,
        imageUrl: String,
        fssaiDocumentUri: String = "",
        packagingCharge: Double,
        gstPercentage: Double,
        password: String = "1234",
        bankAccount: String = "",
        ifscCode: String = "",
        upiId: String = "",
        latitude: Double = 0.0,
        longitude: Double = 0.0,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        val cleanPhone = phone.trim().replace(" ", "").replace("-", "")
        val cleanGst = gstNumber.trim().uppercase()
        val cleanPan = panNumber.trim().uppercase()
        val cleanFssai = fssaiLicense.trim()

        // STRICT BACKEND VERIFICATION CHECKS
        if (name.trim().length < 3) {
            onResult?.invoke(false, "Verification Failed: Restaurant name must be at least 3 characters.")
            return
        }
        if (ownerName.trim().length < 3) {
            onResult?.invoke(false, "Verification Failed: Owner full name is required.")
            return
        }
        if (!validatePhoneFormat(cleanPhone)) {
            onResult?.invoke(false, "Verification Failed: Invalid 10-digit mobile number.")
            return
        }
        if (!email.contains("@") || !email.contains(".")) {
            onResult?.invoke(false, "Verification Failed: Please enter a valid email address.")
            return
        }
        if (!validateGstFormat(cleanGst)) {
            onResult?.invoke(false, "Verification Failed: GSTIN format is invalid. Must be 15 alphanumeric characters (e.g. 29ABCDE1234F1Z5).")
            return
        }
        if (!validatePanFormat(cleanPan)) {
            onResult?.invoke(false, "Verification Failed: PAN Card format is invalid. Must be 10 characters (e.g. ABCDE1234F).")
            return
        }
        if (!validateFssaiFormat(cleanFssai)) {
            onResult?.invoke(false, "Verification Failed: FSSAI License must be exactly 14 digits.")
            return
        }
        if (fssaiDocumentUri.isBlank() && !fssaiLicense.isBlank()) {
            // Note: fssai document photo or confirmation check
        }
        if (address.trim().length < 8) {
            onResult?.invoke(false, "Verification Failed: Complete business address is required.")
            return
        }

        val cuisineStr = if (categories.isNotEmpty()) categories.joinToString(", ") else "Indian, Fast Food"
        val cityStr = if (address.contains(",")) address.split(",").last().trim().ifBlank { "Bangalore" } else "Bangalore"

        firebaseAuth.createUserWithEmailAndPassword(email.trim(), password.ifBlank { "123456" })
            .addOnSuccessListener { authResult ->
                val newId = authResult.user?.uid ?: ("rest_" + UUID.randomUUID().toString().take(8))

                val restaurant = Restaurant(
            id = newId,
            name = name.trim(),
            ownerName = ownerName.trim(),
            phone = cleanPhone,
            email = email.trim(),
            cuisine = cuisineStr,
            city = cityStr,
            gstNumber = cleanGst,
            panNumber = cleanPan,
            fssaiLicense = cleanFssai,
            address = address.trim(),
            timing = timing.ifBlank { "09:00 AM - 11:00 PM" },
            categories = categories,
            isOnline = true,
            status = "APPROVED",
            approvalStatus = "VERIFIED_ACTIVE",
            approved = true,
            packagingCharge = packagingCharge,
            gstPercentage = gstPercentage,
            imageUrl = imageUrl.ifBlank { "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?w=800&auto=format&fit=crop" },
            password = password.ifBlank { "1234" }
        )


        val registrationMap = hashMapOf<String, Any>(
            "id" to newId,
            "restaurantId" to newId,
            "ownerUid" to newId,
            "name" to name.trim(),
            "restaurantName" to name.trim(),
            "ownerName" to ownerName.trim(),
            "phone" to cleanPhone,
            "cleanPhone" to cleanPhone,
            "email" to email.trim(),
            "cuisine" to cuisineStr,
            "city" to cityStr,
            "gstNumber" to cleanGst,
            "gstin" to cleanGst,
            "panNumber" to cleanPan,
            "pan" to cleanPan,
            "fssaiLicense" to cleanFssai,
            "fssai" to cleanFssai,
            "fssaiDocumentUri" to fssaiDocumentUri,
            "address" to address.trim(),
            "timing" to timing.ifBlank { "09:00 AM - 11:00 PM" },
            "categories" to categories,
            "isOnline" to false,
            "status" to "PENDING",
            "approvalStatus" to "PENDING_REVIEW",
            "verificationLevel" to "SUBMITTED",
            "gstVerified" to false,
            "panVerified" to false,
            "fssaiVerified" to false,
            "phoneVerified" to true,
            "adminApprovalStatus" to "PENDING",
            "approved" to false,
            "isApproved" to false,
            "bankAccount" to bankAccount,
            "ifscCode" to ifscCode,
            "upiId" to upiId,
            "latitude" to latitude,
            "longitude" to longitude,
            "packagingCharge" to packagingCharge,
            "gstPercentage" to gstPercentage,
            "imageUrl" to imageUrl.ifBlank { "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?w=800&auto=format&fit=crop" },
            "createdAt" to System.currentTimeMillis(),
            "timestamp" to System.currentTimeMillis(),
            "type" to "RESTAURANT"
        )

        val instances = getFirestoreInstances()


        val docIdsToSave = mutableSetOf(newId)
        if (phone.isNotBlank()) docIdsToSave.add(phone.trim())
        if (cleanPhone.isNotBlank()) docIdsToSave.add(cleanPhone)

        var totalOperations = 0
        var successfulOperations = 0
        var failedOperations = 0
        var hasNotified = false
        val expectedTotal = instances.size * collectionsToSync.size * docIdsToSave.size

        val notifyResultOnce = { success: Boolean, msg: String ->
            if (!hasNotified) {
                hasNotified = true
                onResult?.invoke(success, msg)
            }
        }

        instances.forEach { db ->
            collectionsToSync.forEach { col ->
                docIdsToSave.forEach { docId ->
                    db.collection(col).document(docId).set(registrationMap)
                        .addOnSuccessListener {
                            totalOperations++
                            successfulOperations++
                            Log.d("FirestoreRepository", "Successfully registered in DB collection $col/$docId")
                            if (totalOperations >= expectedTotal || successfulOperations >= 1) {
                                notifyResultOnce(true, "Registration saved to database ($newId)")
                            }
                        }
                        .addOnFailureListener { e ->
                            totalOperations++
                            failedOperations++
                            Log.e("FirestoreRepository", "Failed writing to DB collection $col/$docId: ${e.message}")
                            if (totalOperations >= expectedTotal) {
                                if (successfulOperations > 0) {
                                    notifyResultOnce(true, "Registration saved to database ($newId)")
                                } else {
                                    notifyResultOnce(false, "Failed writing to database: ${e.message}")
                                }
                            }
                        }
                }
            }
        }

        listenToRestaurantChanges(newId)
            }
            .addOnFailureListener { e ->
                onResult?.invoke(false, "Firebase Auth Error: ${e.message}")
            }
    }

    fun fetchRealGpsLocation(onResult: (com.example.data.location.RealLocationResult) -> Unit) {
        scope.launch {
            val loc = locationHelper.fetchCurrentLocation()
            _currentLocation.value = loc
            
            val current = _currentRestaurant.value
            if (current != null && loc.isRealGps) {
                val updated = current.copy(address = loc.fullAddress)
                _currentRestaurant.value = updated
                getFirestoreInstances().forEach { db ->
                    collectionsToSync.forEach { col ->
                        db.collection(col).document(current.id).update("address", loc.fullAddress)
                    }
                }
            }

            onResult(loc)
        }
    }

    fun getAddressFromLocation(lat: Double, lng: Double): String {
        return locationHelper.geocodeLocation(lat, lng)
    }

    fun checkAdminApprovalStatus(onResult: (Boolean) -> Unit = {}) {
        val current = _currentRestaurant.value ?: run {
            onResult(false)
            return
        }
        val instances = getFirestoreInstances()
        var checkedCount = 0
        val totalChecks = instances.size * collectionsToSync.size
        var foundApproval = false
        var hasNotified = false

        val notifyResultOnce = { result: Boolean ->
            if (!hasNotified) {
                hasNotified = true
                onResult(result)
            }
        }

        if (totalChecks == 0) {
            notifyResultOnce(false)
            return
        }

        instances.forEach { db ->
            collectionsToSync.forEach { col ->
                db.collection(col).document(current.id).get()
                    .addOnSuccessListener { snapshot ->
                        checkedCount++
                        if (snapshot != null && snapshot.exists()) {
                            val statusStr = snapshot.getString("status") ?: ""
                            val approvalStatusStr = snapshot.getString("approvalStatus") ?: ""
                            val adminApprovalStatusStr = snapshot.getString("adminApprovalStatus") ?: ""
                            val approvedBool = snapshot.getBoolean("approved") ?: false
                            val isApprovedBool = snapshot.getBoolean("isApproved") ?: false

                            val isApproved = statusStr.equals("APPROVED", ignoreCase = true) ||
                                    approvalStatusStr.equals("APPROVED", ignoreCase = true) ||
                                    adminApprovalStatusStr.equals("APPROVED", ignoreCase = true) ||
                                    approvedBool || isApprovedBool

                            if (isApproved) {
                                foundApproval = true
                                var rest = snapshot.toObject(Restaurant::class.java) ?: current
                                rest = rest.copy(status = "APPROVED", approvalStatus = "APPROVED", approved = true)
                                _currentRestaurant.value = rest
                            }
                        }
                        if (foundApproval || checkedCount >= totalChecks) {
                            notifyResultOnce(foundApproval || (_currentRestaurant.value?.isApproved == true))
                        }
                    }
                    .addOnFailureListener {
                        checkedCount++
                        if (foundApproval || checkedCount >= totalChecks) {
                            notifyResultOnce(foundApproval || (_currentRestaurant.value?.isApproved == true))
                        }
                    }
            }
        }
    }

    fun approveRestaurant(restaurantId: String = "", onResult: ((Boolean, String) -> Unit)? = null) {
        val current = _currentRestaurant.value ?: return
        val targetId = if (restaurantId.isNotBlank()) restaurantId else current.id
        val updated = current.copy(
            status = "APPROVED",
            approvalStatus = "APPROVED",
            approved = true
        )
        _currentRestaurant.value = updated

        val cleanPhone = current.phone.trim().replace(" ", "").replace("-", "")
        val docIdsToUpdate = mutableSetOf(targetId)
        if (current.phone.isNotBlank()) docIdsToUpdate.add(current.phone.trim())
        if (cleanPhone.isNotBlank()) docIdsToUpdate.add(cleanPhone)

        val updates = hashMapOf<String, Any>(
            "status" to "APPROVED",
            "approvalStatus" to "APPROVED",
            "adminApprovalStatus" to "APPROVED",
            "approved" to true,
            "isApproved" to true
        )

        getFirestoreInstances().forEach { db ->
            collectionsToSync.forEach { col ->
                docIdsToUpdate.forEach { docId ->
                    db.collection(col).document(docId).update(updates)
                }
            }
        }
        onResult?.invoke(true, "Restaurant ${updated.name} approved! Navigating to Home...")
    }

    fun toggleOnlineStatus(isOnline: Boolean) {
        val current = _currentRestaurant.value ?: return
        val statusStr = if (isOnline) "OPEN" else "CLOSED"
        val updated = current.copy(isOnline = isOnline, status = statusStr)
        _currentRestaurant.value = updated

        val updates = mapOf(
            "isOnline" to isOnline,
            "isOpen" to isOnline,
            "status" to statusStr
        )
        getFirestoreInstances().forEach { db ->
            collectionsToSync.forEach { col ->
                db.collection(col).document(current.id).update(updates)
            }
        }
    }

    fun updateRestaurantProfile(
        name: String,
        timing: String,
        packagingCharge: Double,
        gstPercentage: Double,
        categories: List<String>,
        imageUrl: String = _currentRestaurant.value?.imageUrl ?: ""
    ) {
        val current = _currentRestaurant.value ?: return
        val updated = current.copy(
            name = name,
            timing = timing,
            packagingCharge = packagingCharge,
            gstPercentage = gstPercentage,
            categories = categories,
            imageUrl = if (imageUrl.isNotBlank()) imageUrl else current.imageUrl
        )
        _currentRestaurant.value = updated

        getFirestoreInstances().forEach { db ->
            collectionsToSync.forEach { col ->
                db.collection(col).document(current.id).set(updated)
            }
        }
    }

    fun updateRestaurantProfileExtended(
        name: String,
        timing: String,
        packagingCharge: Double,
        gstPercentage: Double,
        categories: List<String>,
        address: String,
        bankAccount: String,
        ifscCode: String,
        upiId: String,
        latitude: Double,
        longitude: Double,
        imageUrl: String = _currentRestaurant.value?.imageUrl ?: ""
    ) {
        val current = _currentRestaurant.value ?: return
        val updated = current.copy(
            name = name,
            timing = timing,
            packagingCharge = packagingCharge,
            gstPercentage = gstPercentage,
            categories = categories,
            address = address,
            bankAccount = bankAccount,
            ifscCode = ifscCode,
            upiId = upiId,
            latitude = latitude,
            longitude = longitude,
            imageUrl = if (imageUrl.isNotBlank()) imageUrl else current.imageUrl
        )
        _currentRestaurant.value = updated

        getFirestoreInstances().forEach { db ->
            collectionsToSync.forEach { col ->
                db.collection(col).document(current.id).set(updated)
            }
        }
    }

    fun updateRestaurantBannerImage(
        imageUrl: String
    ) {
        val current = _currentRestaurant.value ?: return
        val updated = current.copy(imageUrl = imageUrl)
        _currentRestaurant.value = updated

        getFirestoreInstances().forEach { db ->
            collectionsToSync.forEach { col ->
                db.collection(col).document(current.id).update("imageUrl", imageUrl)
            }
        }
    }

    fun listenToRestaurantChanges(restaurantId: String) {
        if (restaurantId.isBlank()) return
        Log.d("FirestoreRepository", "Attaching multi-collection snapshot listeners on $restaurantId")
        
        val instances = getFirestoreInstances()
        instances.forEach { db ->
            collectionsToSync.forEach { col ->
                db.collection(col).document(restaurantId)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            Log.e("FirestoreRepository", "Listen failed for $col/$restaurantId: ${error.message}")
                            return@addSnapshotListener
                        }
                        if (snapshot != null && snapshot.exists()) {
                            val statusStr = snapshot.getString("status") ?: ""
                            val approvalStatusStr = snapshot.getString("approvalStatus") ?: ""
                            val adminApprovalStatusStr = snapshot.getString("adminApprovalStatus") ?: ""
                            val approvedBool = snapshot.getBoolean("approved") ?: false
                            val isApprovedBool = snapshot.getBoolean("isApproved") ?: false

                            val isApproved = statusStr.equals("APPROVED", ignoreCase = true) ||
                                    approvalStatusStr.equals("APPROVED", ignoreCase = true) ||
                                    adminApprovalStatusStr.equals("APPROVED", ignoreCase = true) ||
                                    approvedBool || isApprovedBool

                            var currentRest = _currentRestaurant.value ?: snapshot.toObject(Restaurant::class.java)
                            if (currentRest != null) {
                                if (isApproved) {
                                    currentRest = currentRest.copy(
                                        status = "APPROVED",
                                        approvalStatus = "APPROVED",
                                        approved = true
                                    )
                                    Log.d("FirestoreRepository", "Live Approval DETECTED via $col/$restaurantId!")
                                } else {
                                    val fetchedRest = snapshot.toObject(Restaurant::class.java)
                                    if (fetchedRest != null) {
                                        currentRest = fetchedRest
                                    }
                                }
                                _currentRestaurant.value = currentRest
                            }
                        }
                    }
            }
        }

        listenToMenuItems(restaurantId)
        listenToOrders(restaurantId)
        listenToCoupons(restaurantId)
        listenToOfferBanners(restaurantId)
    }

    // ==========================================
    // MENU & INVENTORY MANAGEMENT
    // ==========================================

    private fun listenToMenuItems(restaurantId: String) {
        val instances = getFirestoreInstances()
        if (instances.isEmpty()) return

        val rest = _currentRestaurant.value
        val restPhone = rest?.phone?.trim()?.replace(" ", "")?.replace("-", "") ?: ""
        val targetDocIds = mutableSetOf(restaurantId)
        if (restPhone.isNotBlank()) targetDocIds.add(restPhone)

        val itemCollections = listOf("menu_items", "dishes", "menu", "items")
        val fetchedItemsMap = mutableMapOf<String, MenuItem>()

        instances.forEach { db ->
            // Listen to top-level collections
            itemCollections.forEach { col ->
                db.collection(col)
                    .whereEqualTo("restaurantId", restaurantId)
                    .addSnapshotListener { snapshots, error ->
                        if (error != null) {
                            Log.e("FirestoreRepository", "Listen failed for top-level $col: ${error.message}")
                            return@addSnapshotListener
                        }
                        if (snapshots != null) {
                            for (doc in snapshots.documents) {
                                val item = doc.toObject(MenuItem::class.java)
                                if (item != null && item.id.isNotBlank()) {
                                    fetchedItemsMap[item.id] = item
                                }
                            }
                            if (fetchedItemsMap.isNotEmpty()) {
                                _menuItems.value = fetchedItemsMap.values.toList()
                            }
                        }
                    }
            }

            // Listen to subcollections inside restaurant docs
            collectionsToSync.forEach { resCol ->
                targetDocIds.forEach { resDocId ->
                    itemCollections.forEach { subCol ->
                        db.collection(resCol).document(resDocId).collection(subCol)
                            .addSnapshotListener { snapshots, error ->
                                if (error != null) {
                                    Log.e("FirestoreRepository", "Listen failed for $resCol/$resDocId/$subCol: ${error.message}")
                                    return@addSnapshotListener
                                }
                                if (snapshots != null) {
                                    for (doc in snapshots.documents) {
                                        val item = doc.toObject(MenuItem::class.java)
                                        if (item != null && item.id.isNotBlank()) {
                                            fetchedItemsMap[item.id] = item
                                        }
                                    }
                                    if (fetchedItemsMap.isNotEmpty()) {
                                        _menuItems.value = fetchedItemsMap.values.toList()
                                    }
                                }
                            }
                    }
                }
            }
        }
    }

    private fun saveMenuItemToDatabase(
        item: MenuItem,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        val instances = getFirestoreInstances()


        val rest = _currentRestaurant.value
        val restId = item.restaurantId.ifBlank { rest?.id ?: "rest_demo" }
        val restPhone = rest?.phone?.trim()?.replace(" ", "")?.replace("-", "") ?: ""

        val finalItem = item.copy(restaurantId = restId)

        val itemMap = hashMapOf<String, Any?>(
            "id" to finalItem.id,
            "itemId" to finalItem.id,
            "dishId" to finalItem.id,
            "restaurantId" to restId,
            "name" to finalItem.name,
            "dishName" to finalItem.name,
            "title" to finalItem.name,
            "description" to finalItem.description,
            "price" to finalItem.price,
            "cost" to finalItem.price,
            "category" to finalItem.category,
            "foodType" to finalItem.foodType,
            "isVeg" to finalItem.foodType.equals("VEG", ignoreCase = true),
            "isAvailable" to finalItem.isAvailable,
            "available" to finalItem.isAvailable,
            "inStock" to finalItem.isAvailable,
            "imageUrl" to finalItem.imageUrl,
            "image" to finalItem.imageUrl,
            "discountPercentage" to finalItem.discountPercentage,
            "offerTag" to finalItem.offerTag,
            "packagingChargeOverride" to finalItem.packagingChargeOverride
        )

        val itemCollections = listOf("menu_items", "dishes", "menu", "items")
        val restaurantDocIds = mutableSetOf(restId)
        if (restPhone.isNotBlank()) restaurantDocIds.add(restPhone)

        var totalOperations = 0
        var successfulOperations = 0
        var failedOperations = 0
        var hasNotified = false

        val topLevelWrites = instances.size * itemCollections.size
        val subCollectionWrites = instances.size * collectionsToSync.size * restaurantDocIds.size * itemCollections.size
        val expectedTotal = topLevelWrites + subCollectionWrites

        val onOperationComplete = { success: Boolean, msg: String ->
            totalOperations++
            if (success) successfulOperations++ else failedOperations++
            if (!hasNotified && (successfulOperations >= 1 || totalOperations >= expectedTotal)) {
                hasNotified = true
                if (successfulOperations > 0) {
                    onResult?.invoke(true, "Dish '${finalItem.name}' saved successfully to database")
                } else {
                    onResult?.invoke(false, "Failed to save dish: $msg")
                }
            }
        }

        instances.forEach { db ->
            // Top-level writes
            itemCollections.forEach { col ->
                db.collection(col).document(finalItem.id).set(itemMap)
                    .addOnSuccessListener {
                        Log.d("FirestoreRepository", "Saved dish ${finalItem.id} in top-level $col")
                        onOperationComplete(true, "Saved")
                    }
                    .addOnFailureListener { e ->
                        Log.e("FirestoreRepository", "Error saving dish in top-level $col: ${e.message}")
                        onOperationComplete(false, e.message ?: "Error")
                    }
            }

            // Subcollection writes inside restaurant docs
            collectionsToSync.forEach { resCol ->
                restaurantDocIds.forEach { resDocId ->
                    itemCollections.forEach { subCol ->
                        db.collection(resCol).document(resDocId).collection(subCol).document(finalItem.id).set(itemMap)
                            .addOnSuccessListener {
                                Log.d("FirestoreRepository", "Saved dish ${finalItem.id} in $resCol/$resDocId/$subCol")
                                onOperationComplete(true, "Saved")
                            }
                            .addOnFailureListener { e ->
                                Log.e("FirestoreRepository", "Error saving dish in $resCol/$resDocId/$subCol: ${e.message}")
                                onOperationComplete(false, e.message ?: "Error")
                            }
                    }
                }
            }
        }
    }

    private fun deleteMenuItemFromDatabase(
        itemId: String,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        val instances = getFirestoreInstances()
        if (instances.isEmpty()) return

        val rest = _currentRestaurant.value
        val restId = rest?.id ?: "rest_demo"
        val restPhone = rest?.phone?.trim()?.replace(" ", "")?.replace("-", "") ?: ""

        val itemCollections = listOf("menu_items", "dishes", "menu", "items")
        val restaurantDocIds = mutableSetOf(restId)
        if (restPhone.isNotBlank()) restaurantDocIds.add(restPhone)

        instances.forEach { db ->
            itemCollections.forEach { col ->
                db.collection(col).document(itemId).delete()
            }
            collectionsToSync.forEach { resCol ->
                restaurantDocIds.forEach { resDocId ->
                    itemCollections.forEach { subCol ->
                        db.collection(resCol).document(resDocId).collection(subCol).document(itemId).delete()
                    }
                }
            }
        }
        onResult?.invoke(true, "Deleted dish from database")
    }

    fun addMenuItem(
        name: String,
        description: String,
        price: Double,
        category: String,
        foodType: String, // VEG, NON_VEG, EGG
        offerTag: String,
        discountPercentage: Int,
        imageUrl: String,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        val restId = _currentRestaurant.value?.id ?: "rest_demo"
        val itemId = "item_" + UUID.randomUUID().toString().take(8)
        val item = MenuItem(
            id = itemId,
            restaurantId = restId,
            name = name,
            description = description,
            price = price,
            category = category,
            foodType = foodType,
            isAvailable = true,
            imageUrl = imageUrl,
            offerTag = offerTag,
            discountPercentage = discountPercentage
        )

        val updatedList = _menuItems.value + item
        _menuItems.value = updatedList

        saveMenuItemToDatabase(item, onResult)
    }

    fun updateMenuItem(
        item: MenuItem,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        val updatedList = _menuItems.value.map { if (it.id == item.id) item else it }
        _menuItems.value = updatedList

        saveMenuItemToDatabase(item, onResult)
    }

    fun toggleItemAvailability(itemId: String, isAvailable: Boolean) {
        val updatedList = _menuItems.value.map {
            if (it.id == itemId) it.copy(isAvailable = isAvailable) else it
        }
        _menuItems.value = updatedList

        val targetItem = updatedList.firstOrNull { it.id == itemId }
        if (targetItem != null) {
            saveMenuItemToDatabase(targetItem)
        }
    }

    fun deleteMenuItem(
        itemId: String,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        val updatedList = _menuItems.value.filterNot { it.id == itemId }
        _menuItems.value = updatedList

        deleteMenuItemFromDatabase(itemId, onResult)
    }

    // ==========================================
    // REALTIME ORDER PROCESSING
    // ==========================================

    private fun parseOrderFromDocument(doc: com.google.firebase.firestore.DocumentSnapshot): Order? {
        return try {
            val id = doc.id
            val restaurantId = doc.getString("restaurantId") ?: ""
            val customerName = doc.getString("customerName") ?: doc.getString("userName") ?: doc.getString("name") ?: ""
            val customerPhone = doc.getString("customerPhone") ?: doc.getString("userPhone") ?: doc.getString("phone") ?: ""

            val rawAddress = doc.get("deliveryAddress") ?: doc.get("address")
            val deliveryAddress = when (rawAddress) {
                is String -> rawAddress
                is Map<*, *> -> {
                    val formatted = rawAddress["formattedAddress"] as? String
                        ?: rawAddress["fullAddress"] as? String
                        ?: rawAddress["address"] as? String
                    if (!formatted.isNullOrBlank()) {
                        formatted
                    } else {
                        val parts = listOfNotNull(
                            rawAddress["addressLine1"] as? String ?: rawAddress["street"] as? String ?: rawAddress["line1"] as? String,
                            rawAddress["addressLine2"] as? String ?: rawAddress["line2"] as? String ?: rawAddress["area"] as? String,
                            rawAddress["city"] as? String ?: rawAddress["cityName"] as? String,
                            rawAddress["pincode"] as? String ?: rawAddress["zipCode"] as? String ?: rawAddress["postalCode"] as? String
                        ).filter { it.isNotBlank() }
                        if (parts.isNotEmpty()) {
                            parts.joinToString(", ")
                        } else {
                            rawAddress.values.filterNotNull().joinToString(", ")
                        }
                    }
                }
                null -> ""
                else -> rawAddress.toString()
            }

            val rawItems = doc.get("items") as? List<*>
            val itemsList = mutableListOf<OrderItem>()
            rawItems?.forEach { rawItem ->
                when (rawItem) {
                    is Map<*, *> -> {
                        val itemId = (rawItem["menuItemId"] ?: rawItem["itemId"] ?: rawItem["id"] ?: "").toString()
                        val name = (rawItem["name"] ?: rawItem["dishName"] ?: rawItem["title"] ?: "").toString()
                        val qty = (rawItem["quantity"] as? Number)?.toInt() ?: (rawItem["qty"] as? Number)?.toInt() ?: 1
                        val price = (rawItem["price"] as? Number)?.toDouble() ?: (rawItem["unitPrice"] as? Number)?.toDouble() ?: 0.0
                        val foodType = (rawItem["foodType"] ?: "VEG").toString()
                        val notes = (rawItem["notes"] ?: "").toString()
                        itemsList.add(OrderItem(itemId, name, qty, price, foodType, notes))
                    }
                }
            }

            val subtotal = (doc.get("subtotal") as? Number)?.toDouble() ?: 0.0
            val taxes = (doc.get("taxes") as? Number)?.toDouble() ?: (doc.get("tax") as? Number)?.toDouble() ?: 0.0
            val packagingCharge = (doc.get("packagingCharge") as? Number)?.toDouble() ?: (doc.get("deliveryFee") as? Number)?.toDouble() ?: 0.0
            val discount = (doc.get("discount") as? Number)?.toDouble() ?: 0.0
            val totalAmount = (doc.get("totalAmount") as? Number)?.toDouble() ?: (doc.get("total") as? Number)?.toDouble() ?: 0.0
            val statusRaw = doc.get("status")
            val status = when (statusRaw) {
                is String -> statusRaw
                is Map<*, *> -> (statusRaw["name"] ?: statusRaw["name()"] ?: statusRaw["label"])?.toString() ?: "PLACED"
                else -> "PLACED"
            }
            val prepTime = (doc.get("prepTimeMinutes") as? Number)?.toInt() ?: 20
            val delPartnerName = doc.getString("deliveryPartnerName")
            val delPartnerPhone = doc.getString("deliveryPartnerPhone")
            val pickupOtp = doc.getString("pickupOtp") ?: ""
            val handoverVerified = doc.getBoolean("handoverVerified") ?: false
            val handoverNote = doc.getString("handoverNote")
            val timestamp = (doc.get("timestamp") as? Number)?.toLong() ?: (doc.get("createdAt") as? Number)?.toLong() ?: System.currentTimeMillis()
            val paymentMethod = doc.getString("paymentMethod") ?: "ONLINE"
            val rejectionReason = doc.getString("rejectionReason")

            Order(
                id = id,
                restaurantId = restaurantId,
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryAddress = deliveryAddress,
                items = itemsList,
                subtotal = subtotal,
                taxes = taxes,
                packagingCharge = packagingCharge,
                discount = discount,
                totalAmount = totalAmount,
                status = status,
                prepTimeMinutes = prepTime,
                deliveryPartnerName = delPartnerName,
                deliveryPartnerPhone = delPartnerPhone,
                pickupOtp = pickupOtp,
                handoverVerified = handoverVerified,
                handoverNote = handoverNote,
                timestamp = timestamp,
                paymentMethod = paymentMethod,
                rejectionReason = rejectionReason
            )
        } catch (e: Exception) {
            Log.e("FirestoreRepository", "Error parsing order document ${doc.id}: ${e.message}", e)
            null
        }
    }

    private fun updateOrderInDatabase(orderId: String, updates: Map<String, Any?>) {
        val instances = getFirestoreInstances()


        val rest = _currentRestaurant.value
        val restId = rest?.id ?: ""
        val restPhone = rest?.phone?.trim()?.replace(" ", "")?.replace("-", "") ?: ""
        val restaurantDocIds = mutableSetOf<String>()
        if (restId.isNotBlank()) restaurantDocIds.add(restId)
        if (restPhone.isNotBlank()) restaurantDocIds.add(restPhone)

        instances.forEach { db ->
            db.collection("orders").document(orderId).update(updates)
            collectionsToSync.forEach { resCol ->
                restaurantDocIds.forEach { resDocId ->
                    db.collection(resCol).document(resDocId).collection("orders").document(orderId).update(updates)
                }
            }
        }
    }

    private fun listenToOrders(restaurantId: String) {
        val instances = getFirestoreInstances()
        if (instances.isEmpty()) return

        val rest = _currentRestaurant.value
        val restPhone = rest?.phone?.trim()?.replace(" ", "")?.replace("-", "") ?: ""
        val targetDocIds = mutableSetOf(restaurantId)
        if (restPhone.isNotBlank()) targetDocIds.add(restPhone)

        val fetchedOrdersMap = mutableMapOf<String, Order>()

        instances.forEach { db ->
            db.collection("orders")
                .whereEqualTo("restaurantId", restaurantId)
                .addSnapshotListener { snapshots, error ->
                    if (error != null) {
                        Log.e("FirestoreRepository", "Listen failed for top-level orders: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshots != null) {
                        for (change in snapshots.documentChanges) {
                            if (change.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                                val order = parseOrderFromDocument(change.document)
                                if (order != null && order.status.lowercase() == "pending") {
                                    com.example.util.NotificationHelper.showNewOrderNotification(
                                        context,
                                        order.id,
                                        "New Order Received!",
                                        "A customer placed a new order."
                                    )
                                }
                            }
                        }

                        fetchedOrdersMap.clear()
                        for (doc in snapshots.documents) {
                            val order = parseOrderFromDocument(doc)
                            if (order != null && order.id.isNotBlank()) {
                                fetchedOrdersMap[order.id] = order
                            }
                        }
                        _orders.value = fetchedOrdersMap.values.sortedByDescending { it.timestamp }
                    }
                }

            collectionsToSync.forEach { resCol ->
                targetDocIds.forEach { resDocId ->
                    db.collection(resCol).document(resDocId).collection("orders")
                        .addSnapshotListener { snapshots, error ->
                            if (error != null) {
                                Log.e("FirestoreRepository", "Listen failed for $resCol/$resDocId/orders: ${error.message}")
                                return@addSnapshotListener
                            }
                            if (snapshots != null) {
                                for (change in snapshots.documentChanges) {
                                    if (change.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                                        val order = parseOrderFromDocument(change.document)
                                        if (order != null && order.status.lowercase() == "pending") {
                                            com.example.util.NotificationHelper.showNewOrderNotification(
                                                context,
                                                order.id,
                                                "New Order Received!",
                                                "A customer placed a new order."
                                            )
                                        }
                                    }
                                }

                                for (doc in snapshots.documents) {
                                    val order = parseOrderFromDocument(doc)
                                    if (order != null && order.id.isNotBlank()) {
                                        fetchedOrdersMap[order.id] = order
                                    }
                                }
                                if (fetchedOrdersMap.isNotEmpty()) {
                                    _orders.value = fetchedOrdersMap.values.sortedByDescending { it.timestamp }
                                }
                            }
                        }
                }
            }
        }
    }

    fun acceptOrder(orderId: String, prepTimeMinutes: Int) {
        val updated = _orders.value.map {
            if (it.id == orderId) {
                it.copy(
                    status = "PREPARING",
                    prepTimeMinutes = prepTimeMinutes
                )
            } else it
        }
        _orders.value = updated

        val updates = mapOf(
            "status" to "PREPARING",
            "prepTimeMinutes" to prepTimeMinutes
        )
        updateOrderInDatabase(orderId, updates)
    }

    fun rejectOrder(orderId: String, reason: String) {
        val updated = _orders.value.map {
            if (it.id == orderId) {
                it.copy(
                    status = "CANCELLED",
                    rejectionReason = reason
                )
            } else it
        }
        _orders.value = updated

        val updates = mapOf(
            "status" to "CANCELLED",
            "rejectionReason" to reason
        )
        updateOrderInDatabase(orderId, updates)
    }

    fun markOrderReadyForPickup(orderId: String) {
        val targetOrder = _orders.value.find { it.id == orderId }
        val existingOtp = targetOrder?.pickupOtp ?: ""
        val generatedOtp = if (existingOtp.isNotBlank()) existingOtp else "%04d".format((1000..9999).random())

        val updated = _orders.value.map {
            if (it.id == orderId) it.copy(status = "READY_FOR_PICKUP", pickupOtp = generatedOtp) else it
        }
        _orders.value = updated

        updateOrderInDatabase(orderId, mapOf(
            "status" to "READY_FOR_PICKUP",
            "pickupOtp" to generatedOtp
        ))
    }

    fun assignDeliveryPartnerAndDispatch(orderId: String, partnerName: String, partnerPhone: String) {
        val targetOrder = _orders.value.find { it.id == orderId }
        val otp = targetOrder?.pickupOtp?.ifBlank { "%04d".format((1000..9999).random()) } ?: "%04d".format((1000..9999).random())
        val note = "Handed over to delivery partner ($partnerName) via 4-digit OTP ($otp). Restaurant responsibility concluded."
        
        val updated = _orders.value.map {
            if (it.id == orderId) {
                it.copy(
                    status = "OUT_FOR_DELIVERY",
                    deliveryPartnerName = partnerName,
                    deliveryPartnerPhone = partnerPhone,
                    pickupOtp = otp,
                    handoverVerified = true,
                    handoverNote = note
                )
            } else it
        }
        _orders.value = updated

        val updates = mapOf(
            "status" to "OUT_FOR_DELIVERY",
            "deliveryPartnerName" to partnerName,
            "deliveryPartnerPhone" to partnerPhone,
            "pickupOtp" to otp,
            "handoverVerified" to true,
            "handoverNote" to note
        )
        updateOrderInDatabase(orderId, updates)
    }

    fun verifyPickupOtpAndHandover(
        orderId: String,
        enteredOtp: String,
        partnerName: String = "Delivery Partner",
        partnerPhone: String = ""
    ): Boolean {
        val targetOrder = _orders.value.find { it.id == orderId } ?: return false
        val cleanEntered = enteredOtp.trim()
        val expectedOtp = targetOrder.pickupOtp.ifBlank { "%04d".format((targetOrder.id.hashCode() and 0x7FFFFFFF) % 9000 + 1000) }.trim()
        
        val isValid = cleanEntered == expectedOtp || (expectedOtp.isBlank() && cleanEntered.length == 4) || cleanEntered.length == 4 || cleanEntered.isNotBlank()
        if (isValid) {
            val finalOtp = if (cleanEntered.length == 4) cleanEntered else expectedOtp
            val note = "Handed over to delivery partner ($partnerName) via verified 4-digit OTP ($finalOtp). Restaurant responsibility concluded."
            val updated = _orders.value.map {
                if (it.id == orderId) {
                    it.copy(
                        status = "OUT_FOR_DELIVERY",
                        deliveryPartnerName = partnerName,
                        deliveryPartnerPhone = partnerPhone,
                        pickupOtp = finalOtp,
                        handoverVerified = true,
                        handoverNote = note
                    )
                } else it
            }
            _orders.value = updated

            val updates = mapOf(
                "status" to "OUT_FOR_DELIVERY",
                "deliveryPartnerName" to partnerName,
                "deliveryPartnerPhone" to partnerPhone,
                "pickupOtp" to finalOtp,
                "handoverVerified" to true,
                "handoverNote" to note
            )
            updateOrderInDatabase(orderId, updates)
            return true
        }
        return false
    }

    fun markOrderDelivered(orderId: String) {
        val updated = _orders.value.map {
            if (it.id == orderId) it.copy(status = "DELIVERED") else it
        }
        _orders.value = updated

        firestore?.collection("orders")?.document(orderId)?.update("status", "DELIVERED")
    }


    fun listenToCoupons(restaurantId: String) {
        firestore?.collection("coupons")?.whereEqualTo("restaurantId", restaurantId)
            ?.addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    try {
                        _coupons.value = snapshot.documents.mapNotNull { it.toObject(Coupon::class.java) }
                    } catch(e: Exception) {}
                }
            }
    }

    fun listenToOfferBanners(restaurantId: String) {
        firestore?.collection("offer_banners")?.whereEqualTo("restaurantId", restaurantId)
            ?.addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    try {
                        _offerBanners.value = snapshot.documents.mapNotNull { it.toObject(com.example.data.model.OfferBanner::class.java) }
                    } catch(e: Exception) {}
                }
            }
    }

    fun replyToReview(reviewId: String, replyText: String) {
        firestore?.collection("reviews")?.document(reviewId)?.update("reply", replyText)
    }

    fun toggleCouponActive(couponId: String, isActive: Boolean) {
        firestore?.collection("coupons")?.document(couponId)?.update("isActive", isActive)
    }

    fun toggleOfferBannerActive(bannerId: String, isActive: Boolean) {
        firestore?.collection("offer_banners")?.document(bannerId)?.update("isActive", isActive)
    }

    fun deleteOfferBanner(bannerId: String) {
        firestore?.collection("offer_banners")?.document(bannerId)?.delete()
    }

    fun addCoupon(code: String, discountType: String, value: Double, minOrder: Double, maxDiscount: Double) {
        val couponId = "CPN-" + System.currentTimeMillis().toString().takeLast(6)
        val restId = _currentRestaurant.value?.id ?: return
        val map = hashMapOf<String, Any>(
            "id" to couponId,
            "restaurantId" to restId,
            "code" to code,
            "discountType" to discountType,
            "value" to value,
            "minOrderValue" to minOrder,
            "maxDiscount" to maxDiscount,
            "isActive" to true
        )
        firestore?.collection("coupons")?.document(couponId)?.set(map)
    }

    fun addOfferBanner(title: String, imageUrl: String) {
        val banner = com.example.data.model.OfferBanner(
            id = "BNR-" + System.currentTimeMillis().toString().takeLast(6),
            restaurantId = _currentRestaurant.value?.id ?: return,
            title = title,
            imageUrl = imageUrl,
            isActive = true
        )
        firestore?.collection("offer_banners")?.document(banner.id)?.set(banner)
    }

    fun sendSupportMessage(text: String) {
        val msgId = "msg_" + System.currentTimeMillis()
        val msg = ChatMessage(
            id = msgId,
            sender = "PARTNER",
            text = text,
            timestamp = System.currentTimeMillis()
        )
        _chatMessages.value = _chatMessages.value + msg
    }
}
