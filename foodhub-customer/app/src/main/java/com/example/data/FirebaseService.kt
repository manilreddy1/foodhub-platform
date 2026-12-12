package com.example.data
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.launch
import kotlinx.coroutines.GlobalScope

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.model.*
import com.example.util.FoodHubNotificationManager
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseService(context: Context? = null) {

    private val appContext: Context? = context?.applicationContext

    companion object {
        private val localOrdersMap = java.util.concurrent.ConcurrentHashMap<String, Order>()
        private val localChatsMap = java.util.concurrent.ConcurrentHashMap<String, MutableList<ChatMessage>>()
        private val localUserProfiles = java.util.concurrent.ConcurrentHashMap<String, UserProfile>()
        private val localOfferBannersMap = java.util.concurrent.ConcurrentHashMap<String, OfferBanner>()
        private val _walletBalanceFlow = kotlinx.coroutines.flow.MutableStateFlow(0.0)
        private val _transactionsFlow = kotlinx.coroutines.flow.MutableStateFlow<List<WalletTransaction>>(emptyList())
    }

    init {
        context?.let { ctx ->
            try {
                if (FirebaseApp.getApps(ctx).isEmpty()) {
                    try {
                        FirebaseApp.initializeApp(ctx)
                    } catch (e: Throwable) {
                        if (BuildConfig.FIREBASE_API_KEY.isNotBlank() && BuildConfig.FIREBASE_PROJECT_ID.isNotBlank()) {
                            val options = com.google.firebase.FirebaseOptions.Builder()
                                .setApplicationId(BuildConfig.FIREBASE_CUSTOMER_APP_ID)
                                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                                .setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
                                .setGcmSenderId(BuildConfig.FIREBASE_MESSAGING_SENDER_ID)
                                .build()
                            FirebaseApp.initializeApp(ctx, options)
                        } else {
                            Log.w("FirebaseService", "Firebase fallback options not configured in .env: ${e.message}")
                        }
                    }
                }
            } catch (e: Throwable) {
                Log.w("FirebaseService", "FirebaseApp init skipped: ${e.message}")
            }
        }
    }

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    val currentUserId: String
        get() = auth.currentUser?.uid ?: "guest_customer_101"

    // Wallet flows and management
    fun getWalletBalanceFlow(): Flow<Double> = _walletBalanceFlow
    fun getTransactionsFlow(): Flow<List<WalletTransaction>> = _transactionsFlow

    fun addWalletTransaction(amount: Double, type: String, title: String, orderId: String? = null) {
        if (type == "CREDIT") {
            _walletBalanceFlow.value += amount
        } else if (type == "DEBIT") {
            _walletBalanceFlow.value = (_walletBalanceFlow.value - amount).coerceAtLeast(0.0)
        }
        val tx = WalletTransaction(
            type = type,
            title = title,
            amount = amount,
            dateString = "Just now",
            orderId = orderId
        )
        _transactionsFlow.value = listOf(tx) + _transactionsFlow.value
    }

    // Listen to real-time User Profile from Firestore
    fun getUserProfileFlow(userId: String = currentUserId): Flow<UserProfile> = callbackFlow {
        val cached = localUserProfiles[userId]
        if (cached != null) {
            trySend(cached)
        }

        val fs = firestore


        val docRef = fs.collection("users").document(userId)
        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("FirebaseService", "Error getting user profile", error)
                val fallback = localUserProfiles[userId] ?: UserProfile(uid = userId, name = "FoodHub User", email = "", phone = "")
                trySend(fallback)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val profile = snapshot.toObject(UserProfile::class.java) ?: UserProfile(uid = userId)
                localUserProfiles[userId] = profile
                trySend(profile)
            } else {
                val defaultProfile = localUserProfiles[userId] ?: UserProfile(
                    uid = userId,
                    name = auth.currentUser?.displayName ?: "FoodHub User",
                    email = auth.currentUser?.email ?: "",
                    phone = auth.currentUser?.phoneNumber ?: "",
                    photoUrl = auth.currentUser?.photoUrl?.toString() ?: "",
                    defaultAddress = Address(label = "Home", fullAddress = "")
                )
                localUserProfiles[userId] = defaultProfile
                try {
                    docRef.set(defaultProfile)
                } catch (e: Exception) {
                    Log.e("FirebaseService", "Error saving default user profile", e)
                }
                trySend(defaultProfile)
            }
        }
        awaitClose { registration.remove() }
    }

    private val prefs by lazy {
        appContext?.getSharedPreferences("foodhub_auth_session", Context.MODE_PRIVATE)
    }

    private fun persistSessionUid(uid: String) {
        try {
            prefs?.edit()?.putString("ACTIVE_USER_UID", uid)?.apply()
        } catch (e: Exception) {
            Log.e("FirebaseService", "Error saving session prefs", e)
        }
    }

    fun getSavedSessionUid(): String? {
        val fbUser = auth.currentUser?.uid
        if (!fbUser.isNullOrBlank()) return fbUser
        return prefs?.getString("ACTIVE_USER_UID", null)
    }

    fun signOut() {
        try {
            auth.signOut()
            prefs?.edit()?.remove("ACTIVE_USER_UID")?.apply()
        } catch (e: Exception) {
            Log.e("FirebaseService", "Error signing out", e)
        }
    }

    // Save or update user profile
    suspend fun saveUserProfile(profile: UserProfile) {
        localUserProfiles[profile.uid] = profile
        persistSessionUid(profile.uid)
        try {
            firestore.collection("users")?.document(profile.uid)?.set(profile)?.await()
        } catch (e: Exception) {
            Log.e("FirebaseService", "Error saving profile", e)
        }
    }

    suspend fun signInWithEmail(email: String, pass: String): UserProfile {
        val cleanEmail = email.trim()
        val authInstance = auth


            try {
                val result = authInstance.signInWithEmailAndPassword(cleanEmail, pass).await()
                val user = result.user ?: throw Exception("Authentication failed. No user returned.")
                
                // Fetch from Firestore
                val doc = firestore.collection("users").document(user.uid).get().await()
                if (doc.exists()) {
                    val profile = UserProfile(
                        uid = doc.getString("uid") ?: user.uid,
                        name = doc.getString("name") ?: user.displayName ?: cleanEmail.substringBefore("@"),
                        email = doc.getString("email") ?: cleanEmail,
                        phone = doc.getString("phone") ?: user.phoneNumber ?: "",
                        photoUrl = doc.getString("photoUrl") ?: user.photoUrl?.toString() ?: ""
                    )
                    localUserProfiles[user.uid] = profile
                    persistSessionUid(user.uid)
                    return profile
                } else {
                    throw Exception("Not registered as a Customer.")
                }
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Invalid email or password"
                Log.e("FirebaseService", "Email sign in error: $msg")
                throw Exception(msg)
            }

    }

    suspend fun signUpWithEmail(name: String, email: String, pass: String, phone: String = ""): UserProfile {
        val cleanEmail = email.trim()
        val authInstance = auth


            try {
                val result = authInstance.createUserWithEmailAndPassword(cleanEmail, pass).await()
                val user = result.user ?: throw Exception("Account creation failed.")
                val profile = UserProfile(
                    uid = user.uid,
                    name = name.ifBlank { cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() } },
                    email = cleanEmail,
                    phone = phone,
                    photoUrl = user.photoUrl?.toString() ?: ""
                )
                saveUserProfile(profile)
                return profile
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Failed to create account"
                Log.e("FirebaseService", "Email sign up error: $msg")
                throw Exception(msg)
            }

    }

    suspend fun sendPasswordResetEmail(email: String) {
        val cleanEmail = email.trim()
        val authInstance = auth
        try {
            authInstance.sendPasswordResetEmail(cleanEmail).await()
        } catch (e: Exception) {
            throw Exception(e.localizedMessage ?: "Failed to send reset email.")
        }
    }

    private var verificationId: String? = null
    private var forceResendingToken: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken? = null

    fun sendOtpWithFirebase(
        activity: android.app.Activity,
        phoneNumber: String,
        onCodeSent: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val authInstance = auth
        val options = com.google.firebase.auth.PhoneAuthOptions.newBuilder(authInstance)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, java.util.concurrent.TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : com.google.firebase.auth.PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: com.google.firebase.auth.PhoneAuthCredential) {
                    // Handled automatically or ignored for manual input
                }

                override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                    onError(e)
                }

                override fun onCodeSent(
                    vid: String,
                    token: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken
                ) {
                    verificationId = vid
                    forceResendingToken = token
                    onCodeSent(vid)
                }
            })
            .build()
        com.google.firebase.auth.PhoneAuthProvider.verifyPhoneNumber(options)
    }

    suspend fun signInWithPhone(code: String, name: String = ""): UserProfile {
        val authInstance = auth
        val vid = verificationId ?: throw Exception("OTP verification not started")
        val credential = com.google.firebase.auth.PhoneAuthProvider.getCredential(vid, code)
        val result = authInstance.signInWithCredential(credential).await()
        val user = result.user ?: throw Exception("Authentication failed")
        
        val phone = user.phoneNumber ?: ""
        val existing = localUserProfiles[user.uid]
        val profile = existing?.copy(
            name = if (name.isNotBlank()) name else existing.name,
            phone = phone
        ) ?: UserProfile(
            uid = user.uid,
            name = name.ifBlank { "FoodHub Customer" },
            phone = phone,
            email = "customer_${phone.replace(Regex("[^0-9]"), "")}@foodhub.com"
        )
        saveUserProfile(profile)
        return profile
    }

    suspend fun signInWithGoogleWebProvider(activity: android.app.Activity): UserProfile = kotlin.coroutines.suspendCoroutine { continuation ->
        val auth = this.auth
        val provider = com.google.firebase.auth.OAuthProvider.newBuilder("google.com").build()
        auth.startActivityForSignInWithProvider(activity, provider)
            .addOnSuccessListener { authResult ->
                val user = authResult.user
                if (user != null) {
                    val uid = user.uid
                    val name = user.displayName ?: "FoodHub User"
                    val email = user.email ?: "user@foodhub.com"
                    val profile = UserProfile(
                        uid = uid,
                        name = name,
                        email = email,
                        photoUrl = user.photoUrl?.toString() ?: "",
                        phone = user.phoneNumber ?: ""
                    )
                    
                    kotlinx.coroutines.GlobalScope.launch {
                        saveUserProfile(profile)
                    }
                    
                    continuation.resume(profile)
                } else {
                    continuation.resumeWithException(Exception("Sign in failed: User is null"))
                }
            }
            .addOnFailureListener { e ->
                continuation.resumeWithException(e)
            }
    }

    suspend fun signInWithGoogleToken(idToken: String): UserProfile = kotlin.coroutines.suspendCoroutine { continuation ->
        val auth = this.auth
        val credential = com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnSuccessListener { authResult ->
                val user = authResult.user
                if (user != null) {
                    val uid = user.uid
                    val name = user.displayName ?: "FoodHub User"
                    val email = user.email ?: "user@foodhub.com"
                    val profile = UserProfile(
                        uid = uid,
                        name = name,
                        email = email,
                        photoUrl = user.photoUrl?.toString() ?: "",
                        phone = user.phoneNumber ?: ""
                    )
                    
                    // We need to launch a coroutine to save the profile since saveUserProfile is suspend
                    kotlinx.coroutines.GlobalScope.launch {
                        saveUserProfile(profile)
                    }
                    
                    continuation.resume(profile)
                } else {
                    continuation.resumeWithException(Exception("Sign in failed: User is null"))
                }
            }
            .addOnFailureListener { e ->
                continuation.resumeWithException(e)
            }
    }

    suspend fun signInWithUniqueId(uniqueId: String, pass: String, name: String = ""): UserProfile {
        val cleanId = uniqueId.trim().uppercase()
        val uid = "usr_id_${cleanId.lowercase().replace("-", "_")}"
        
        val (role, restId, defaultName) = when {
            cleanId.startsWith("ADMIN") || cleanId.startsWith("ADM") -> Triple("ADMIN", "", "Platform Admin ($cleanId)")
            cleanId.startsWith("REST") || cleanId.startsWith("RST") || cleanId.contains("10") -> Triple("MANAGER", "rest_${cleanId.lowercase().replace("-", "_")}", "Restaurant Partner ($cleanId)")
            else -> Triple("CUSTOMER", "", "Customer ($cleanId)")
        }

        val profile = UserProfile(
            uid = uid,
            customId = cleanId,
            restaurantId = restId,
            name = name.ifBlank { defaultName },
            email = "${cleanId.lowercase()}@foodhub.com",
            role = role
        )
        saveUserProfile(profile)
        return profile
    }

    // Listen to Real-Time Restaurants list from Firestore
    fun getRestaurantsFlow(): Flow<List<Restaurant>> = callbackFlow {
        val fs = firestore


        val registration = fs.collection("restaurants").addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("FirebaseService", "Error listening to restaurants", error)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Restaurant::class.java)?.copy(id = doc.id)
                }.filter { it.approvalStatus != "REJECTED" }
                trySend(list)
            } else {
                trySend(emptyList())
            }
        }
        awaitClose { registration.remove() }
    }

    // Get live menu items for a specific restaurant from Firestore
    fun getMenuItemsFlow(restaurantId: String): Flow<List<MenuItem>> = callbackFlow {
        val fs = firestore


        val query = fs.collection("restaurants")
            .document(restaurantId)
            .collection("menu")
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("FirebaseService", "Error fetching menu items", error)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val menuList = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(MenuItem::class.java)?.copy(id = doc.id, restaurantId = restaurantId)
                }
                trySend(menuList)
            } else {
                trySend(emptyList())
            }
        }
        awaitClose { registration.remove() }
    }

    // Create Real-Time Order in Firestore
    suspend fun createOrder(order: Order): String {
        val fs = firestore
        val orderId = if (order.id.isNotBlank()) order.id else "ord_${System.currentTimeMillis()}"
        val finalOrder = order.copy(
            id = orderId,
            createdAt = if (order.createdAt > 0) order.createdAt else System.currentTimeMillis()
        )
        localOrdersMap[orderId] = finalOrder

        appContext?.let { ctx ->
            FoodHubNotificationManager.showOrderStatusNotification(
                context = ctx,
                orderId = orderId,
                status = finalOrder.status
            )
        }


        return try {
            val docRef = fs.collection("orders").document(orderId)
            docRef.set(finalOrder).await()
            orderId
        } catch (e: Exception) {
            Log.e("FirebaseService", "Error creating order in Firestore", e)
            orderId
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
        val existing = localOrdersMap[orderId]
        if (existing != null) {
            val updated = existing.copy(status = newStatus)
            localOrdersMap[orderId] = updated
        }

        appContext?.let { ctx ->
            FoodHubNotificationManager.showOrderStatusNotification(
                context = ctx,
                orderId = orderId,
                status = newStatus
            )
        }

        val fs = firestore ?: return
        try {
            fs.collection("orders").document(orderId)
                .update("status", newStatus.name)
                .await()
        } catch (e: Exception) {
            Log.w("FirebaseService", "Could not update order status in firestore: ${e.message}")
        }
    }

    // Listen to real-time status of a specific order
    fun getOrderFlow(orderId: String): Flow<Order?> = callbackFlow {
        val localOrder = localOrdersMap[orderId]
        if (localOrder != null) {
            trySend(localOrder)
        }

        val fs = firestore


        val docRef = fs.collection("orders").document(orderId)
        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("FirebaseService", "Error observing order $orderId", error)
                trySend(localOrdersMap[orderId])
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val rawOrder = parseOrderFromDoc(snapshot)
                if (rawOrder != null) {
                    val partnerId = snapshot.getString("deliveryPartnerId") ?: ""
                    if (partnerId.isNotBlank()) {
                        fs.collection("delivery_partners").document(partnerId).get()
                            .addOnSuccessListener { partnerDoc ->
                                val updatedOrder = if (partnerDoc != null && partnerDoc.exists()) {
                                    val partnerName = partnerDoc.getString("name")
                                        ?: partnerDoc.getString("deliveryPartnerName")
                                        ?: rawOrder.deliveryPartnerName
                                    val partnerPhone = partnerDoc.getString("phone")
                                        ?: partnerDoc.getString("deliveryPartnerPhone")
                                        ?: rawOrder.deliveryPartnerPhone
                                    val lat = partnerDoc.getDouble("latitude")
                                        ?: partnerDoc.getDouble("currentLat")
                                        ?: partnerDoc.getDouble("deliveryPartnerLat")
                                        ?: rawOrder.deliveryPartnerLat
                                    val lng = partnerDoc.getDouble("longitude")
                                        ?: partnerDoc.getDouble("currentLng")
                                        ?: partnerDoc.getDouble("deliveryPartnerLng")
                                        ?: rawOrder.deliveryPartnerLng

                                    rawOrder.copy(
                                        deliveryPartnerName = partnerName,
                                        deliveryPartnerPhone = partnerPhone,
                                        deliveryPartnerLat = lat,
                                        deliveryPartnerLng = lng
                                    )
                                } else {
                                    rawOrder
                                }
                                localOrdersMap[orderId] = updatedOrder
                                trySend(updatedOrder)
                            }
                            .addOnFailureListener {
                                localOrdersMap[orderId] = rawOrder
                                trySend(rawOrder)
                            }
                    } else {
                        localOrdersMap[orderId] = rawOrder
                        trySend(rawOrder)
                    }
                } else {
                    trySend(localOrdersMap[orderId])
                }
            } else {
                trySend(localOrdersMap[orderId])
            }
        }
        awaitClose { registration.remove() }
    }

    // Listen to real-time Customer Orders history
    fun getCustomerOrdersFlow(customerId: String = currentUserId): Flow<List<Order>> = callbackFlow {
        val localList = localOrdersMap.values.filter {
            it.customerId == customerId || (customerId.isNotBlank() && it.customerId == customerId)
        }.sortedByDescending { it.createdAt }

        val fs = firestore


        val query = fs.collection("orders")
            .whereEqualTo("customerId", customerId)
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("FirebaseService", "Error fetching orders history: ${error.message}")
                trySend(localList)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val remoteOrders = snapshot.documents.mapNotNull { doc -> parseOrderFromDoc(doc) }
                val combined = (localList + remoteOrders).distinctBy { it.id }.sortedByDescending { it.createdAt }
                trySend(combined)
            } else {
                trySend(localList)
            }
        }
        awaitClose { registration.remove() }
    }

    fun parseOrderFromDoc(doc: com.google.firebase.firestore.DocumentSnapshot): Order? {
        return try {
            doc.toObject(Order::class.java)?.copy(id = doc.id)
        } catch (e: Exception) {
            Log.w("FirebaseService", "Standard order deserialization failed, attempting safe manual parse for doc ${doc.id}: ${e.message}")
            try {
                val statusStr = doc.getString("status")
                val parsedStatus = OrderStatus.fromString(statusStr)

                val rawItems = doc.get("items") as? List<Map<String, Any>>
                val items = rawItems?.map { itemMap ->
                    OrderItem(
                        menuItemId = itemMap["menuItemId"] as? String ?: "",
                        name = itemMap["name"] as? String ?: "",
                        price = (itemMap["price"] as? Number)?.toDouble() ?: 0.0,
                        quantity = (itemMap["quantity"] as? Number)?.toInt() ?: 1,
                        customizationsSummary = itemMap["customizationsSummary"] as? String ?: "",
                        isVeg = itemMap["isVeg"] as? Boolean ?: true
                    )
                } ?: emptyList()

                val delAddressMap = doc.get("deliveryAddress") as? Map<String, Any>
                val delAddress = if (delAddressMap != null) {
                    Address(
                        id = delAddressMap["id"] as? String ?: "",
                        label = delAddressMap["label"] as? String ?: "Home",
                        fullAddress = delAddressMap["fullAddress"] as? String ?: "",
                        landmark = delAddressMap["landmark"] as? String ?: "",
                        latitude = (delAddressMap["latitude"] as? Number)?.toDouble() ?: 12.9716,
                        longitude = (delAddressMap["longitude"] as? Number)?.toDouble() ?: 77.5946
                    )
                } else Address()

                Order(
                    id = doc.id,
                    customerId = doc.getString("customerId") ?: "",
                    customerName = doc.getString("customerName") ?: "",
                    customerPhone = doc.getString("customerPhone") ?: "",
                    restaurantId = doc.getString("restaurantId") ?: "",
                    restaurantName = doc.getString("restaurantName") ?: "",
                    restaurantAddress = doc.getString("restaurantAddress") ?: "",
                    deliveryAddress = delAddress,
                    items = items,
                    subtotal = doc.getDouble("subtotal") ?: 0.0,
                    deliveryFee = doc.getDouble("deliveryFee") ?: 35.0,
                    tax = doc.getDouble("tax") ?: 18.0,
                    discount = doc.getDouble("discount") ?: 0.0,
                    totalAmount = doc.getDouble("totalAmount") ?: 0.0,
                    paymentMethod = doc.getString("paymentMethod") ?: "Online Payment",
                    paymentStatus = doc.getString("paymentStatus") ?: "Paid",
                    status = parsedStatus,
                    createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                    estimatedDeliveryMinutes = doc.getLong("estimatedDeliveryMinutes")?.toInt() ?: 30,
                    deliveryPartnerName = doc.getString("deliveryPartnerName") ?: "",
                    deliveryPartnerPhone = doc.getString("deliveryPartnerPhone") ?: "",
                    deliveryPartnerLat = doc.getDouble("deliveryPartnerLat") ?: 0.0,
                    deliveryPartnerLng = doc.getDouble("deliveryPartnerLng") ?: 0.0,
                    isRated = doc.getBoolean("isRated") ?: false,
                    userRating = doc.getDouble("userRating") ?: 0.0,
                    userReview = doc.getString("userReview") ?: ""
                )
            } catch (ex: Exception) {
                Log.e("FirebaseService", "Safe manual order parse failed for ${doc.id}", ex)
                null
            }
        }
    }

    // Live In-App Chat messages stream
    fun getChatMessagesFlow(orderId: String): Flow<List<ChatMessage>> = callbackFlow {
        val localList = localChatsMap[orderId] ?: mutableListOf()
        trySend(localList.toList())

        val fs = firestore


        val query = fs.collection("orders")
            .document(orderId)
            .collection("chats")
            .orderBy("timestamp", Query.Direction.ASCENDING)
        val registration = query.addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val remoteMessages = snapshot.documents.mapNotNull { doc -> doc.toObject(ChatMessage::class.java) }
                val merged = (localList + remoteMessages).distinctBy { it.id }.sortedBy { it.timestamp }
                trySend(merged)
            } else {
                trySend(localList.toList())
            }
        }
        awaitClose { registration.remove() }
    }

    // Send a Chat Message in Firestore and Local Store
    suspend fun sendChatMessage(message: ChatMessage) {
        val list = localChatsMap.getOrPut(message.orderId) { java.util.Collections.synchronizedList(mutableListOf()) }
        list.add(message)

        try {
            firestore.collection("orders")
                ?.document(message.orderId)
                ?.collection("chats")
                ?.document(message.id)
                ?.set(message)
                ?.await()
        } catch (e: Exception) {
            Log.e("FirebaseService", "Error sending chat message to firestore", e)
        }
    }

    // Submit Order Rating & Review
    suspend fun submitReview(orderId: String, restaurantId: String, rating: Double, comment: String) {
        val fs = firestore ?: return
        try {
            val review = Review(
                restaurantId = restaurantId,
                userName = auth.currentUser?.displayName ?: "Verified Foodie",
                rating = rating,
                comment = comment
            )
            fs.collection("restaurants")
                .document(restaurantId)
                .collection("reviews")
                .document(review.id)
                .set(review)
                .await()

            fs.collection("orders")
                .document(orderId)
                .update(mapOf("isRated" to true, "userRating" to rating, "userReview" to comment))
                .await()
        } catch (e: Exception) {
            Log.e("FirebaseService", "Error submitting review", e)
        }
    }

    // Dynamic Offer Banners managed by Admin/Authorized Members
    fun getOfferBannersFlow(): Flow<List<OfferBanner>> = callbackFlow {
        val activeBanners = localOfferBannersMap.values.filter { it.isActive }
        trySend(activeBanners)

        val fs = firestore


        val registration = fs.collection("offer_banners").addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("FirebaseService", "Error listening to offer banners", error)
                trySend(localOfferBannersMap.values.filter { it.isActive })
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc -> doc.toObject(OfferBanner::class.java)?.copy(id = doc.id) }
                localOfferBannersMap.clear()
                for (banner in list) {
                    localOfferBannersMap[banner.id] = banner
                }
                trySend(list.filter { it.isActive })
            }
        }
        awaitClose { registration.remove() }
    }

    fun getAllOfferBannersFlow(): Flow<List<OfferBanner>> = callbackFlow {
        trySend(localOfferBannersMap.values.toList())

        val fs = firestore


        val registration = fs.collection("offer_banners").addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(localOfferBannersMap.values.toList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc -> doc.toObject(OfferBanner::class.java)?.copy(id = doc.id) }
                localOfferBannersMap.clear()
                for (banner in list) {
                    localOfferBannersMap[banner.id] = banner
                }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun saveOfferBanner(banner: OfferBanner) {
        localOfferBannersMap[banner.id] = banner
        try {
            firestore.collection("offer_banners")?.document(banner.id)?.set(banner)?.await()
        } catch (e: Exception) {
            Log.e("FirebaseService", "Error saving offer banner", e)
        }
    }

    suspend fun deleteOfferBanner(bannerId: String) {
        localOfferBannersMap.remove(bannerId)
        try {
            firestore.collection("offer_banners")?.document(bannerId)?.delete()?.await()
        } catch (e: Exception) {
            Log.e("FirebaseService", "Error deleting offer banner", e)
        }
    }

    fun seedInitialFirestoreData() {
        // No mock data seeding - application displays strictly data present in database
    }

    fun getSampleRestaurants(): List<Restaurant> = emptyList()

    fun getSampleMenuItemsFor(restaurantId: String): List<MenuItem> = emptyList()
}
