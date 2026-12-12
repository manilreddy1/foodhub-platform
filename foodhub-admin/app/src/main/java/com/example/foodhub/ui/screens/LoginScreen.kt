package com.example.foodhub.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@Composable
fun LoginScreen(
    viewModel: AdminViewModel,
    onLoginSuccess: ((email: String, role: String) -> Unit)? = null
) {
    val currentPortal by viewModel.currentPortal.collectAsState()
    val isTwoFactorPending by viewModel.isTwoFactorPending.collectAsState()
    val pending2FaCode by viewModel.pending2FaCode.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val mandatory2FAEnabled by viewModel.mandatory2FAEnabled.collectAsState()

    val securityNotifications by viewModel.securityNotifications.collectAsState()
    val latestNotificationBanner by viewModel.latestNotificationBanner.collectAsState()
    var showNotificationDrawer by remember { mutableStateOf(false) }

    val isAuthLoading by viewModel.isAuthLoading.collectAsState()
    val authMode by viewModel.authMode.collectAsState() // SIGN_IN, REGISTER, FORGOT_PASSWORD
    val lockoutSecondsRemaining by viewModel.lockoutSecondsRemaining.collectAsState()
    val otpTimerSeconds by viewModel.otpTimerSeconds.collectAsState()
    val infoSuccessMsg by viewModel.infoSuccessMsg.collectAsState()

    var userIdentifier by remember(currentPortal) {
        mutableStateOf("")
    }

    var passwordOrPin by remember(currentPortal) {
        mutableStateOf("")
    }

    var showPassword by remember { mutableStateOf(false) }

    var selectedRole by remember(currentPortal) {
        mutableStateOf(
            when (currentPortal) {
                "ADMIN_PORTAL" -> "SUPER_ADMIN"
                "RESTAURANT_PORTAL" -> "RESTAURANT_OWNER"
                "DELIVERY_PORTAL" -> "DELIVERY_DRIVER"
                "CUSTOMER_PORTAL" -> "CUSTOMER_USER"
                else -> "SUPER_ADMIN"
            }
        )
    }

    // Sign up specific fields
    var regFullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regTermsAccepted by remember { mutableStateOf(true) }

    // Forgot password specific fields
    var resetEmail by remember { mutableStateOf("") }

    var enteredOtpCode by remember { mutableStateOf("") }
    var require2FaCheck by remember { mutableStateOf(mandatory2FAEnabled) }

    // Password strength check
    val activePass = if (authMode == "REGISTER") regPassword else passwordOrPin
    val hasMinLength = activePass.length >= 8
    val hasUppercase = activePass.any { it.isUpperCase() }
    val hasDigit = activePass.any { it.isDigit() }
    val hasSpecial = activePass.any { !it.isLetterOrDigit() }

    val strengthScore = listOf(hasMinLength, hasUppercase, hasDigit, hasSpecial).count { it }
    val strengthLabel = when (strengthScore) {
        0, 1 -> "Weak Security"
        2 -> "Moderate"
        3 -> "Strong"
        else -> "Secure AES-256"
    }
    val strengthColor = when (strengthScore) {
        0, 1 -> StatusRed
        2 -> StatusAmber
        3 -> StatusBlue
        else -> StatusGreen
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(AdminNavyDark, Color(0xFF141822))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Animated Top Push Notification Alert Banner
        AnimatedVisibility(
            visible = latestNotificationBanner != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp, start = 16.dp, end = 16.dp)
        ) {
            latestNotificationBanner?.let { notif ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, FoodHubOrange),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            notif.otpCode?.let { code ->
                                enteredOtpCode = code
                            }
                            viewModel.dismissNotificationBanner()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(FoodHubOrange.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Notification",
                                tint = FoodHubOrange,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = notif.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = notif.timestamp,
                                    fontSize = 10.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = notif.message,
                                fontSize = 12.sp,
                                color = Color(0xFFE2E8F0)
                            )
                            if (notif.otpCode != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "👉 Tap banner to autofill OTP: ${notif.otpCode}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FoodHubOrange
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = { viewModel.dismissNotificationBanner() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Logo & Branding with Notification Bell Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(FoodHubOrange, FoodHubOrangeDark)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fastfood,
                            contentDescription = "FoodHub Logo",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FoodHub Ecosystem",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = "Unified Multi-App Authentication Portal",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8),
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Application Portal Selector Cards
            Text(
                text = "SELECT APPLICATION PORTAL",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF94A3B8),
                letterSpacing = 1.sp,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PortalChoiceChip(
                    title = "Control Center",
                    icon = Icons.Default.AdminPanelSettings,
                    isSelected = currentPortal == "ADMIN_PORTAL",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.setPortal("ADMIN_PORTAL") }
                )
                PortalChoiceChip(
                    title = "Restaurant",
                    icon = Icons.Default.Store,
                    isSelected = currentPortal == "RESTAURANT_PORTAL",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.setPortal("RESTAURANT_PORTAL") }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PortalChoiceChip(
                    title = "Delivery Partner",
                    icon = Icons.Default.TwoWheeler,
                    isSelected = currentPortal == "DELIVERY_PORTAL",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.setPortal("DELIVERY_PORTAL") }
                )
                PortalChoiceChip(
                    title = "Customer Portal",
                    icon = Icons.Default.Person,
                    isSelected = currentPortal == "CUSTOMER_PORTAL",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.setPortal("CUSTOMER_PORTAL") }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Main Auth Form Card or 2FA Verification Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF232733)),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isTwoFactorPending) {
                        // 2FA OTP Screen Mode
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(onClick = { viewModel.cancelTwoFactor() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Two-Factor Verification",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(FoodHubOrange.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = FoodHubOrange, modifier = Modifier.size(28.dp))
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Security verification required for $userIdentifier",
                            fontSize = 13.sp,
                            color = Color(0xFFCBD5E1),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Enter the 6-digit security code sent to your registered contact",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Live OTP Expiry Timer Countdown
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (otpTimerSeconds > 0) "OTP Expires in ${otpTimerSeconds}s" else "OTP Code Expired",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (otpTimerSeconds > 0) StatusAmber else StatusRed
                            )
                            if (otpTimerSeconds <= 0) {
                                Spacer(modifier = Modifier.width(12.dp))
                                TextButton(
                                    onClick = { viewModel.resendOtpCode() },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Resend Code", fontSize = 12.sp, color = FoodHubOrange, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = enteredOtpCode,
                            onValueChange = { if (it.length <= 6) enteredOtpCode = it },
                            label = { Text("6-Digit Security OTP") },
                            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = FoodHubOrange) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("otp_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FoodHubOrange,
                                unfocusedBorderColor = Color(0xFF475569),
                                focusedLabelColor = FoodHubOrange,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        if (authError != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = authError!!,
                                fontSize = 12.sp,
                                color = StatusRed,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                val success = viewModel.verifyTwoFactorCode(enteredOtpCode)
                                if (success && onLoginSuccess != null) {
                                    onLoginSuccess(userIdentifier, selectedRole)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("verify_otp_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verify & Access Portal", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }

                    } else {
                        Text("Admin Portal Login", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(16.dp))

                        // Informational success banner
                        if (infoSuccessMsg != null) {
                            Surface(
                                color = StatusGreen.copy(alpha = 0.15f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, StatusGreen),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = infoSuccessMsg!!,
                                        fontSize = 12.sp,
                                        color = StatusGreen,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // Account Lockout Banner
                        if (lockoutSecondsRemaining > 0) {
                            Surface(
                                color = StatusRed.copy(alpha = 0.15f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, StatusRed),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = StatusRed, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Security Lockout active. Retry in ${lockoutSecondsRemaining}s",
                                        fontSize = 12.sp,
                                        color = StatusRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        when (authMode) {
                            "REGISTER" -> {
                                // Full Production Registration Form
                                Text(
                                    text = "Create New Ecosystem Account",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.align(Alignment.Start)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = regFullName,
                                    onValueChange = { regFullName = it; viewModel.clearAuthError() },
                                    label = { Text("Full Name") },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = FoodHubOrange) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_name_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FoodHubOrange,
                                        unfocusedBorderColor = Color(0xFF475569),
                                        focusedLabelColor = FoodHubOrange,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = regEmail,
                                    onValueChange = { regEmail = it; viewModel.clearAuthError() },
                                    label = { Text("Official Email Address") },
                                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = FoodHubOrange) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_email_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FoodHubOrange,
                                        unfocusedBorderColor = Color(0xFF475569),
                                        focusedLabelColor = FoodHubOrange,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "ASSIGN PORTAL ROLE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF94A3B8),
                                    modifier = Modifier.align(Alignment.Start)
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                when (currentPortal) {
                                    "ADMIN_PORTAL" -> {
                                        RoleSelectorRow(
                                            roles = listOf("SUPER_ADMIN" to "Super Admin", "OPS_ADMIN" to "Ops Manager"),
                                            selectedRole = selectedRole,
                                            onSelect = { selectedRole = it }
                                        )
                                    }
                                    "RESTAURANT_PORTAL" -> {
                                        RoleSelectorRow(
                                            roles = listOf("RESTAURANT_OWNER" to "Store Owner", "RESTAURANT_MANAGER" to "Manager"),
                                            selectedRole = selectedRole,
                                            onSelect = { selectedRole = it }
                                        )
                                    }
                                    "DELIVERY_PORTAL" -> {
                                        RoleSelectorRow(
                                            roles = listOf("DELIVERY_DRIVER" to "Delivery Driver", "FLEET_MANAGER" to "Fleet Manager"),
                                            selectedRole = selectedRole,
                                            onSelect = { selectedRole = it }
                                        )
                                    }
                                    else -> {
                                        RoleSelectorRow(
                                            roles = listOf("CUSTOMER_USER" to "Customer", "VIP_MEMBER" to "VIP Member"),
                                            selectedRole = selectedRole,
                                            onSelect = { selectedRole = it }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = regPassword,
                                    onValueChange = { regPassword = it; viewModel.clearAuthError() },
                                    label = { Text("Password (Min 8 Chars)") },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = FoodHubOrange) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_pass_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FoodHubOrange,
                                        unfocusedBorderColor = Color(0xFF475569),
                                        focusedLabelColor = FoodHubOrange,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = regConfirmPassword,
                                    onValueChange = { regConfirmPassword = it; viewModel.clearAuthError() },
                                    label = { Text("Confirm Password") },
                                    leadingIcon = { Icon(Icons.Default.LockReset, contentDescription = null, tint = FoodHubOrange) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_confirm_pass_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FoodHubOrange,
                                        unfocusedBorderColor = Color(0xFF475569),
                                        focusedLabelColor = FoodHubOrange,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = regTermsAccepted,
                                        onCheckedChange = { regTermsAccepted = it },
                                        colors = CheckboxDefaults.colors(checkedColor = FoodHubOrange)
                                    )
                                    Text(
                                        text = "I agree to the Security Terms & Compliance Policies",
                                        fontSize = 11.sp,
                                        color = Color(0xFFCBD5E1)
                                    )
                                }

                                if (authError != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = authError!!,
                                        fontSize = 12.sp,
                                        color = StatusRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        if (regTermsAccepted) {
                                            viewModel.registerNewAccount(
                                                fullName = regFullName,
                                                email = regEmail,
                                                pass = regPassword,
                                                confirmPass = regConfirmPassword,
                                                role = selectedRole,
                                                portal = currentPortal
                                            )
                                        }
                                    },
                                    enabled = !isAuthLoading && regTermsAccepted,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("submit_register_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (isAuthLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Creating Real Account...", fontSize = 14.sp)
                                    } else {
                                        Icon(Icons.Default.AppRegistration, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Register Real Production Account", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            "FORGOT_PASSWORD" -> {
                                Text(
                                    text = "Reset Account Password",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.align(Alignment.Start)
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Enter your registered email address below. We will send a real Firebase security reset link.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8),
                                    modifier = Modifier.align(Alignment.Start)
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                OutlinedTextField(
                                    value = resetEmail,
                                    onValueChange = { resetEmail = it; viewModel.clearAuthError() },
                                    label = { Text("Registered Email Address") },
                                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = FoodHubOrange) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("forgot_email_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FoodHubOrange,
                                        unfocusedBorderColor = Color(0xFF475569),
                                        focusedLabelColor = FoodHubOrange,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )

                                if (authError != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = authError!!,
                                        fontSize = 12.sp,
                                        color = StatusRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = { viewModel.sendPasswordReset(resetEmail) },
                                    enabled = !isAuthLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("send_reset_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (isAuthLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Sending Request...", fontSize = 14.sp)
                                    } else {
                                        Icon(Icons.Default.MarkEmailRead, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Send Password Reset Email", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            else -> {
                                // SIGN_IN MODE
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val portalTitle = when (currentPortal) {
                                        "ADMIN_PORTAL" -> "Control Center Sign In"
                                        "RESTAURANT_PORTAL" -> "Restaurant Merchant Sign In"
                                        "DELIVERY_PORTAL" -> "Delivery Partner Sign In"
                                        "CUSTOMER_PORTAL" -> "Customer Portal Sign In"
                                        else -> "Sign In"
                                    }
                                    Text(
                                        text = portalTitle,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Role Selector per portal
                                when (currentPortal) {
                                    "ADMIN_PORTAL" -> {
                                        RoleSelectorRow(
                                            roles = listOf(
                                                "SUPER_ADMIN" to "Super Admin",
                                                "OPS_ADMIN" to "Ops Manager",
                                                "FINANCE_LEAD" to "Finance Lead",
                                                "SUPPORT_LEAD" to "Support Lead"
                                            ),
                                            selectedRole = selectedRole,
                                            onSelect = { selectedRole = it }
                                        )
                                    }
                                    "RESTAURANT_PORTAL" -> {
                                        RoleSelectorRow(
                                            roles = listOf(
                                                "RESTAURANT_OWNER" to "Restaurant Owner",
                                                "RESTAURANT_MANAGER" to "Store Manager",
                                                "KITCHEN_LEAD" to "Kitchen Lead"
                                            ),
                                            selectedRole = selectedRole,
                                            onSelect = { selectedRole = it }
                                        )
                                    }
                                    "DELIVERY_PORTAL" -> {
                                        RoleSelectorRow(
                                            roles = listOf(
                                                "DELIVERY_DRIVER" to "Delivery Partner",
                                                "FLEET_MANAGER" to "Fleet Manager"
                                            ),
                                            selectedRole = selectedRole,
                                            onSelect = { selectedRole = it }
                                        )
                                    }
                                    "CUSTOMER_PORTAL" -> {
                                        RoleSelectorRow(
                                            roles = listOf(
                                                "CUSTOMER_USER" to "Customer Account",
                                                "VIP_MEMBER" to "VIP Member"
                                            ),
                                            selectedRole = selectedRole,
                                            onSelect = { selectedRole = it }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Identifier Field
                                val identifierLabel = when (currentPortal) {
                                    "ADMIN_PORTAL" -> "Corporate Email Address"
                                    "RESTAURANT_PORTAL" -> "Merchant Email or FSSAI License No."
                                    "DELIVERY_PORTAL" -> "Mobile Number or Driver ID"
                                    "CUSTOMER_PORTAL" -> "Registered Phone or Email"
                                    else -> "Email Address"
                                }

                                OutlinedTextField(
                                    value = userIdentifier,
                                    onValueChange = {
                                        userIdentifier = it
                                        viewModel.clearAuthError()
                                    },
                                    label = { Text(identifierLabel) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when (currentPortal) {
                                                "DELIVERY_PORTAL" -> Icons.Default.Phone
                                                "RESTAURANT_PORTAL" -> Icons.Default.Store
                                                else -> Icons.Default.Email
                                            },
                                            contentDescription = null,
                                            tint = FoodHubOrange
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("user_identifier_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FoodHubOrange,
                                        unfocusedBorderColor = Color(0xFF475569),
                                        focusedLabelColor = FoodHubOrange,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Password / PIN Field
                                val passwordLabel = if (currentPortal == "DELIVERY_PORTAL") "4-Digit Security PIN" else "Account Password"

                                OutlinedTextField(
                                    value = passwordOrPin,
                                    onValueChange = {
                                        passwordOrPin = it
                                        viewModel.clearAuthError()
                                    },
                                    label = { Text(passwordLabel) },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = FoodHubOrange) },
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "Toggle password",
                                                tint = Color(0xFF94A3B8)
                                            )
                                        }
                                    },
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("password_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FoodHubOrange,
                                        unfocusedBorderColor = Color(0xFF475569),
                                        focusedLabelColor = FoodHubOrange,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )

                                if (currentPortal != "DELIVERY_PORTAL") {
                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Password Strength Visualizer Indicator
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = "Password Security Level:", fontSize = 11.sp, color = Color(0xFF94A3B8))
                                            Text(text = strengthLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = strengthColor)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { (strengthScore / 4f).coerceIn(0.1f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                            color = strengthColor,
                                            trackColor = Color(0xFF1E222D)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Criteria checklist pills
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            StrengthCriterionChip(label = "8+ Chars", isMet = hasMinLength)
                                            StrengthCriterionChip(label = "A-Z", isMet = hasUppercase)
                                            StrengthCriterionChip(label = "0-9", isMet = hasDigit)
                                            StrengthCriterionChip(label = "@#$", isMet = hasSpecial)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Mandatory / Optional 2FA Checkbox
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = require2FaCheck,
                                        onCheckedChange = { require2FaCheck = it },
                                        colors = CheckboxDefaults.colors(checkedColor = FoodHubOrange)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Column {
                                        Text(
                                            text = "Enable Two-Factor Authentication (2FA OTP)",
                                            fontSize = 12.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Generates a 6-digit security token upon sign in",
                                            fontSize = 10.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                }

                                if (authError != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = authError!!,
                                        fontSize = 12.sp,
                                        color = StatusRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                // Submit Button
                                Button(
                                    onClick = {
                                        viewModel.authenticateWithStrongAuth(
                                            portal = currentPortal,
                                            identifier = userIdentifier,
                                            passwordOrPin = passwordOrPin,
                                            role = selectedRole,
                                            bypass2FA = !require2FaCheck
                                        )
                                        if (!require2FaCheck && lockoutSecondsRemaining <= 0) {
                                            onLoginSuccess?.invoke(userIdentifier, selectedRole)
                                        }
                                    },
                                    enabled = lockoutSecondsRemaining <= 0 && !isAuthLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("login_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (isAuthLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Authenticating with Firebase...", fontSize = 14.sp)
                                    } else {
                                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (require2FaCheck) "Proceed to 2FA Verification" else "Sign In Securely",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Security Compliance Banner
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "AES-256 Encrypted Session • TLS 1.3 Audit Logged",
                    fontSize = 10.sp,
                    color = Color(0xFF64748B)
                )
            }
        }


    }
}

@Composable
private fun PortalChoiceChip(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (isSelected) FoodHubOrange else Color(0xFF1E222D),
        shape = RoundedCornerShape(12.dp),
        border = if (!isSelected) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)) else null,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else Color(0xFF94A3B8),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color.White else Color(0xFFCBD5E1)
            )
        }
    }
}

@Composable
private fun RoleSelectorRow(
    roles: List<Pair<String, String>>,
    selectedRole: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        roles.chunked(2).forEach { rowRoles ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowRoles.forEach { (roleKey, roleLabel) ->
                    FilterChip(
                        selected = selectedRole == roleKey,
                        onClick = { onSelect(roleKey) },
                        label = { Text(roleLabel, fontSize = 11.sp) },
                        leadingIcon = {
                            if (selectedRole == roleKey) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FoodHubOrange,
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF1E222D),
                            labelColor = Color(0xFF94A3B8)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun StrengthCriterionChip(
    label: String,
    isMet: Boolean
) {
    Surface(
        color = if (isMet) StatusGreen.copy(alpha = 0.2f) else Color(0xFF1E222D),
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (isMet) StatusGreen else Color(0xFF334155))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isMet) Icons.Default.Check else Icons.Default.Close,
                contentDescription = null,
                tint = if (isMet) StatusGreen else Color(0xFF64748B),
                modifier = Modifier.size(10.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = label,
                fontSize = 9.sp,
                color = if (isMet) StatusGreen else Color(0xFF64748B),
                fontWeight = FontWeight.Bold
            )
        }
    }
}
