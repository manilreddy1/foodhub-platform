package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseService
import com.example.data.LocalCartManager
import com.example.data.LocationManager
import com.example.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AuthViewModel(
    private val firebaseService: FirebaseService = FirebaseService()
) : ViewModel() {

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    private val _authMode = MutableStateFlow("EMAIL") // EMAIL, PHONE, ID, GOOGLE
    val authMode: StateFlow<String> = _authMode.asStateFlow()

    private val _emailSubMode = MutableStateFlow("SIGN_IN") // SIGN_IN, SIGN_UP
    val emailSubMode: StateFlow<String> = _emailSubMode.asStateFlow()

    private val _phoneInput = MutableStateFlow("")
    val phoneInput: StateFlow<String> = _phoneInput.asStateFlow()

    private val _otpInput = MutableStateFlow("")
    val otpInput: StateFlow<String> = _otpInput.asStateFlow()

    private val _generatedOtp = MutableStateFlow("")
    val generatedOtp: StateFlow<String> = _generatedOtp.asStateFlow()

    private val _isOtpSent = MutableStateFlow(false)
    val isOtpSent: StateFlow<Boolean> = _isOtpSent.asStateFlow()

    private val _emailInput = MutableStateFlow("")
    val emailInput: StateFlow<String> = _emailInput.asStateFlow()

    private val _uniqueIdInput = MutableStateFlow("")
    val uniqueIdInput: StateFlow<String> = _uniqueIdInput.asStateFlow()

    private val _passwordInput = MutableStateFlow("")
    val passwordInput: StateFlow<String> = _passwordInput.asStateFlow()

    private val _confirmPasswordInput = MutableStateFlow("")
    val confirmPasswordInput: StateFlow<String> = _confirmPasswordInput.asStateFlow()

    private val _isPasswordVisible = MutableStateFlow(false)
    val isPasswordVisible: StateFlow<Boolean> = _isPasswordVisible.asStateFlow()

    private val _nameInput = MutableStateFlow("")
    val nameInput: StateFlow<String> = _nameInput.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _showForgotPasswordDialog = MutableStateFlow(false)
    val showForgotPasswordDialog: StateFlow<Boolean> = _showForgotPasswordDialog.asStateFlow()

    private val _resetEmailInput = MutableStateFlow("")
    val resetEmailInput: StateFlow<String> = _resetEmailInput.asStateFlow()

    init {
        loadUserProfile()
    }

    fun loadUserProfile() {
        viewModelScope.launch {
            val savedUid = firebaseService.getSavedSessionUid()
            if (!savedUid.isNullOrBlank()) {
                firebaseService.getUserProfileFlow(savedUid).collect { profile ->
                    _userProfile.value = profile
                }
            } else {
                _userProfile.value = null
            }
        }
    }

    fun setAuthMode(mode: String) {
        _authMode.value = mode
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun setEmailSubMode(subMode: String) {
        _emailSubMode.value = subMode
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun togglePasswordVisibility() {
        _isPasswordVisible.value = !_isPasswordVisible.value
    }

    fun setPhoneInput(phone: String) { _phoneInput.value = phone; _errorMessage.value = null }
    fun setOtpInput(otp: String) { _otpInput.value = otp; _errorMessage.value = null }
    fun autofillOtp() {
        if (_generatedOtp.value.isNotBlank()) {
            _otpInput.value = _generatedOtp.value
            _errorMessage.value = null
        }
    }
    fun setEmailInput(email: String) { _emailInput.value = email; _errorMessage.value = null }
    fun setUniqueIdInput(id: String) { _uniqueIdInput.value = id; _errorMessage.value = null }
    fun setPasswordInput(pass: String) { _passwordInput.value = pass; _errorMessage.value = null }
    fun setConfirmPasswordInput(pass: String) { _confirmPasswordInput.value = pass; _errorMessage.value = null }
    fun setNameInput(name: String) { _nameInput.value = name; _errorMessage.value = null }
    fun setResetEmailInput(email: String) { _resetEmailInput.value = email; _errorMessage.value = null }

    fun setShowForgotPasswordDialog(show: Boolean) {
        _showForgotPasswordDialog.value = show
        if (show) _resetEmailInput.value = _emailInput.value
        _errorMessage.value = null
    }

    private fun isValidEmail(email: String): Boolean {
        val emailRegex = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}\$"
        return email.trim().matches(Regex(emailRegex))
    }

    private fun isStrongPassword(pass: String): Boolean {
        if (pass.length < 8) return false
        val hasLetter = pass.any { it.isLetter() }
        val hasDigit = pass.any { it.isDigit() }
        return hasLetter && hasDigit
    }

    fun sendOtp(context: Context) {
        val cleanPhone = _phoneInput.value.trim().replace(Regex("[^0-9]"), "")
        if (cleanPhone.length < 10) {
            _errorMessage.value = "Please enter a valid 10-digit mobile number"
            return
        }
        
        var activity: android.app.Activity? = null
        var currentContext = context
        while (currentContext is android.content.ContextWrapper) {
            if (currentContext is android.app.Activity) {
                activity = currentContext
                break
            }
            currentContext = currentContext.baseContext
        }
        
        if (activity == null) {
            _errorMessage.value = "Could not start phone verification."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val phoneNumber = if (cleanPhone.startsWith("+")) cleanPhone else "+91$cleanPhone"
                firebaseService.sendOtpWithFirebase(
                    activity = activity,
                    phoneNumber = phoneNumber,
                    onCodeSent = { vid ->
                        _isOtpSent.value = true
                        _successMessage.value = "OTP code sent via SMS"
                        _isLoading.value = false
                    },
                    onError = { e ->
                        _isLoading.value = false
                        _errorMessage.value = e.message ?: "Failed to send OTP"
                    }
                )
            } catch (e: Exception) {
                _isLoading.value = false
                _errorMessage.value = e.message ?: "Failed to send OTP"
            }
        }
    }

    fun verifyOtp(onSuccess: () -> Unit) {
        val entered = _otpInput.value.trim()
        if (entered.length < 6) {
            _errorMessage.value = "Please enter the complete 6-digit OTP code"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val profile = firebaseService.signInWithPhone(
                    code = entered,
                    name = _nameInput.value
                )
                _userProfile.value = profile
                _isLoading.value = false
                onSuccess()
            } catch (e: Exception) {
                _isLoading.value = false
                _errorMessage.value = e.localizedMessage ?: "Verification failed."
            }
        }
    }

    fun loginWithEmail(onSuccess: () -> Unit) {
        val email = _emailInput.value.trim()
        val password = _passwordInput.value

        if (!isValidEmail(email)) {
            _errorMessage.value = "Please enter a valid email address (e.g. user@domain.com)"
            return
        }
        if (password.isBlank()) {
            _errorMessage.value = "Please enter your password"
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val profile = firebaseService.signInWithEmail(email = email, pass = password)
                _userProfile.value = profile
                _isLoading.value = false
                onSuccess()
            } catch (e: Exception) {
                _isLoading.value = false
                _errorMessage.value = e.message ?: "Authentication failed."
            }
        }
    }

    fun registerWithEmail(onSuccess: () -> Unit) {
        val name = _nameInput.value.trim()
        val email = _emailInput.value.trim()
        val phone = _phoneInput.value.trim()
        val password = _passwordInput.value
        val confirmPassword = _confirmPasswordInput.value

        if (name.isBlank()) {
            _errorMessage.value = "Please enter your full name"
            return
        }
        if (!isValidEmail(email)) {
            _errorMessage.value = "Please enter a valid email address"
            return
        }
        if (phone.isNotBlank() && phone.replace(Regex("[^0-9]"), "").length < 10) {
            _errorMessage.value = "Please enter a valid 10-digit mobile phone number"
            return
        }
        if (!isStrongPassword(password)) {
            _errorMessage.value = "Password must be at least 8 characters long and contain both letters and numbers"
            return
        }
        if (password != confirmPassword) {
            _errorMessage.value = "Passwords do not match. Please verify your passwords."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val profile = firebaseService.signUpWithEmail(
                    name = name,
                    email = email,
                    pass = password,
                    phone = phone
                )
                _userProfile.value = profile
                _isLoading.value = false
                onSuccess()
            } catch (e: Exception) {
                _isLoading.value = false
                _errorMessage.value = e.message ?: "Account registration failed."
            }
        }
    }

    fun sendPasswordReset() {
        val email = _resetEmailInput.value.trim()
        if (!isValidEmail(email)) {
            _errorMessage.value = "Please enter a valid registered email address"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                firebaseService.sendPasswordResetEmail(email)
                _isLoading.value = false
                _showForgotPasswordDialog.value = false
                _successMessage.value = "Password reset link sent to $email. Please check your inbox."
            } catch (e: Exception) {
                _isLoading.value = false
                _errorMessage.value = e.message ?: "Failed to send reset email."
            }
        }
    }

    fun loginWithUniqueId(onSuccess: () -> Unit) {
        val id = _uniqueIdInput.value.trim()
        val password = _passwordInput.value

        if (id.isBlank()) {
            _errorMessage.value = "Please enter User ID / Unique Restaurant ID"
            return
        }
        if (password.length < 6) {
            _errorMessage.value = "Security Password / Secret PIN must be at least 6 characters"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val profile = firebaseService.signInWithUniqueId(
                    uniqueId = id,
                    pass = password,
                    name = _nameInput.value
                )
                _userProfile.value = profile
                _isLoading.value = false
                onSuccess()
            } catch (e: Exception) {
                _isLoading.value = false
                _errorMessage.value = e.message ?: "Invalid Unique ID or security credentials."
            }
        }
    }

    fun loginWithGoogle(context: android.content.Context, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                // Get Activity from context to pass to startActivityForSignInWithProvider
                var activity: android.app.Activity? = null
                var currentContext = context
                while (currentContext is android.content.ContextWrapper) {
                    if (currentContext is android.app.Activity) {
                        activity = currentContext
                        break
                    }
                    currentContext = currentContext.baseContext
                }

                if (activity == null) {
                    throw Exception("Could not find Activity context")
                }

                val profile = firebaseService.signInWithGoogleWebProvider(activity)
                _userProfile.value = profile
                _isLoading.value = false
                onSuccess()
            } catch (e: Exception) {
                _isLoading.value = false
                val msg = e.message ?: ""
                val isCanceled = msg.contains("cancel", ignoreCase = true) || msg.contains("16:") || msg.contains("12501")
                val isGmsError = msg.contains("com.google.android.gms") || msg.contains("SecurityException") || msg.contains("broker")
                
                if (isCanceled) {
                    _errorMessage.value = "Sign-in canceled."
                } else {
                    _errorMessage.value = "Google Sign-In failed: ${e.message}"
                }
            }
        }
    }

    private fun isEmulator(): Boolean {
        return (android.os.Build.BRAND.startsWith("generic") && android.os.Build.DEVICE.startsWith("generic"))
                || android.os.Build.FINGERPRINT.startsWith("generic")
                || android.os.Build.FINGERPRINT.startsWith("unknown")
                || android.os.Build.HARDWARE.contains("goldfish")
                || android.os.Build.HARDWARE.contains("ranchu")
                || android.os.Build.MODEL.contains("google_sdk")
                || android.os.Build.MODEL.contains("Emulator")
                || android.os.Build.MODEL.contains("Android SDK built for x86")
                || android.os.Build.MANUFACTURER.contains("Genymotion")
                || android.os.Build.PRODUCT.contains("sdk_google")
                || android.os.Build.PRODUCT.contains("google_sdk")
                || android.os.Build.PRODUCT.contains("sdk")
                || android.os.Build.PRODUCT.contains("sdk_x86")
                || android.os.Build.PRODUCT.contains("sdk_gphone64_arm64")
                || android.os.Build.PRODUCT.contains("vbox86p")
                || android.os.Build.PRODUCT.contains("emulator")
                || android.os.Build.PRODUCT.contains("simulator")
    }

    fun logout() {
        firebaseService.signOut()
        _userProfile.value = null
        _isOtpSent.value = false
        _phoneInput.value = ""
        _otpInput.value = ""
        _emailInput.value = ""
        _passwordInput.value = ""
        _confirmPasswordInput.value = ""
        _nameInput.value = ""
        _errorMessage.value = null
        _successMessage.value = null
    }
}

