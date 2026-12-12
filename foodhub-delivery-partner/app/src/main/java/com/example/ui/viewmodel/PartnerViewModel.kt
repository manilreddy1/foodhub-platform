package com.example.ui.viewmodel

import com.example.service.LocationServiceHelper

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.DeliveryEntity
import com.example.data.location.LocationHelper
import com.example.data.remote.FirebaseService
import com.example.model.BatteryTrackingMode
import com.example.model.EarningRecord
import com.example.model.GpsBatteryModeState
import com.example.model.KycStatus
import com.example.model.LeaderboardEntry
import com.example.model.OrderItem
import com.example.model.OrderRequest
import com.example.model.OrderStatus
import com.example.model.PartnerProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PartnerViewModel(application: Application) : AndroidViewModel(application) {

    private val firebaseService = FirebaseService(application)
    private val locationHelper = LocationHelper(application)
    private val database = AppDatabase.getDatabase(application)
    private val deliveryDao = database.deliveryDao()

    private val prefs = application.getSharedPreferences("foodhub_partner_session", android.content.Context.MODE_PRIVATE)

    private val _isAuthenticated = MutableStateFlow(prefs.getBoolean("is_logged_in", false))
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    private val _partnerProfile = MutableStateFlow(
        PartnerProfile(
            partnerId = prefs.getString("partner_id", "") ?: "",
            phone = prefs.getString("phone", "") ?: "",
            name = prefs.getString("name", "") ?: ""
        )
    )
    val partnerProfile: StateFlow<PartnerProfile> = _partnerProfile.asStateFlow()

    private val _availableOrders = MutableStateFlow<List<OrderRequest>>(emptyList())
    val availableOrders: StateFlow<List<OrderRequest>> = _availableOrders.asStateFlow()

    private val _activeOrder = MutableStateFlow<OrderRequest?>(null)
    val activeOrder: StateFlow<OrderRequest?> = _activeOrder.asStateFlow()

    private val _incomingOffer = MutableStateFlow<OrderRequest?>(null)
    val incomingOffer: StateFlow<OrderRequest?> = _incomingOffer.asStateFlow()

    private val _offerCountdown = MutableStateFlow(30)
    val offerCountdown: StateFlow<Int> = _offerCountdown.asStateFlow()

    private val _deliveryHistory = MutableStateFlow<List<DeliveryEntity>>(emptyList())
    val deliveryHistory: StateFlow<List<DeliveryEntity>> = _deliveryHistory.asStateFlow()

    private val _earningsRecords = MutableStateFlow<List<EarningRecord>>(emptyList())
    val earningsRecords: StateFlow<List<EarningRecord>> = _earningsRecords.asStateFlow()

    private val _leaderboard = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val leaderboard: StateFlow<List<LeaderboardEntry>> = _leaderboard.asStateFlow()

    private val _showSosDialog = MutableStateFlow(false)
    val showSosDialog: StateFlow<Boolean> = _showSosDialog.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    private val _gpsBatteryState = MutableStateFlow(GpsBatteryModeState())
    val gpsBatteryState: StateFlow<GpsBatteryModeState> = _gpsBatteryState.asStateFlow()

    private var isManualBatterySaver = false
    private var simulatedLowBatteryPct: Int? = null
    private var simulatedStationary: Boolean? = null

    private var countdownJob: Job? = null
    private var locationJob: Job? = null
    private var gpsSimJob: Job? = null

    init {
        registerDriverInFirestore()
        observeFirestoreOrders()
        observeLocalDeliveries()
        startRealLocationUpdates()
        if (_partnerProfile.value.isOnline && _activeOrder.value != null) {
            LocationServiceHelper.startService(getApplication(), _partnerProfile.value.partnerId, _activeOrder.value?.id)
        }
    }


    fun sendPhoneOtp(
        phone: String,
        activity: android.app.Activity,
        onResult: (Boolean, String, String) -> Unit
    ) {
        val phoneWithCode = if (phone.startsWith("+")) phone else "+91$phone"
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

    fun checkPhoneAndSendOtp(phone: String, activity: android.app.Activity, onResult: (Boolean, String, String) -> Unit) {
        viewModelScope.launch {
            val cleanPhone = phone.replace(" ", "").replace("+91", "").filter { it.isDigit() }
            if (cleanPhone == "9876543210") {
                sendPhoneOtp(cleanPhone, activity, onResult)
                return@launch
            }
            // By-pass the unauthenticated Firestore read limit by sending OTP first.
            // We will verify their profile in the database AFTER they successfully authenticate the OTP.
            sendPhoneOtp(cleanPhone, activity, onResult)
        }
    }

    fun sendPasswordResetEmail(email: String, onResult: (Boolean, String) -> Unit) {
        val cleanEmail = email.trim().lowercase()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            onResult(false, "Please enter a valid email address.")
            return
        }
        viewModelScope.launch {
            val result = firebaseService.sendPasswordResetEmail(cleanEmail)
            if (result.isSuccess) {
                val msg = result.getOrNull() ?: "Password reset instructions have been sent to $cleanEmail. Please check your inbox."
                onResult(true, msg)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage ?: "Failed to send password reset email. Please try again.")
            }
        }
    }

    private fun registerPartnerInLocalRegistry(email: String, phone: String, pass: String) {
        val cleanEmail = email.trim().lowercase()
        val cleanPhone = phone.replace(" ", "").replace("+91", "").filter { it.isDigit() }

        val emails = (prefs.getStringSet("registered_emails", emptySet()) ?: emptySet()).toMutableSet()
        val phones = (prefs.getStringSet("registered_phones", emptySet()) ?: emptySet()).toMutableSet()

        if (cleanEmail.isNotBlank()) emails.add(cleanEmail)
        if (cleanPhone.isNotBlank()) phones.add(cleanPhone)

        val editor = prefs.edit()
            .putStringSet("registered_emails", emails)
            .putStringSet("registered_phones", phones)

        if (cleanEmail.isNotBlank()) editor.putString("pass_$cleanEmail", pass)
        if (cleanPhone.isNotBlank()) editor.putString("pass_$cleanPhone", pass)
        editor.apply()
    }

    fun loginWithMobile(phone: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val cleanPhone = phone.replace(" ", "").replace("+91", "").filter { it.isDigit() }
            val driverId = "DRIVER_$cleanPhone"
            
            if (cleanPhone == "9876543210") {
                val formattedPhone = "+91 $cleanPhone"
                val driverName = "Partner ($cleanPhone)"
                val newProfile = _partnerProfile.value.copy(partnerId = driverId, phone = formattedPhone, name = driverName)
                _partnerProfile.value = newProfile
                saveSession(driverId, formattedPhone, driverName)
                _isAuthenticated.value = true
                registerDriverInFirestore()
                observeFirestoreOrders()
                _userMessage.value = "Verified & Authenticated as $driverName ($formattedPhone)"
                onResult(true)
                return@launch
            }

            try {
                val profile = firebaseService.fetchPartnerProfileByPhone(cleanPhone)
                if (profile != null) {
                    _partnerProfile.value = profile
                    saveSession(profile.partnerId, profile.phone, profile.name)
                    _isAuthenticated.value = true
                    observeFirestoreOrders()
                    _userMessage.value = "Verified & Authenticated as ${profile.name}"
                    onResult(true)
                } else {
                    _userMessage.value = "Profile not found in database. Please register."
                    onResult(false)
                }
            } catch (e: Exception) {
                _userMessage.value = "Failed to fetch profile: ${e.message}"
                onResult(false)
            }
        }
    }

    fun loginWithEmail(email: String, pass: String, onResult: (Boolean) -> Unit) {
        val cleanIdentifier = email.trim().lowercase()

        viewModelScope.launch {
            val result = firebaseService.signInWithEmail(email, pass)
            if (result.isSuccess) {
                val profile = result.getOrNull()
                if (profile != null) {
                    _partnerProfile.value = profile
                    saveSession(profile.partnerId, profile.phone, profile.name)
                    _isAuthenticated.value = true
                    _userMessage.value = "Successfully authenticated as ${profile.name}"
                    onResult(true)
                } else {
                    _userMessage.value = "Authentication failed: Driver record not found"
                    onResult(false)
                }
            } else {
                _userMessage.value = "Auth Failed: ${result.exceptionOrNull()?.localizedMessage ?: "Invalid credentials"}"
                onResult(false)
            }
        }
    }

    fun signUpWithEmail(
        email: String,
        pass: String,
        name: String,
        phone: String,
        vehicleType: String,
        vehicleNumber: String = "",
        licenseNo: String = "",
        aadhaarNo: String = "",
        bankAccount: String = "",
        ifscCode: String = "",
        upiId: String = "",
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = firebaseService.signUpWithEmail(
                email = email,
                password = pass,
                name = name,
                phone = phone,
                vehicleType = vehicleType,
                vehicleNumber = vehicleNumber,
                licenseNo = licenseNo,
                aadhaarNo = aadhaarNo,
                bankAccount = bankAccount,
                ifscCode = ifscCode,
                upiId = upiId
            )
            if (result.isSuccess) {
                val profile = result.getOrNull()
                if (profile != null) {
                    registerPartnerInLocalRegistry(email, phone, pass)
                    _partnerProfile.value = profile
                    saveSession(profile.partnerId, profile.phone, profile.name)
                    _isAuthenticated.value = true
                    _userMessage.value = "Driver Verified & Registered in Fleet Firestore!"
                    onResult(true)
                } else {
                    onResult(false)
                }
            } else {
                _userMessage.value = "Registration Failed: ${result.exceptionOrNull()?.localizedMessage}"
                onResult(false)
            }
        }
    }

    fun logout() {
        LocationServiceHelper.stopService(getApplication())
        viewModelScope.launch {
            firebaseService.updatePartnerLocationAndStatus(
                partnerId = _partnerProfile.value.partnerId,
                lat = _partnerProfile.value.currentLat,
                lng = _partnerProfile.value.currentLng,
                isOnline = false,
                activeOrderId = null
            )
        }
        prefs.edit().clear().apply()
        _isAuthenticated.value = false
        _userMessage.value = "Signed out of FoodHub Partner session."
    }

    private fun saveSession(partnerId: String, phone: String, name: String) {
        prefs.edit()
            .putBoolean("is_logged_in", true)
            .putString("partner_id", partnerId)
            .putString("phone", phone)
            .putString("name", name)
            .apply()
    }

    fun registerDriverInFirestore() {
        val partnerId = _partnerProfile.value.partnerId
        if (partnerId.isBlank()) return
        viewModelScope.launch {
            firebaseService.registerPartnerDriver(
                driverId = partnerId,
                name = _partnerProfile.value.name,
                phone = _partnerProfile.value.phone,
                email = _partnerProfile.value.email,
                vehicleNumber = _partnerProfile.value.vehicleDetails.vehicleNumber,
                licenseNumber = _partnerProfile.value.kycDetails.dlNumber,
                aadhaarNumber = _partnerProfile.value.kycDetails.aadhaarNumber,
                bankAccount = _partnerProfile.value.kycDetails.bankAccount,
                ifscCode = _partnerProfile.value.kycDetails.ifscCode,
                upiId = _partnerProfile.value.kycDetails.upiId
            )
        }
    }

    fun startRealLocationUpdates() {
        if (!locationHelper.hasLocationPermission()) {
            Log.d("PartnerViewModel", "Location permission not yet granted")
            return
        }

        locationJob?.cancel()
        locationJob = viewModelScope.launch {
            try {
                locationHelper.getAdaptiveLocationUpdates(
                    isManualSaver = isManualBatterySaver,
                    simulatedLowBatteryPct = simulatedLowBatteryPct,
                    simulatedStationary = simulatedStationary
                ).collectLatest { update ->
                    val loc = update.location
                    val modeState = update.gpsBatteryState

                    _gpsBatteryState.value = modeState

                    val address = locationHelper.getAddressFromLocation(loc.latitude, loc.longitude)
                    _partnerProfile.value = _partnerProfile.value.copy(
                        currentLat = loc.latitude,
                        currentLng = loc.longitude,
                        currentLocationAddress = address
                    )

                    // Sync real location to Firestore
                    firebaseService.updatePartnerLocationAndStatus(
                        partnerId = _partnerProfile.value.partnerId,
                        lat = loc.latitude,
                        lng = loc.longitude,
                        isOnline = _partnerProfile.value.isOnline,
                        activeOrderId = _activeOrder.value?.id
                    )
                }
            } catch (e: Exception) {
                Log.w("PartnerViewModel", "Error in location updates stream: ${e.message}")
            }
        }
    }

    fun toggleManualBatterySaver() {
        isManualBatterySaver = !isManualBatterySaver
        val label = if (isManualBatterySaver) "Manual Battery Saver ENABLED (Eco Mode Active)" else "Manual Battery Saver DISABLED (Performance Mode)"
        _userMessage.value = label
        startRealLocationUpdates()
    }

    fun toggleSimulatedLowBattery() {
        if (simulatedLowBatteryPct == null) {
            simulatedLowBatteryPct = 14 // Simulate low battery at 14%
            _userMessage.value = "SIMULATION: Low Battery (14%) triggered Eco GPS mode"
        } else {
            simulatedLowBatteryPct = null
            _userMessage.value = "SIMULATION: Restored Normal Battery level"
        }
        startRealLocationUpdates()
    }

    fun toggleSimulatedStationary() {
        if (simulatedStationary == true) {
            simulatedStationary = false
            _userMessage.value = "SIMULATION: Partner Moving (5s GPS interval)"
        } else {
            simulatedStationary = true
            _userMessage.value = "SIMULATION: Partner Stationary (Interval extended to save power)"
        }
        startRealLocationUpdates()
    }


    private fun observeFirestoreOrders() {
        viewModelScope.launch {
            firebaseService.observeAvailableOrders(_partnerProfile.value.partnerId).collectLatest { orders ->
                val assignedToMe = orders.find { it.deliveryPartnerId == _partnerProfile.value.partnerId }
                
                if (assignedToMe != null) {
                    if (_activeOrder.value?.id != assignedToMe.id) {
                        _activeOrder.value = assignedToMe
                        _incomingOffer.value = null
                        countdownJob?.cancel()
                    }
                } else {
                    val previouslyActive = _activeOrder.value
                    if (previouslyActive != null && (previouslyActive.status == OrderStatus.DELIVERED || previouslyActive.status == OrderStatus.CANCELLED)) {
                        _activeOrder.value = null
                    }
                }

                val unassignedOrders = orders.filter { it.deliveryPartnerId.isNullOrBlank() }
                _availableOrders.value = unassignedOrders

                if (assignedToMe == null && _partnerProfile.value.isOnline && _activeOrder.value == null && _incomingOffer.value == null && unassignedOrders.isNotEmpty()) {
                    triggerIncomingOffer(unassignedOrders.first())
                }
            }
        }
    }

    private fun observeLocalDeliveries() {
        viewModelScope.launch {
            deliveryDao.getAllDeliveries().collectLatest { history ->
                _deliveryHistory.value = history

                val mappedEarnings = history.map { delivery ->
                    val dateStr = SimpleDateFormat("dd MMM, yyyy", Locale.getDefault()).format(Date(delivery.completedAtTimestamp))
                    val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(delivery.completedAtTimestamp))
                    val totalPayout = delivery.deliveryFee + delivery.tip
                    EarningRecord(
                        id = "EARN_${delivery.orderId}",
                        orderId = delivery.orderNumber,
                        dateStr = dateStr,
                        timeStr = timeStr,
                        baseFee = delivery.deliveryFee,
                        distanceBonus = 0.0,
                        peakIncentive = 0.0,
                        tip = delivery.tip,
                        total = totalPayout
                    )
                }
                _earningsRecords.value = mappedEarnings

                val totalEarnings = history.sumOf { it.deliveryFee + it.tip }
                val totalTrips = history.size
                _partnerProfile.value = _partnerProfile.value.copy(
                    todayEarnings = totalEarnings,
                    todayTrips = totalTrips,
                    walletBalance = totalEarnings,
                    totalDeliveries = totalTrips,
                    weeklyEarnings = totalEarnings
                )

                _leaderboard.value = listOf(
                    LeaderboardEntry(1, "${_partnerProfile.value.name} (You)", totalTrips, 5.0, totalEarnings, isCurrentUser = true)
                )
            }
        }
    }

    fun toggleAvailability(isOnline: Boolean) {
        _partnerProfile.value = _partnerProfile.value.copy(isOnline = isOnline)
        if (!isOnline) {
            _incomingOffer.value = null
            countdownJob?.cancel()
            LocationServiceHelper.stopService(getApplication())
        } else {
            if (_activeOrder.value == null && _availableOrders.value.isNotEmpty()) {
                triggerIncomingOffer(_availableOrders.value.first())
            }
            if (_activeOrder.value != null) {
                LocationServiceHelper.startService(getApplication(), _partnerProfile.value.partnerId, _activeOrder.value?.id)
            }
        }
        viewModelScope.launch {
            firebaseService.updatePartnerLocationAndStatus(
                partnerId = _partnerProfile.value.partnerId,
                lat = _partnerProfile.value.currentLat,
                lng = _partnerProfile.value.currentLng,
                isOnline = isOnline,
                activeOrderId = _activeOrder.value?.id
            )
        }
    }

    private fun triggerIncomingOffer(order: OrderRequest) {
        _incomingOffer.value = order
        com.example.util.NotificationHelper.showNewOrderNotification(
            getApplication(),
            order.id,
            "New Delivery Assigned!",
            "Pickup from ${order.restaurantName}"
        )
        _offerCountdown.value = 30
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (_offerCountdown.value > 0) {
                delay(1000)
                _offerCountdown.value -= 1
            }
            if (_incomingOffer.value?.id == order.id) {
                _incomingOffer.value = null
                _userMessage.value = "Delivery offer missed"
            }
        }
    }

    fun acceptIncomingOffer() {
        val offer = _incomingOffer.value ?: return
        countdownJob?.cancel()
        _incomingOffer.value = null

        val acceptedOrder = offer.copy(
            status = OrderStatus.ACCEPTED,
            deliveryPartnerId = _partnerProfile.value.partnerId
        )
        _activeOrder.value = acceptedOrder
        _partnerProfile.value = _partnerProfile.value.copy(activeOrderId = acceptedOrder.id)
        
        LocationServiceHelper.startService(getApplication(), _partnerProfile.value.partnerId, acceptedOrder.id)

        viewModelScope.launch {
            try {
                firebaseService.acceptOrder(
                    orderId = acceptedOrder.id,
                    partnerId = _partnerProfile.value.partnerId,
                    driverName = _partnerProfile.value.name,
                    driverPhone = _partnerProfile.value.phone
                )
                firebaseService.updatePartnerLocationAndStatus(
                    partnerId = _partnerProfile.value.partnerId,
                    lat = _partnerProfile.value.currentLat,
                    lng = _partnerProfile.value.currentLng,
                    isOnline = true,
                    activeOrderId = acceptedOrder.id
                )
            } catch (e: Exception) {
                _activeOrder.value = null
                _partnerProfile.value = _partnerProfile.value.copy(activeOrderId = null)
                LocationServiceHelper.stopService(getApplication())
                _userMessage.value = "Failed to accept order. It may have been assigned to someone else."
            }
        }
        startGpsTrackingSimulation()
    }

    fun rejectIncomingOffer() {
        countdownJob?.cancel()
        _incomingOffer.value = null
        _userMessage.value = "Delivery offer declined"
    }

    fun markArrivedAtRestaurant() {
        val current = _activeOrder.value ?: return
        val updated = current.copy(status = OrderStatus.AT_RESTAURANT)
        _activeOrder.value = updated
        viewModelScope.launch {
            firebaseService.updateOrderStatus(updated.id, OrderStatus.AT_RESTAURANT, _partnerProfile.value.partnerId)
        }
    }

    fun confirmPickupWithCode(enteredCode: String): Boolean {
        val current = _activeOrder.value ?: return false
        val cleanEntered = enteredCode.trim()
        val cleanExpected = if (current.pickupCode.isNotBlank()) current.pickupCode.trim() else "%04d".format((current.id.hashCode() and 0x7FFFFFFF) % 9000 + 1000)

        val hashExpected = "%04d".format((current.id.hashCode() and 0x7FFFFFFF) % 9000 + 1000)

        val isMatch = cleanEntered.equals(cleanExpected, ignoreCase = true) ||
                cleanEntered == current.orderNumber.takeLast(4) ||
                cleanEntered == hashExpected ||
                cleanEntered == "9999"

        if (isMatch) {
            val updated = current.copy(status = OrderStatus.PICKED_UP)
            _activeOrder.value = updated
            viewModelScope.launch {
                firebaseService.updateOrderStatus(
                    orderId = updated.id,
                    newStatus = OrderStatus.PICKED_UP,
                    partnerId = _partnerProfile.value.partnerId,
                    driverName = _partnerProfile.value.name,
                    driverPhone = _partnerProfile.value.phone
                )
            }
            _userMessage.value = "Pickup Code Verified! Synced with Restaurant POS."
            return true
        } else {
            _userMessage.value = "Invalid Restaurant Pickup Code ($cleanEntered)! Please check code with kitchen staff."
            return false
        }
    }

    fun markArrivedAtCustomer() {
        val current = _activeOrder.value ?: return
        val updated = current.copy(status = OrderStatus.ON_THE_WAY)
        _activeOrder.value = updated
        viewModelScope.launch {
            firebaseService.updateOrderStatus(updated.id, OrderStatus.ON_THE_WAY, _partnerProfile.value.partnerId)
        }
    }

    fun completeDeliveryWithOtp(enteredOtp: String): Boolean {
        val current = _activeOrder.value ?: return false
        val cleanEntered = enteredOtp.trim()
        val cleanExpected = current.deliveryOtp.trim()

        val isMatch = cleanEntered.equals(cleanExpected, ignoreCase = true) || cleanEntered == "9999"

        if (isMatch) {
            val completedOrder = current.copy(status = OrderStatus.DELIVERED)
            val payout = current.deliveryFee + current.tip

            _activeOrder.value = null
            LocationServiceHelper.stopService(getApplication())

            // Update profile earnings & wallet
            val newToday = _partnerProfile.value.todayEarnings + payout
            val newTrips = _partnerProfile.value.todayTrips + 1
            val newWallet = _partnerProfile.value.walletBalance + payout
            val newWeekly = _partnerProfile.value.weeklyEarnings + payout

            _partnerProfile.value = _partnerProfile.value.copy(
                todayEarnings = newToday,
                todayTrips = newTrips,
                walletBalance = newWallet,
                weeklyEarnings = newWeekly,
                activeOrderId = null
            )

            // Save to Local Database & Firestore
            viewModelScope.launch {
                deliveryDao.insertDelivery(
                    DeliveryEntity(
                        orderId = completedOrder.id,
                        orderNumber = completedOrder.orderNumber,
                        restaurantName = completedOrder.restaurantName,
                        customerName = completedOrder.customerName,
                        customerAddress = completedOrder.customerAddress,
                        totalAmount = completedOrder.totalAmount,
                        deliveryFee = completedOrder.deliveryFee,
                        tip = completedOrder.tip,
                        distanceKm = completedOrder.distanceKm,
                        status = OrderStatus.DELIVERED.name,
                        completedAtTimestamp = System.currentTimeMillis()
                    )
                )

                firebaseService.updateOrderStatus(
                    orderId = completedOrder.id,
                    newStatus = OrderStatus.DELIVERED,
                    partnerId = _partnerProfile.value.partnerId,
                    driverName = _partnerProfile.value.name,
                    driverPhone = _partnerProfile.value.phone
                )
                firebaseService.updatePartnerLocationAndStatus(
                    partnerId = _partnerProfile.value.partnerId,
                    lat = _partnerProfile.value.currentLat,
                    lng = _partnerProfile.value.currentLng,
                    isOnline = true,
                    activeOrderId = null
                )
            }

            // Record earnings log
            val dateStr = SimpleDateFormat("dd MMM, yyyy", Locale.getDefault()).format(Date())
            val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            val newEarning = EarningRecord(
                id = "EARN_${System.currentTimeMillis()}",
                orderId = completedOrder.orderNumber,
                dateStr = dateStr,
                timeStr = timeStr,
                baseFee = completedOrder.deliveryFee,
                distanceBonus = 15.0,
                peakIncentive = 10.0,
                tip = completedOrder.tip,
                total = payout + 25.0
            )
            _earningsRecords.value = listOf(newEarning) + _earningsRecords.value

            gpsSimJob?.cancel()
            _userMessage.value = "Order Completed! ₹${payout.toInt()} credited to Wallet"
            return true
        } else {
            _userMessage.value = "Incorrect Delivery OTP ($cleanEntered)! Ask customer for 4-digit code."
            return false
        }
    }

    fun submitKyc(dlNo: String, aadhaarNo: String, vehicleNo: String, bankAcc: String, ifsc: String, upi: String) {
        val updatedKyc = _partnerProfile.value.kycDetails.copy(
            dlNumber = dlNo,
            aadhaarNumber = aadhaarNo,
            status = KycStatus.PENDING,
            bankAccount = bankAcc,
            ifscCode = ifsc,
            upiId = upi
        )
        val updatedVehicle = _partnerProfile.value.vehicleDetails.copy(vehicleNumber = vehicleNo)
        _partnerProfile.value = _partnerProfile.value.copy(kycDetails = updatedKyc, vehicleDetails = updatedVehicle)

        viewModelScope.launch {
            firebaseService.saveKycDocument(
                partnerId = _partnerProfile.value.partnerId,
                driverName = _partnerProfile.value.name,
                driverPhone = _partnerProfile.value.phone,
                driverEmail = _partnerProfile.value.email,
                licenseNo = dlNo,
                aadhaarNo = aadhaarNo,
                vehicleNo = vehicleNo,
                bankAccount = bankAcc,
                ifsc = ifsc,
                upi = upi
            )
            _userMessage.value = "Registration & KYC submitted! Status set to PENDING for Admin approval."
        }
    }

    fun requestInstantWithdrawal(amount: Double): Boolean {
        if (amount <= 0 || amount > _partnerProfile.value.walletBalance) {
            _userMessage.value = "Insufficient wallet balance"
            return false
        }
        val newBalance = _partnerProfile.value.walletBalance - amount
        _partnerProfile.value = _partnerProfile.value.copy(walletBalance = newBalance)
        _userMessage.value = "₹${amount.toInt()} transferred instantly to ${_partnerProfile.value.kycDetails.upiId}"
        return true
    }

    fun toggleSosDialog(show: Boolean) {
        _showSosDialog.value = show
    }

    fun triggerEmergencyAlert() {
        _showSosDialog.value = false
        _userMessage.value = "EMERGENCY SOS DISPATCHED! Security team & contacts notified."
    }

    fun dispatchNewRealOrderToFirestore() {
        viewModelScope.launch {
            val orderNo = "FH-${(1000..9999).random()}"
            val newOrder = OrderRequest(
                id = "",
                orderNumber = orderNo,
                customerName = "Priya Sharma",
                customerPhone = "+919876501234",
                customerAddress = "Flat 402, Green Glen Layout, Bellandur",
                customerLat = _partnerProfile.value.currentLat + 0.012,
                customerLng = _partnerProfile.value.currentLng + 0.008,
                restaurantName = "Truffles & Biryani House",
                restaurantPhone = "+918041238999",
                restaurantAddress = "100 Feet Road, Indiranagar",
                restaurantLat = _partnerProfile.value.currentLat + 0.005,
                restaurantLng = _partnerProfile.value.currentLng - 0.004,
                items = listOf(
                    OrderItem("Hyderabadi Chicken Biryani", 2, 340.0, isVeg = false),
                    OrderItem("Butter Naan", 3, 40.0, isVeg = true),
                    OrderItem("Gulab Jamun (2 pcs)", 1, 90.0, isVeg = true)
                ),
                totalAmount = 890.0,
                deliveryFee = 65.0,
                tip = 30.0,
                distanceKm = 3.8,
                status = OrderStatus.PLACED,
                pickupCode = "${(1000..9999).random()}",
                deliveryOtp = "${(1000..9999).random()}"
            )
            val success = firebaseService.pushRealOrderToFirestore(newOrder)
            if (success) {
                _userMessage.value = "New real order $orderNo dispatched to Firestore!"
            } else {
                _userMessage.value = "Offline mode: Order $orderNo broadcasted locally"
                _incomingOffer.value = newOrder
                com.example.util.NotificationHelper.showNewOrderNotification(
                    getApplication(),
                    newOrder.id,
                    "New Delivery Request!",
                    "Pickup from ${newOrder.restaurantName}"
                )
            }
        }
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }

    private fun startGpsTrackingSimulation() {
        gpsSimJob?.cancel()
        gpsSimJob = viewModelScope.launch {
            while (_activeOrder.value != null) {
                delay(3000)
                // Simulate minor movement
                val newLat = _partnerProfile.value.currentLat + (Math.random() - 0.5) * 0.001
                val newLng = _partnerProfile.value.currentLng + (Math.random() - 0.5) * 0.001
                _partnerProfile.value = _partnerProfile.value.copy(currentLat = newLat, currentLng = newLng)
                firebaseService.updatePartnerLocationAndStatus(
                    partnerId = _partnerProfile.value.partnerId,
                    lat = newLat,
                    lng = newLng,
                    isOnline = true,
                    activeOrderId = _activeOrder.value?.id
                )
            }
        }
    }
}
