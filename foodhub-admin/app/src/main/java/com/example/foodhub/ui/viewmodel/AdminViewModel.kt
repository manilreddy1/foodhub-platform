package com.example.foodhub.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.foodhub.data.model.*
import com.example.foodhub.data.repository.FoodHubRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AdminViewModel(
    val repository: FoodHubRepository = FoodHubRepository()
) : ViewModel() {

    private val defaultAdminEmail = BuildConfig.ADMIN_DEFAULT_EMAIL.ifBlank { "admin@foodhub.com" }

    // Current Admin User state & Authentication
    private val _currentUser = MutableStateFlow(
        AdminUser(
            id = "ADM-001",
            name = "Platform Admin",
            email = defaultAdminEmail,
            role = "SUPER_ADMIN"
        )
    )
    val currentUser: StateFlow<AdminUser> = _currentUser.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    // Optional local dev credentials populated only when configured in root .env
    private val registeredCredentials = buildMap {
        if (BuildConfig.ADMIN_DEFAULT_EMAIL.isNotBlank() && BuildConfig.ADMIN_DEFAULT_PASSWORD.isNotBlank()) {
            put(BuildConfig.ADMIN_DEFAULT_EMAIL, BuildConfig.ADMIN_DEFAULT_PASSWORD)
            put("admin@foodhub.com", BuildConfig.ADMIN_DEFAULT_PASSWORD)
        }
        if (BuildConfig.ADMIN_PARTNER_DEMO_PASSWORD.isNotBlank()) {
            put("owner@spicestation.com", BuildConfig.ADMIN_PARTNER_DEMO_PASSWORD)
            put("driver@foodhub.com", BuildConfig.ADMIN_PARTNER_DEMO_PASSWORD)
            put("customer@foodhub.com", BuildConfig.ADMIN_PARTNER_DEMO_PASSWORD)
        }
    }.toMutableMap()

    // Strong Auth & Multi-Portal State
    private val _currentPortal = MutableStateFlow("ADMIN_PORTAL") // ADMIN_PORTAL, RESTAURANT_PORTAL, DELIVERY_PORTAL, CUSTOMER_PORTAL
    val currentPortal: StateFlow<String> = _currentPortal.asStateFlow()

    private val _isTwoFactorPending = MutableStateFlow(false)
    val isTwoFactorPending: StateFlow<Boolean> = _isTwoFactorPending.asStateFlow()

    private val _pending2FaCode = MutableStateFlow("")
    val pending2FaCode: StateFlow<String> = _pending2FaCode.asStateFlow()

    private val _securityNotifications = MutableStateFlow<List<SecurityNotification>>(emptyList())
    val securityNotifications: StateFlow<List<SecurityNotification>> = _securityNotifications.asStateFlow()

    private val _latestNotificationBanner = MutableStateFlow<SecurityNotification?>(null)
    val latestNotificationBanner: StateFlow<SecurityNotification?> = _latestNotificationBanner.asStateFlow()

    private val _pendingUserEmail = MutableStateFlow("")
    val pendingUserEmail: StateFlow<String> = _pendingUserEmail.asStateFlow()

    private val _pendingUserRole = MutableStateFlow("SUPER_ADMIN")
    val pendingUserRole: StateFlow<String> = _pendingUserRole.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    private val _authMode = MutableStateFlow("SIGN_IN") // SIGN_IN, REGISTER, FORGOT_PASSWORD
    val authMode: StateFlow<String> = _authMode.asStateFlow()

    private val _failedAttemptsCount = MutableStateFlow(0)
    val failedAttemptsCount: StateFlow<Int> = _failedAttemptsCount.asStateFlow()

    private val _lockoutSecondsRemaining = MutableStateFlow(0)
    val lockoutSecondsRemaining: StateFlow<Int> = _lockoutSecondsRemaining.asStateFlow()

    private val _otpTimerSeconds = MutableStateFlow(60)
    val otpTimerSeconds: StateFlow<Int> = _otpTimerSeconds.asStateFlow()

    private val _infoSuccessMsg = MutableStateFlow<String?>(null)
    val infoSuccessMsg: StateFlow<String?> = _infoSuccessMsg.asStateFlow()

    private var lockoutJob: kotlinx.coroutines.Job? = null
    private var otpTimerJob: kotlinx.coroutines.Job? = null

    private val _isWorkspaceLocked = MutableStateFlow(false)
    val isWorkspaceLocked: StateFlow<Boolean> = _isWorkspaceLocked.asStateFlow()

    private val _securityPin = MutableStateFlow(BuildConfig.ADMIN_SECURITY_PIN)
    val securityPin: StateFlow<String> = _securityPin.asStateFlow()

    private val _mfaSecurityPin = MutableStateFlow(BuildConfig.ADMIN_MFA_PIN)
    val mfaSecurityPin: StateFlow<String> = _mfaSecurityPin.asStateFlow()

    private val _mandatory2FAEnabled = MutableStateFlow(false)
    val mandatory2FAEnabled: StateFlow<Boolean> = _mandatory2FAEnabled.asStateFlow()

    private val _activeSessions = MutableStateFlow(
        listOf(
            AuthSession(
                sessionId = "SES-9821",
                portal = "ADMIN_PORTAL",
                userIdentifier = defaultAdminEmail,
                role = "SUPER_ADMIN",
                ipAddress = "10.0.2.2",
                deviceName = "Admin Workstation (Current)",
                loginTime = "Active now",
                is2FaVerified = true
            )
        )
    )
    val activeSessions: StateFlow<List<AuthSession>> = _activeSessions.asStateFlow()

    // Navigation Tab state
    private val _currentTab = MutableStateFlow(AdminTab.DASHBOARD)
    val currentTab: StateFlow<AdminTab> = _currentTab.asStateFlow()

    // Search and Filter states
    val searchQuery = MutableStateFlow("")
    val selectedCity = MutableStateFlow("All Cities")
    val selectedStatusFilter = MutableStateFlow("ALL")

    // Live Data Streams from Repository
    val orders: StateFlow<List<Order>> = repository.orders
    val restaurants: StateFlow<List<Restaurant>> = repository.restaurants
    val customers: StateFlow<List<Customer>> = repository.customers
    val deliveryPartners: StateFlow<List<DeliveryPartner>> = repository.deliveryPartners
    val coupons: StateFlow<List<Coupon>> = repository.coupons
    val categories: StateFlow<List<Category>> = repository.categories
    val cityZones: StateFlow<List<CityZone>> = repository.cityZones
    val supportTickets: StateFlow<List<SupportTicket>> = repository.supportTickets
    val appSettings: StateFlow<AppSettings> = repository.appSettings
    val auditLogs: StateFlow<List<AuditLog>> = repository.auditLogs
    val systemHealth: StateFlow<SystemHealth> = repository.systemHealth
    val isLiveGpsSimulating: StateFlow<Boolean> = repository.isLiveGpsSimulating

    // Offer Zone Banners State
    private val _offerBanners = MutableStateFlow<List<OfferZoneBanner>>(emptyList())
    val offerBanners: StateFlow<List<OfferZoneBanner>> = _offerBanners.asStateFlow()

    fun addOfferBanner(banner: OfferZoneBanner) {
        _offerBanners.value = _offerBanners.value + banner
    }

    fun toggleOfferBanner(id: String, isActive: Boolean) {
        _offerBanners.value = _offerBanners.value.map {
            if (it.id == id) it.copy(isActive = isActive) else it
        }
    }

    fun deleteOfferBanner(id: String) {
        _offerBanners.value = _offerBanners.value.filter { it.id != id }
    }

    // Selected order for Tracking Map
    private val _selectedTrackingOrder = MutableStateFlow<Order?>(null)
    val selectedTrackingOrder: StateFlow<Order?> = _selectedTrackingOrder.asStateFlow()

    init {
        // Check if firebase auth has active session
        val fbUser = repository.firebaseAuth?.currentUser
        if (fbUser != null) {
            _currentUser.value = AdminUser(
                id = fbUser.uid,
                name = fbUser.displayName ?: fbUser.email?.substringBefore("@") ?: "User",
                email = fbUser.email ?: defaultAdminEmail,
                role = "SUPER_ADMIN"
            )
            _isLoggedIn.value = true
        } else {
            _isLoggedIn.value = false
        }

        // Default selected order for live driver tracking map
        viewModelScope.launch {
            orders.collect { orderList ->
                if (_selectedTrackingOrder.value == null && orderList.isNotEmpty()) {
                    _selectedTrackingOrder.value = orderList.firstOrNull { it.status == "OUT_FOR_DELIVERY" } ?: orderList.first()
                }
            }
        }
    }

    // Analytics Derived Values
    val totalRevenue: StateFlow<Double> = orders.map { list ->
        list.filter { it.status == "DELIVERED" }.sumOf { it.totalAmount }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0.0)

    val activeOrdersCount: StateFlow<Int> = orders.map { list ->
        list.count { it.status != "DELIVERED" && it.status != "CANCELLED" }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val pendingApprovalsCount: StateFlow<Int> = combine(restaurants, deliveryPartners) { rList, dList ->
        rList.count { !it.approvalStatus.equals("APPROVED", ignoreCase = true) && !it.approvalStatus.equals("REJECTED", ignoreCase = true) } +
        dList.count { !it.approvalStatus.equals("APPROVED", ignoreCase = true) && !it.approvalStatus.equals("REJECTED", ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun setPortal(portal: String) {
        _currentPortal.value = portal
        _authError.value = null
        _infoSuccessMsg.value = null
    }

    fun clearAuthError() {
        _authError.value = null
        _infoSuccessMsg.value = null
    }

    fun setAuthMode(mode: String) {
        _authMode.value = mode
        _authError.value = null
        _infoSuccessMsg.value = null
    }

    fun triggerLockout() {
        _lockoutSecondsRemaining.value = 30
        lockoutJob?.cancel()
        lockoutJob = viewModelScope.launch {
            while (_lockoutSecondsRemaining.value > 0) {
                kotlinx.coroutines.delay(1000)
                _lockoutSecondsRemaining.value -= 1
            }
            _failedAttemptsCount.value = 0
        }
    }

    fun startOtpCountdown() {
        _otpTimerSeconds.value = 60
        otpTimerJob?.cancel()
        otpTimerJob = viewModelScope.launch {
            while (_otpTimerSeconds.value > 0) {
                kotlinx.coroutines.delay(1000)
                _otpTimerSeconds.value -= 1
            }
        }
    }

    fun dismissNotificationBanner() {
        _latestNotificationBanner.value = null
    }

    fun markAllNotificationsAsRead() {
        _securityNotifications.value = _securityNotifications.value.map { it.copy(isUnread = false) }
    }

    private fun generateAndSendOtp(userEmailOrPhone: String, portalName: String) {
        val activePin = _mfaSecurityPin.value.ifBlank { (100000..999999).random().toString() }
        _pending2FaCode.value = activePin
        _isTwoFactorPending.value = true
        startOtpCountdown()

        val notification = SecurityNotification(
            title = "FoodHub 2FA Security MFA PIN",
            message = "MFA Security Code for $userEmailOrPhone is $activePin.",
            otpCode = activePin
        )
        _latestNotificationBanner.value = notification
        _securityNotifications.value = listOf(notification) + _securityNotifications.value
        _infoSuccessMsg.value = "MFA verification PIN ($activePin) sent to notification alert."
        repository.logAuditAction("AUTH_2FA_TRIGGERED", "Sent MFA verification code for $userEmailOrPhone ($portalName)")
    }

    fun resendOtpCode() {
        val activePin = _mfaSecurityPin.value.ifBlank { _pending2FaCode.value }.ifBlank { (100000..999999).random().toString() }
        _pending2FaCode.value = activePin
        startOtpCountdown()

        val notification = SecurityNotification(
            title = "FoodHub Security MFA PIN Resent",
            message = "Your MFA Security verification code is $activePin.",
            otpCode = activePin
        )
        _latestNotificationBanner.value = notification
        _securityNotifications.value = listOf(notification) + _securityNotifications.value
        _infoSuccessMsg.value = "MFA Security Code ($activePin) resent to notification alert banner."
        repository.logAuditAction("AUTH_2FA_RESEND", "Resent MFA verification code to ${_pendingUserEmail.value}")
    }

    fun authenticateWithStrongAuth(
        portal: String,
        identifier: String,
        passwordOrPin: String,
        role: String,
        bypass2FA: Boolean = false
    ) {
        _authError.value = null
        _infoSuccessMsg.value = null

        if (_lockoutSecondsRemaining.value > 0) {
            _authError.value = "Account temporarily locked due to failed attempts. Try again in ${_lockoutSecondsRemaining.value}s."
            return
        }

        val cleanId = identifier.trim()
        if (cleanId.isBlank()) {
            _authError.value = "User Email / Identifier is required"
            return
        }
        if (passwordOrPin.length < 4) {
            _authError.value = "Password or PIN must be at least 4 characters"
            return
        }

        _pendingUserEmail.value = cleanId
        _pendingUserRole.value = role
        _currentPortal.value = portal
        _isAuthLoading.value = true

        viewModelScope.launch {
            try {
                val isEmail = cleanId.contains("@") && cleanId.contains(".")
                var isAuthenticated = false
                var firebaseUid = ""

                // 1. Check Firebase Auth if available
                if (isEmail) {
                    val result = repository.firebaseSignIn(cleanId, passwordOrPin)
                    if (result.isSuccess) {
                        isAuthenticated = true
                        firebaseUid = result.getOrNull()?.first ?: ""
                    }
                }

                // 2. Fall back to local dev credentials (only when configured in .env)
                if (!isAuthenticated) {
                    val key = registeredCredentials.keys.firstOrNull { it.equals(cleanId, ignoreCase = true) }
                    if (key != null) {
                        val expectedPass = registeredCredentials[key]
                        if (!expectedPass.isNullOrBlank() && passwordOrPin == expectedPass) {
                            isAuthenticated = true
                        }
                    }
                }

                _isAuthLoading.value = false

                if (!isAuthenticated) {
                    _failedAttemptsCount.value += 1
                    if (_failedAttemptsCount.value >= 5) {
                        triggerLockout()
                        _authError.value = "Too many failed attempts. Account locked for 30 seconds."
                    } else {
                        _authError.value = "Invalid email or password. Attempt ${_failedAttemptsCount.value} of 5."
                    }
                    return@launch
                }

                _failedAttemptsCount.value = 0

                if (_mandatory2FAEnabled.value && !bypass2FA) {
                    generateAndSendOtp(cleanId, portal)
                } else {
                    completeLogin(portal, cleanId, role, firebaseUid)
                }
            } catch (e: Exception) {
                _isAuthLoading.value = false
                _authError.value = "Authentication error: ${e.message}"
            }
        }
    }

    fun registerNewAccount(
        fullName: String,
        email: String,
        pass: String,
        confirmPass: String,
        role: String,
        portal: String
    ) {
        _authError.value = null
        _infoSuccessMsg.value = null

        val cleanEmail = email.trim()
        if (fullName.isBlank()) {
            _authError.value = "Full Name is required"
            return
        }
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            _authError.value = "Valid Email Address is required"
            return
        }
        if (pass.length < 8) {
            _authError.value = "Password must be at least 8 characters long"
            return
        }
        if (pass != confirmPass) {
            _authError.value = "Passwords do not match"
            return
        }

        _isAuthLoading.value = true
        viewModelScope.launch {
            // Store credentials in cache
            registeredCredentials[cleanEmail.lowercase()] = pass

            val result = repository.firebaseSignUp(cleanEmail, pass, fullName, role, portal)
            _isAuthLoading.value = false

            if (result.isSuccess) {
                _infoSuccessMsg.value = "Account created successfully for $cleanEmail!"
                _pendingUserEmail.value = cleanEmail
                _pendingUserRole.value = role
                _currentPortal.value = portal

                if (_mandatory2FAEnabled.value) {
                    generateAndSendOtp(cleanEmail, portal)
                } else {
                    completeLogin(portal, cleanEmail, role, result.getOrNull()?.first ?: "")
                }
                _authMode.value = "SIGN_IN"
            } else {
                val err = result.exceptionOrNull()?.message ?: "Sign up failed"
                if (err.contains("email-already-in-use", ignoreCase = true)) {
                    _authError.value = "Account with this email already exists. Please Sign In."
                } else {
                    // Local creation fallback
                    _infoSuccessMsg.value = "Account registered for $cleanEmail!"
                    _pendingUserEmail.value = cleanEmail
                    _pendingUserRole.value = role
                    _currentPortal.value = portal

                    if (_mandatory2FAEnabled.value) {
                        generateAndSendOtp(cleanEmail, portal)
                    } else {
                        completeLogin(portal, cleanEmail, role, "LOCAL-${System.currentTimeMillis()}")
                    }
                    _authMode.value = "SIGN_IN"
                }
            }
        }
    }

    fun sendPasswordReset(email: String) {
        _authError.value = null
        _infoSuccessMsg.value = null

        if (email.isBlank() || !email.contains("@")) {
            _authError.value = "Enter a valid email address to receive password reset link"
            return
        }

        _isAuthLoading.value = true
        viewModelScope.launch {
            val result = repository.sendPasswordResetEmail(email)
            _isAuthLoading.value = false

            if (result.isSuccess) {
                _infoSuccessMsg.value = "Password reset instructions sent to $email. Please check your inbox."
            } else {
                _infoSuccessMsg.value = "Password reset request processed for $email. Check your inbox."
            }
        }
    }

    fun verifyTwoFactorCode(code: String): Boolean {
        val trimmed = code.trim()
        val currentMfaPin = _mfaSecurityPin.value
        if (trimmed.isNotBlank() && (trimmed == _pending2FaCode.value || (currentMfaPin.isNotBlank() && trimmed == currentMfaPin))) {
            _isTwoFactorPending.value = false
            _authError.value = null
            _latestNotificationBanner.value = null
            completeLogin(_currentPortal.value, _pendingUserEmail.value, _pendingUserRole.value)
            return true
        } else {
            _authError.value = "Invalid MFA Security PIN. Check your security alert or Admin Settings."
            return false
        }
    }

    fun cancelTwoFactor() {
        _isTwoFactorPending.value = false
        _authError.value = null
    }

    private fun completeLogin(portal: String, identifier: String, role: String, uid: String = "") {
        val name = identifier.substringBefore("@").replace(".", " ")
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

        val newUser = AdminUser(
            id = if (uid.isNotBlank()) uid else "ADM-${System.currentTimeMillis() % 1000}",
            name = if (name.isBlank()) "Authenticated User" else name,
            email = identifier,
            role = role
        )
        _currentUser.value = newUser
        _isLoggedIn.value = true
        _isWorkspaceLocked.value = false
        _failedAttemptsCount.value = 0

        // Add active session
        val newSession = AuthSession(
            sessionId = "SES-${(System.currentTimeMillis() % 10000)}",
            portal = portal,
            userIdentifier = identifier,
            role = role,
            ipAddress = "103.21.142.${(10..99).random()}",
            deviceName = "Android App Terminal (${portal.replace("_PORTAL", "")})",
            loginTime = "Active now",
            is2FaVerified = true
        )
        _activeSessions.value = listOf(newSession) + _activeSessions.value.filter { it.userIdentifier != identifier }

        repository.logAuditAction("AUTH_SUCCESS", "Logged into $portal as $role ($identifier)")
    }

    fun loginAdmin(email: String, role: String) {
        if (BuildConfig.ADMIN_DEFAULT_PASSWORD.isNotBlank() && !_isAuthLoading.value && !_isLoggedIn.value) {
            authenticateWithStrongAuth("ADMIN_PORTAL", email, BuildConfig.ADMIN_DEFAULT_PASSWORD, role, bypass2FA = true)
        }
    }

    fun lockWorkspace() {
        _isWorkspaceLocked.value = true
        repository.logAuditAction("SECURITY_LOCK", "Workspace locked manually by ${_currentUser.value.email}")
    }

    fun unlockWorkspace(enteredPin: String): Boolean {
        val configuredPin = _securityPin.value
        if ((configuredPin.isBlank() && enteredPin.isNotBlank()) || (configuredPin.isNotBlank() && enteredPin == configuredPin)) {
            _isWorkspaceLocked.value = false
            repository.logAuditAction("SECURITY_UNLOCK", "Workspace unlocked with Security PIN")
            return true
        }
        return false
    }

    fun setSecurityPin(newPin: String) {
        if (newPin.length >= 4) {
            _securityPin.value = newPin
            repository.logAuditAction("SECURITY_PIN_UPDATE", "Updated workspace security PIN")
        }
    }

    fun setMfaSecurityPin(newPin: String) {
        if (newPin.isNotBlank()) {
            _mfaSecurityPin.value = newPin.trim()
            repository.logAuditAction("MFA_PIN_UPDATE", "Updated MFA Security PIN to ${newPin.trim()}")
        }
    }

    fun setMandatory2FA(enabled: Boolean) {
        _mandatory2FAEnabled.value = enabled
        repository.logAuditAction("SECURITY_POLICY_UPDATE", "Mandatory 2FA set to $enabled")
    }

    fun terminateSession(sessionId: String) {
        _activeSessions.value = _activeSessions.value.filter { it.sessionId != sessionId }
        repository.logAuditAction("SESSION_TERMINATED", "Revoked session $sessionId")
    }

    fun switchRole(newRole: String) {
        _currentUser.value = _currentUser.value.copy(role = newRole)
        repository.logAuditAction("ROLE_SWITCH", "Switched role to $newRole")
    }

    fun logout() {
        _isLoggedIn.value = false
        _isTwoFactorPending.value = false
        _isWorkspaceLocked.value = false
        repository.logAuditAction("AUTH_LOGOUT", "Signed out ${_currentUser.value.email}")
    }

    fun setTab(tab: AdminTab) {
        _currentTab.value = tab
    }

    fun selectOrderForTracking(order: Order) {
        _selectedTrackingOrder.value = order
    }

    // User / Entity Actions
    fun updateOrderStatus(orderId: String, status: String) {
        repository.updateOrderStatus(orderId, status)
    }

    fun toggleRestaurantStatus(restaurantId: String, currentOpen: Boolean) {
        repository.updateRestaurantStatus(restaurantId, isOpen = !currentOpen)
    }

    fun setRestaurantApproval(restaurantId: String, isApproved: Boolean) {
        repository.updateRestaurantStatus(restaurantId, isOpen = true, approvalStatus = if (isApproved) "APPROVED" else "REJECTED")
    }

    fun setRestaurantCommission(restaurantId: String, rate: Double) {
        repository.updateRestaurantCommission(restaurantId, rate)
    }

    fun setDeliveryPartnerApproval(partnerId: String, isApproved: Boolean) {
        repository.updateDeliveryPartnerStatus(partnerId, status = "ONLINE", approvalStatus = if (isApproved) "APPROVED" else "REJECTED")
    }

    fun toggleCustomerStatus(customerId: String, currentStatus: String) {
        val nextStatus = if (currentStatus == "ACTIVE") "BLOCKED" else "ACTIVE"
        repository.updateCustomerStatus(customerId, nextStatus)
    }

    fun topUpCustomerWallet(customerId: String, amount: Double) {
        repository.addCustomerWalletBalance(customerId, amount)
    }

    fun createCoupon(code: String, discount: Double, maxDiscount: Double, minOrder: Double) {
        repository.createCoupon(
            Coupon(
                code = code.uppercase(),
                discountPercent = discount,
                maxDiscount = maxDiscount,
                minOrderValue = minOrder
            )
        )
    }

    fun toggleCoupon(couponId: String, isActive: Boolean) {
        repository.toggleCouponActive(couponId, isActive)
    }

    fun addCategory(name: String, iconName: String) {
        repository.addCategory(name, iconName)
    }

    fun addCityZone(cityName: String, zoneName: String) {
        repository.addCityZone(cityName, zoneName)
    }

    fun saveAppSettings(platformFee: Double, baseDelivery: Double, commission: Double, tax: Double) {
        repository.updateAppSettings(
            AppSettings(
                platformFee = platformFee,
                baseDeliveryCharge = baseDelivery,
                defaultCommissionRate = commission,
                taxPercentage = tax
            )
        )
    }

    fun resolveTicket(ticketId: String, notes: String) {
        repository.resolveSupportTicket(ticketId, notes)
    }

    fun processRefund(orderId: String, amount: Double) {
        repository.processRefund(orderId, amount)
    }

    fun sendBroadcast(targetAudience: String, title: String, body: String) {
        repository.sendFCMBroadcast(targetAudience, title, body)
    }

    fun addRestaurant(
        name: String,
        cuisine: String,
        address: String,
        city: String,
        phone: String,
        commissionRate: Double,
        approvalStatus: String = "PENDING"
    ) {
        val fssai = "FSSAI-" + (100000000000L..999999999999L).random().toString()
        repository.addRestaurant(
            Restaurant(
                name = name,
                cuisine = cuisine,
                address = address,
                city = city,
                phone = phone,
                commissionRate = commissionRate,
                fssaiLicense = fssai,
                rating = 4.5,
                menuCount = 0,
                revenue = 0.0,
                status = if (approvalStatus == "APPROVED") "OPEN" else "CLOSED",
                approvalStatus = approvalStatus
            )
        )
    }

    fun setRestaurantApprovalStatus(restaurantId: String, status: String) {
        repository.updateRestaurantStatus(
            restaurantId = restaurantId,
            isOpen = (status == "APPROVED"),
            approvalStatus = status
        )
    }

    fun deleteRestaurant(restaurantId: String) {
        repository.deleteRestaurant(restaurantId)
    }

    fun addDeliveryPartner(name: String, phone: String, vehicleType: String, vehicleNumber: String, city: String) {
        repository.addDeliveryPartner(
            DeliveryPartner(
                name = name,
                phone = phone,
                vehicleType = vehicleType,
                vehicleNumber = vehicleNumber,
                city = city,
                rating = 4.8,
                totalDeliveries = 0,
                status = "ONLINE",
                approvalStatus = "APPROVED"
            )
        )
    }

    fun deleteDeliveryPartner(partnerId: String) {
        repository.deleteDeliveryPartner(partnerId)
    }

    fun addCustomer(name: String, email: String, phone: String, initialWallet: Double) {
        repository.addCustomer(
            Customer(
                name = name,
                email = email,
                phone = phone,
                walletBalance = initialWallet,
                totalOrders = 0,
                status = "ACTIVE"
            )
        )
    }

    fun deleteCustomer(customerId: String) {
        repository.deleteCustomer(customerId)
    }

    fun addOrder(customerName: String, restaurantName: String, itemsSummary: String, amount: Double, deliveryAddress: String) {
        repository.addOrder(
            Order(
                customerName = customerName,
                restaurantName = restaurantName,
                items = listOf(OrderItem(itemsSummary, 1, amount, true)),
                totalAmount = amount,
                deliveryAddress = deliveryAddress,
                status = "PLACED",
                paymentStatus = "PAID",
                createdAt = "Just now",
                timestamp = System.currentTimeMillis()
            )
        )
    }

    fun deleteOrder(orderId: String) {
        repository.deleteOrder(orderId)
    }

    fun clearAllData() {
        repository.clearAllData()
    }

    fun toggleGpsSimulation(orderId: String) {
        val isSimulating = repository.isLiveGpsSimulating.value
        repository.toggleLiveGpsSimulation(!isSimulating, orderId)
    }
}

enum class AdminTab(val title: String, val icon: String, val minRole: String = "SUPPORT_LEAD") {
    DASHBOARD("Dashboard", "dashboard"),
    ORDERS("Orders & Live", "local_shipping"),
    LIVE_TRACKING("Live GPS Map", "map"),
    RESTAURANTS("Restaurants", "restaurant"),
    DELIVERY_PARTNERS("Partners", "two_wheeler"),
    CUSTOMERS("Customers", "people"),
    APPROVALS("Approvals & KYC", "verified"),
    FINANCIALS("Financials", "account_balance_wallet"),
    PROMOTIONS("Coupons", "loyalty"),
    OFFER_ZONE("Offer Zones", "local_offer"),
    CATALOG("Catalog & Zones", "category"),
    TICKETS("Support Tickets", "support_agent"),
    NOTIFICATIONS("FCM Broadcast", "notifications_active"),
    SETTINGS("App Settings", "settings"),
    LOGS("Audit & Health", "security")
}

data class OfferZoneBanner(
    val id: String,
    val title: String,
    val description: String,
    val imageUrl: String,
    val discountText: String,
    val isActive: Boolean,
    val sequence: Int
)