class HomeViewModel(
    private val firebaseService: FirebaseService,
    private val context: Context
) : ViewModel() {

    private val locationManager = LocationManager(context)

    private val _currentAddress = MutableStateFlow<Address>(locationManager.getDefaultFallbackAddress())
    val currentAddress: StateFlow<Address> = _currentAddress.asStateFlow()

    private val _restaurants = MutableStateFlow<List<Restaurant>>(emptyList())
    val restaurants: StateFlow<List<Restaurant>> = _restaurants.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isVegOnly = MutableStateFlow(false)
    val isVegOnly: StateFlow<Boolean> = _isVegOnly.asStateFlow()

    private val _isTopRatedOnly = MutableStateFlow(false)
    val isTopRatedOnly: StateFlow<Boolean> = _isTopRatedOnly.asStateFlow()

    private val _favoritesList = MutableStateFlow<Set<String>>(setOf("rest_01"))
    val favoritesList: StateFlow<Set<String>> = _favoritesList.asStateFlow()

    private val _offerBanners = MutableStateFlow<List<OfferBanner>>(emptyList())
    val offerBanners: StateFlow<List<OfferBanner>> = _offerBanners.asStateFlow()

    init {
        loadGPSLocation()
        loadRestaurantsFromFirestore()
        loadOfferBanners()
    }

    private fun loadOfferBanners() {
        viewModelScope.launch {
            firebaseService.getOfferBannersFlow().collect { list ->
                _offerBanners.value = list
            }
        }
    }

    fun loadGPSLocation() {
        viewModelScope.launch {
            val addr = locationManager.getCurrentGpsLocation()
            _currentAddress.value = addr
        }
    }

    fun updateAddress(newAddress: Address) {
        _currentAddress.value = newAddress
    }

    private fun loadRestaurantsFromFirestore() {
        viewModelScope.launch {
            firebaseService.getRestaurantsFlow().collect { list ->
                _restaurants.value = list
            }
        }
    }

    fun setCategory(category: String) { _selectedCategory.value = category }
    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun toggleVegOnly() { _isVegOnly.value = !_isVegOnly.value }
    fun toggleTopRatedOnly() { _isTopRatedOnly.value = !_isTopRatedOnly.value }

    fun toggleFavorite(restaurantId: String) {
        val current = _favoritesList.value.toMutableSet()
        if (current.contains(restaurantId)) {
            current.remove(restaurantId)
        } else {
            current.add(restaurantId)
        }
        _favoritesList.value = current
    }

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6371.0 // km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return earthRadius * c
    }

    val filteredRestaurants: StateFlow<List<Restaurant>> = combine(
        _restaurants,
        _selectedCategory,
        _searchQuery,
        _isVegOnly,
        _isTopRatedOnly,
        _currentAddress
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val list = args[0] as List<Restaurant>
        val cat = args[1] as String
        val query = args[2] as String
        val veg = args[3] as Boolean
        val top = args[4] as Boolean
        val address = args[5] as com.example.model.Address

        list.filter { rest ->
            val isApprovedAndOpen = rest.approvalStatus == "APPROVED" && (rest.status == "OPEN" || rest.isOpen)
            val matchesCategory = (cat == "All") || rest.categories.any { it.contains(cat, ignoreCase = true) }
            val matchesQuery = query.isBlank() ||
                    rest.name.contains(query, ignoreCase = true) ||
                    rest.description.contains(query, ignoreCase = true) ||
                    rest.categories.any { it.contains(query, ignoreCase = true) }
            val matchesVeg = !veg || rest.tags.any { it.contains("Veg", ignoreCase = true) }
            val matchesTop = !top || rest.rating >= 4.5
            
            val distance = calculateDistance(address.latitude, address.longitude, rest.latitude, rest.longitude)
            val matchesDistance = distance <= 25.0 // within 25 km

            isApprovedAndOpen && matchesCategory && matchesQuery && matchesVeg && matchesTop && matchesDistance
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

class RestaurantViewModel(
    private val firebaseService: FirebaseService
) : ViewModel() {

    private val _restaurant = MutableStateFlow<Restaurant?>(null)
    val restaurant: StateFlow<Restaurant?> = _restaurant.asStateFlow()

    private val _menuItems = MutableStateFlow<List<MenuItem>>(emptyList())
    val menuItems: StateFlow<List<MenuItem>> = _menuItems.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _customizingItem = MutableStateFlow<MenuItem?>(null)
    val customizingItem: StateFlow<MenuItem?> = _customizingItem.asStateFlow()

    private val _selectedCustomizations = MutableStateFlow<List<CustomizationOption>>(emptyList())
    val selectedCustomizations: StateFlow<List<CustomizationOption>> = _selectedCustomizations.asStateFlow()

    fun loadRestaurant(rest: Restaurant) {
        _restaurant.value = rest
        viewModelScope.launch {
            firebaseService.getMenuItemsFlow(rest.id).collect { items ->
                _menuItems.value = items
            }
        }
    }

    fun setCategory(cat: String) { _selectedCategory.value = cat }
    fun setSearchQuery(query: String) { _searchQuery.value = query }

    fun openCustomization(item: MenuItem) {
        _customizingItem.value = item
        _selectedCustomizations.value = emptyList()
    }

    fun closeCustomization() {
        _customizingItem.value = null
        _selectedCustomizations.value = emptyList()
    }

    fun toggleCustomizationOption(group: CustomizationGroup, option: CustomizationOption) {
        val current = _selectedCustomizations.value.toMutableList()
        val exists = current.any { it.id == option.id }

        if (group.maxSelect == 1) {
            // Radio button selection in group
            current.removeAll { optionInGroup -> group.options.any { it.id == optionInGroup.id } }
            if (!exists) current.add(option)
        } else {
            // Checkbox selection in group
            if (exists) {
                current.removeAll { it.id == option.id }
            } else {
                val currentInGroupCount = current.count { optionInGroup -> group.options.any { it.id == optionInGroup.id } }
                if (currentInGroupCount < group.maxSelect) {
                    current.add(option)
                }
            }
        }
        _selectedCustomizations.value = current
    }

    val filteredMenuItems: StateFlow<List<MenuItem>> = combine(
        _menuItems,
        _selectedCategory,
        _searchQuery
    ) { items, cat, query ->
        items.filter { item ->
            val matchesCategory = (cat == "All") || item.category.contains(cat, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                    item.name.contains(query, ignoreCase = true) ||
                    item.description.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

class CartViewModel(
    val cartManager: LocalCartManager,
    private val firebaseService: FirebaseService
) : ViewModel() {

    private val _paymentMethod = MutableStateFlow("Online Payment (UPI/Card)")
    val paymentMethod: StateFlow<String> = _paymentMethod.asStateFlow()

    private val _availableCoupons = MutableStateFlow(
        listOf(
            Coupon("FOODHUB50", "Get 50% OFF on all orders above ₹199", 50, 100.0, 199.0),
            Coupon("WELCOME100", "Flat ₹100 OFF on your first 3 orders", 40, 100.0, 250.0),
            Coupon("PAYTMUPI", "Get ₹40 instant discount using UPI", 20, 40.0, 150.0)
        )
    )
    val availableCoupons: StateFlow<List<Coupon>> = _availableCoupons.asStateFlow()

    private val _isPlacingOrder = MutableStateFlow(false)
    val isPlacingOrder: StateFlow<Boolean> = _isPlacingOrder.asStateFlow()

    fun setPaymentMethod(method: String) {
        _paymentMethod.value = method
    }

    fun placeOrder(
        deliveryAddress: Address,
        customerName: String,
        customerPhone: String,
        onSuccess: (String) -> Unit
    ) {
        val restaurant = cartManager.activeRestaurant.value ?: return
        val items = cartManager.cartItems.value
        if (items.isEmpty()) return

        viewModelScope.launch {
            _isPlacingOrder.value = true

            val orderItems = items.map { cartItem ->
                OrderItem(
                    menuItemId = cartItem.menuItem.id,
                    name = cartItem.menuItem.name,
                    price = cartItem.unitPrice,
                    quantity = cartItem.quantity,
                    customizationsSummary = cartItem.selectedCustomizations.joinToString(", ") { it.name },
                    isVeg = cartItem.menuItem.isVeg
                )
            }

            val newOrder = Order(
                customerId = firebaseService.currentUserId,
                customerName = customerName,
                customerPhone = customerPhone,
                restaurantId = restaurant.id,
                restaurantName = restaurant.name,
                restaurantAddress = restaurant.address,
                deliveryAddress = deliveryAddress,
                items = orderItems,
                subtotal = cartManager.getSubtotal(),
                deliveryFee = cartManager.getDeliveryFee(),
                tax = cartManager.getTaxes(),
                discount = cartManager.getDiscountAmount(),
                tip = 0.0,
                totalAmount = cartManager.getTotalAmount(),
                paymentMethod = _paymentMethod.value,
                paymentStatus = if (_paymentMethod.value.contains("Cash")) "Pending" else "Paid",
                status = OrderStatus.PLACED,
                createdAt = System.currentTimeMillis()
            )

            val orderId = firebaseService.createOrder(newOrder)

            // Update Wallet Transactions
            if (_paymentMethod.value.contains("Wallet", ignoreCase = true)) {
                firebaseService.addWalletTransaction(
                    amount = newOrder.totalAmount,
                    type = "DEBIT",
                    title = "Paid for Order #${orderId.takeLast(6).uppercase()}",
                    orderId = orderId
                )
            } else {
                // Award cashback for Online/UPI orders
                firebaseService.addWalletTransaction(
                    amount = 25.0,
                    type = "CREDIT",
                    title = "Cashback on Order #${orderId.takeLast(6).uppercase()}",
                    orderId = orderId
                )
            }

            cartManager.clearCart()
            _isPlacingOrder.value = false
            onSuccess(orderId)
        }
    }
}

class OrderTrackingViewModel(
    private val firebaseService: FirebaseService
) : ViewModel() {

    private val _order = MutableStateFlow<Order?>(null)
    val order: StateFlow<Order?> = _order.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _chatInput = MutableStateFlow("")
    val chatInput: StateFlow<String> = _chatInput.asStateFlow()

    fun startTrackingOrder(orderId: String) {
        viewModelScope.launch {
            firebaseService.getOrderFlow(orderId).collect { currentOrder ->
                _order.value = currentOrder
            }
        }
        viewModelScope.launch {
            firebaseService.getChatMessagesFlow(orderId).collect { msgs ->
                _chatMessages.value = msgs
            }
        }
    }
    
    fun cancelOrder() {
        val currentOrder = _order.value ?: return
        if (currentOrder.status == OrderStatus.PLACED) {
            viewModelScope.launch {
                firebaseService.updateOrderStatus(currentOrder.id, OrderStatus.CANCELLED)
            }
        }
    }

    fun setChatInput(text: String) { _chatInput.value = text }

    fun sendChatMessage(customText: String? = null) {
        val text = (customText ?: _chatInput.value).trim()
        val currentOrder = _order.value ?: return
        if (text.isBlank()) return

        viewModelScope.launch {
            val msg = ChatMessage(
                orderId = currentOrder.id,
                senderId = firebaseService.currentUserId,
                senderName = currentOrder.customerName.ifBlank { "Customer" },
                senderRole = "CUSTOMER",
                message = text,
                timestamp = System.currentTimeMillis()
            )
            firebaseService.sendChatMessage(msg)
            if (customText == null) {
                _chatInput.value = ""
            }

            // Contextual Auto-reply from Delivery Partner or AI Support Assistant
            delay(1200)
            val replyText = when {
                text.contains("where", ignoreCase = true) || text.contains("location", ignoreCase = true) || text.contains("time", ignoreCase = true) || text.contains("reach", ignoreCase = true) ->
                    "I am approaching your street now! Will reach in 3-5 minutes."
                text.contains("door", ignoreCase = true) || text.contains("bell", ignoreCase = true) || text.contains("gate", ignoreCase = true) || text.contains("security", ignoreCase = true) ->
                    "Got it! I will leave it at the gate/door as instructed."
                text.contains("call", ignoreCase = true) || text.contains("phone", ignoreCase = true) ->
                    "Sure thing! I will give you a call as soon as I arrive."
                else ->
                    "Thank you! Your food is packed in insulated thermal bag and on the way."
            }

            val reply = ChatMessage(
                orderId = currentOrder.id,
                senderId = "driver_101",
                senderName = currentOrder.deliveryPartnerName,
                senderRole = "DELIVERY_PARTNER",
                message = replyText,
                timestamp = System.currentTimeMillis()
            )
            firebaseService.sendChatMessage(reply)
        }
    }

    fun submitRating(rating: Double, review: String) {
        val currentOrder = _order.value ?: return
        viewModelScope.launch {
            firebaseService.submitReview(
                orderId = currentOrder.id,
                restaurantId = currentOrder.restaurantId,
                rating = rating,
                comment = review
            )
        }
    }
}

class ProfileViewModel(
    private val firebaseService: FirebaseService
) : ViewModel() {

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    private val _ordersHistory = MutableStateFlow<List<Order>>(emptyList())
    val ordersHistory: StateFlow<List<Order>> = _ordersHistory.asStateFlow()

    private val _walletBalance = MutableStateFlow(0.0)
    val walletBalance: StateFlow<Double> = _walletBalance.asStateFlow()

    private val _transactions = MutableStateFlow<List<WalletTransaction>>(emptyList())
    val transactions: StateFlow<List<WalletTransaction>> = _transactions.asStateFlow()

    private val _allOfferBanners = MutableStateFlow<List<OfferBanner>>(emptyList())
    val allOfferBanners: StateFlow<List<OfferBanner>> = _allOfferBanners.asStateFlow()

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    init {
        loadUserProfile()
        loadOrderHistory()
        loadWalletData()
        loadAdminOfferBanners()
    }

    private fun loadUserProfile() {
        viewModelScope.launch {
            firebaseService.getUserProfileFlow().collect { profile ->
                _userProfile.value = profile
            }
        }
    }

    private fun loadAdminOfferBanners() {
        viewModelScope.launch {
            firebaseService.getAllOfferBannersFlow().collect { list ->
                _allOfferBanners.value = list
            }
        }
    }

    fun saveOfferBanner(banner: OfferBanner) {
        viewModelScope.launch {
            firebaseService.saveOfferBanner(banner)
        }
    }

    fun deleteOfferBanner(bannerId: String) {
        viewModelScope.launch {
            firebaseService.deleteOfferBanner(bannerId)
        }
    }

    fun toggleUserRole() {
        val current = _userProfile.value ?: return
        val newRole = if (current.role == "ADMIN") "CUSTOMER" else "ADMIN"
        viewModelScope.launch {
            val updated = current.copy(role = newRole)
            firebaseService.saveUserProfile(updated)
        }
    }

    fun loadOrderHistory() {
        viewModelScope.launch {
            firebaseService.getCustomerOrdersFlow().collect { list ->
                _ordersHistory.value = list
            }
        }
    }

    private fun loadWalletData() {
        viewModelScope.launch {
            firebaseService.getWalletBalanceFlow().collect { bal ->
                _walletBalance.value = bal
            }
        }
        viewModelScope.launch {
            firebaseService.getTransactionsFlow().collect { list ->
                _transactions.value = list
            }
        }
    }

    fun addWalletMoney(amount: Double) {
        firebaseService.addWalletTransaction(
            amount = amount,
            type = "CREDIT",
            title = "Wallet Top-up via Instant UPI"
        )
    }

    fun updateProfile(name: String, phone: String, email: String, address: Address) {
        viewModelScope.launch {
            val current = firebaseService.getUserProfileFlow().firstOrNull() ?: UserProfile()
            val updated = current.copy(
                name = name,
                phone = phone,
                email = email,
                defaultAddress = address
            )
            firebaseService.saveUserProfile(updated)
        }
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }
}
