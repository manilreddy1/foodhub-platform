package com.example.ui.screens

import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.theme.BentoBgDark
import com.example.ui.theme.BentoBorder
import com.example.ui.theme.BentoCardDark
import com.example.ui.theme.BentoGreen
import com.example.ui.theme.BentoPurpleAccent
import com.example.ui.theme.BentoPurpleDark
import com.example.ui.theme.BentoTextMuted
import com.example.ui.theme.BentoTextWhite
import com.example.ui.viewmodel.PartnerViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: PartnerViewModel,
    onLoginSuccess: (phone: String, name: String) -> Unit = { _, _ -> }
) {
    val localCtx = androidx.compose.ui.platform.LocalContext.current
    // Top Tabs: 0 -> Mobile OTP, 1 -> Email Sign In, 2 -> Google SSO
    var selectedSignInTab by remember { mutableIntStateOf(1) }

    // Toggle for Sign Up section at bottom
    var isSignUpSectionActive by remember { mutableStateOf(false) }

    // Phone OTP state for Sign In
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var activeGeneratedOtp by remember { mutableStateOf("") }
    var isOtpSent by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableIntStateOf(0) }

    // Email/Password state for Sign In
    var signInEmailInput by remember { mutableStateOf("") }
    var signInPasswordInput by remember { mutableStateOf("") }
    var isSignInPasswordVisible by remember { mutableStateOf(false) }

    // Forgot Password state
    var isForgotPasswordActive by remember { mutableStateOf(false) }
    var forgotPasswordEmailInput by remember { mutableStateOf("") }
    var forgotPasswordSuccessMessage by remember { mutableStateOf<String?>(null) }

    // --- STRICT SIGN UP / REGISTRATION STATE ---
    var signUpStep by remember { mutableIntStateOf(1) } // 1: Identity & OTP, 2: KYC Docs & Vehicle, 3: Bank Account, 4: Password & Security
    var signUpNameInput by remember { mutableStateOf("") }
    var signUpPhoneInput by remember { mutableStateOf("") }
    var signUpPhoneOtpInput by remember { mutableStateOf("") }
    var signUpPhoneGeneratedOtp by remember { mutableStateOf("") }
    var isSignUpPhoneOtpSent by remember { mutableStateOf(false) }
    var isSignUpPhoneVerified by remember { mutableStateOf(true) }
    var signUpTimerSeconds by remember { mutableIntStateOf(0) }

    var signUpEmailInput by remember { mutableStateOf("") }
    var signUpLicenseInput by remember { mutableStateOf("") }
    var signUpVehicleType by remember { mutableStateOf("Motorcycle") }
    var signUpVehicleNumberInput by remember { mutableStateOf("") }
    var signUpAadhaarInput by remember { mutableStateOf("") }
    var signUpBankAccountInput by remember { mutableStateOf("") }
    var signUpIfscInput by remember { mutableStateOf("") }
    var signUpUpiInput by remember { mutableStateOf("") }

    var signUpPasswordInput by remember { mutableStateOf("") }
    var signUpConfirmPasswordInput by remember { mutableStateOf("") }
    var isSignUpPasswordVisible by remember { mutableStateOf(false) }
    var isAuditConsentChecked by remember { mutableStateOf(false) }
    var vehicleDropdownExpanded by remember { mutableStateOf(false) }

    // UI Feedback state
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val vehicleOptions = listOf("Motorcycle", "EV Scooter", "Bicycle", "Auto Rickshaw")

    // Timer countdown for Sign In OTP
    LaunchedEffect(timerSeconds) {
        if (timerSeconds > 0) {
            delay(1000L)
            timerSeconds--
        }
    }

    // Timer countdown for Sign Up Mobile OTP
    LaunchedEffect(signUpTimerSeconds) {
        if (signUpTimerSeconds > 0) {
            delay(1000L)
            signUpTimerSeconds--
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BentoBgDark)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // App Branding Header
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(BentoPurpleDark)
                    .border(2.dp, BentoPurpleAccent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_delivery_app_icon),
                    contentDescription = "FoodHub Delivery Partner Logo",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "FoodHub Partner Fleet",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = BentoTextWhite
            )

            Text(
                text = "Driver Sign In & Strict Documented Fleet Onboarding",
                fontSize = 13.sp,
                color = BentoTextMuted
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Global Error Banner
            errorMessage?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3B151A)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFF6B6B))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = err, fontSize = 13.sp, color = Color(0xFFFFD1D1), fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    }
                }
            }

            if (!isSignUpSectionActive) {
                // =========================================================
                // MAIN SIGN IN SECTION
                // =========================================================

                if (isForgotPasswordActive) {
                    // --- FORGOT PASSWORD FLOW (SENDS RESET EMAIL TO MAIL) ---
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BentoBorder, RoundedCornerShape(24.dp)),
                        colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = BentoPurpleAccent, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Reset Partner Password",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BentoTextWhite
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Enter your registered email address. We will send password reset instructions directly to your email inbox.",
                                fontSize = 13.sp,
                                color = BentoTextMuted
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            forgotPasswordSuccessMessage?.let { msg ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = BentoGreen.copy(alpha = 0.15f)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, BentoGreen),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BentoGreen)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = msg,
                                            fontSize = 13.sp,
                                            color = BentoTextWhite,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = forgotPasswordEmailInput,
                                onValueChange = {
                                    forgotPasswordEmailInput = it
                                    errorMessage = null
                                    forgotPasswordSuccessMessage = null
                                },
                                label = { Text("Registered Email Address") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = BentoPurpleAccent) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BentoPurpleAccent,
                                    unfocusedBorderColor = BentoBorder,
                                    focusedLabelColor = BentoPurpleAccent,
                                    unfocusedLabelColor = BentoTextMuted
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Button(
                                onClick = {
                                    val email = forgotPasswordEmailInput.trim()
                                    if (email.isBlank()) {
                                        errorMessage = "Please enter your registered email address."
                                        return@Button
                                    }
                                    if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                                        errorMessage = "Please enter a valid email address."
                                        return@Button
                                    }

                                    isLoading = true
                                    viewModel.sendPasswordResetEmail(email) { success, resultMsg ->
                                        isLoading = false
                                        if (success) {
                                            forgotPasswordSuccessMessage = resultMsg
                                            errorMessage = null
                                        } else {
                                            errorMessage = resultMsg
                                            forgotPasswordSuccessMessage = null
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BentoPurpleAccent),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = BentoPurpleDark)
                                } else {
                                    Text("Send Reset Link to Mail", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BentoPurpleDark)
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        isForgotPasswordActive = false
                                        errorMessage = null
                                        forgotPasswordSuccessMessage = null
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("← Back to Sign In", fontSize = 13.sp, color = BentoPurpleAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // Top Sign-In Tabs (2 tabs: Mobile OTP and Password Sign In)
                    TabRow(
                        selectedTabIndex = selectedSignInTab,
                        containerColor = BentoCardDark,
                        contentColor = BentoPurpleAccent,
                        indicator = { tabPositions ->
                            if (selectedSignInTab < tabPositions.size) {
                                TabRowDefaults.SecondaryIndicator(
                                    Modifier.tabIndicatorOffset(tabPositions[selectedSignInTab]),
                                    color = BentoPurpleAccent
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, BentoBorder, RoundedCornerShape(16.dp))
                    ) {
                        Tab(
                            selected = selectedSignInTab == 0,
                            onClick = {
                                selectedSignInTab = 0
                                errorMessage = null
                            },
                            text = { Text("Mobile OTP", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (selectedSignInTab == 0) BentoPurpleAccent else BentoTextMuted) }
                        )
                        Tab(
                            selected = selectedSignInTab == 1,
                            onClick = {
                                selectedSignInTab = 1
                                errorMessage = null
                            },
                            text = { Text("Password Sign In", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (selectedSignInTab == 1) BentoPurpleAccent else BentoTextMuted) }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BentoBorder, RoundedCornerShape(24.dp)),
                        colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when (selectedSignInTab) {
                                0 -> {
                                    // --- SIGN IN TAB 0: MOBILE OTP ---
                                    Text(
                                        text = "Sign In with Mobile Number",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BentoTextWhite
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))

                                    OutlinedTextField(
                                        value = phoneInput,
                                        onValueChange = { input ->
                                            val filtered = input.filter { it.isDigit() }
                                            if (filtered.length <= 10) {
                                                phoneInput = filtered
                                                errorMessage = null
                                            }
                                        },
                                        label = { Text("10-Digit Mobile Number") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Phone, contentDescription = null, tint = BentoPurpleAccent)
                                        },
                                        prefix = { Text("+91 ", color = BentoPurpleAccent, fontWeight = FontWeight.Bold) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = BentoPurpleAccent,
                                            unfocusedBorderColor = BentoBorder,
                                            focusedLabelColor = BentoPurpleAccent,
                                            unfocusedLabelColor = BentoTextMuted
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("phone_input")
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    AnimatedVisibility(visible = isOtpSent) {
                                        Column {
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = BentoPurpleDark.copy(alpha = 0.8f)),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, BentoPurpleAccent),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 12.dp)
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                            Icon(Icons.Default.Shield, contentDescription = null, tint = BentoGreen, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("SMS DISPATCHED TO MOBILE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BentoGreen)
                                                        }
                                                        Text(
                                                            text = if (timerSeconds > 0) "Resend in ${timerSeconds}s" else "Resend Available",
                                                            fontSize = 11.sp,
                                                            color = BentoTextMuted
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = "Verification code dispatched via SMS to +91 $phoneInput. Check your mobile messages inbox.",
                                                        fontSize = 12.sp,
                                                        color = BentoTextWhite
                                                    )
                                                }
                                            }

                                            OutlinedTextField(
                                                value = otpInput,
                                                onValueChange = { input ->
                                                    val filtered = input.filter { it.isDigit() }
                                                    if (filtered.length <= 6) {
                                                        otpInput = filtered
                                                        errorMessage = null
                                                    }
                                                },
                                                label = { Text("6-Digit Verification OTP") },
                                                leadingIcon = {
                                                    Icon(Icons.Default.Shield, contentDescription = null, tint = BentoGreen)
                                                },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = BentoGreen,
                                                    unfocusedBorderColor = BentoBorder,
                                                    focusedLabelColor = BentoGreen,
                                                    unfocusedLabelColor = BentoTextMuted
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("otp_input")
                                            )

                                            if (timerSeconds == 0) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            val cleanPhone = phoneInput.trim()
                                                            val act = localCtx.findActivity()
                                                            if (act != null) {
                                                                viewModel.sendPhoneOtp(cleanPhone, act) { success, msg, vid ->
                                                                    if (success) {
                                                                        activeGeneratedOtp = vid
                                                                        timerSeconds = 60
                                                                        errorMessage = null
                                                                        android.widget.Toast.makeText(localCtx, msg, android.widget.Toast.LENGTH_SHORT).show()
                                                                    } else {
                                                                        errorMessage = msg
                                                                    }
                                                                }
                                                            }
                                                        },
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = BentoPurpleAccent, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Resend Verification SMS Code", fontSize = 12.sp, color = BentoPurpleAccent, fontWeight = FontWeight.Bold)
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(14.dp))
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            val cleanPhone = phoneInput.trim()
                                            if (cleanPhone.length != 10) {
                                                errorMessage = "Please enter a valid 10-digit mobile number."
                                                return@Button
                                            }

                                            if (!isOtpSent) {
                                                val act = localCtx.findActivity()
                                                if (act != null) {
                                                    viewModel.checkPhoneAndSendOtp(cleanPhone, act) { success, msg, vid ->
                                                        if (success) {
                                                            activeGeneratedOtp = vid
                                                            isOtpSent = true
                                                            timerSeconds = 60
                                                            errorMessage = null
                                                            android.widget.Toast.makeText(localCtx, msg, android.widget.Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            errorMessage = msg
                                                        }
                                                    }
                                                }
                                            } else {
                                                isLoading = true
                                                viewModel.verifyOtp(activeGeneratedOtp, otpInput.trim()) { success, msg ->
                                                    if (success) {
                                                        viewModel.loginWithMobile(cleanPhone) { success ->
                                                            if (success) {
                                                                onLoginSuccess("+91 $cleanPhone", "Partner Driver")
                                                            } else {
                                                                isLoading = false
                                                                errorMessage = "Profile not found."
                                                            }
                                                        }
                                                    } else {
                                                        isLoading = false
                                                        errorMessage = msg
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isLoading,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("send_otp_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = BentoPurpleAccent),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = BentoPurpleDark)
                                        } else {
                                            Text(
                                                text = if (!isOtpSent) "Send Verification SMS" else "Verify OTP & Sign In",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BentoPurpleDark
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedSignInTab = 1
                                                errorMessage = null
                                            },
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = BentoTextMuted, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Sign In with Password instead", fontSize = 12.sp, color = BentoTextMuted)
                                    }
                                }

                                1 -> {
                                    // --- SIGN IN TAB 1: PASSWORD SIGN IN ---
                                    Text(
                                        text = "Sign In with Password",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BentoTextWhite
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))

                                    OutlinedTextField(
                                        value = signInEmailInput,
                                        onValueChange = { signInEmailInput = it },
                                        label = { Text("Registered Email or Mobile") },
                                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = BentoPurpleAccent) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = BentoPurpleAccent,
                                            unfocusedBorderColor = BentoBorder,
                                            focusedLabelColor = BentoPurpleAccent,
                                            unfocusedLabelColor = BentoTextMuted
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = signInPasswordInput,
                                        onValueChange = { signInPasswordInput = it },
                                        label = { Text("Password") },
                                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = BentoPurpleAccent) },
                                        trailingIcon = {
                                            IconButton(onClick = { isSignInPasswordVisible = !isSignInPasswordVisible }) {
                                                Icon(
                                                    imageVector = if (isSignInPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                    contentDescription = null,
                                                    tint = BentoTextMuted
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        visualTransformation = if (isSignInPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = BentoPurpleAccent,
                                            unfocusedBorderColor = BentoBorder,
                                            focusedLabelColor = BentoPurpleAccent,
                                            unfocusedLabelColor = BentoTextMuted
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Text(
                                            text = "Forgot Password?",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BentoPurpleAccent,
                                            modifier = Modifier.clickable {
                                                isForgotPasswordActive = true
                                                forgotPasswordEmailInput = signInEmailInput.trim()
                                                errorMessage = null
                                                forgotPasswordSuccessMessage = null
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Button(
                                        onClick = {
                                            val identifier = signInEmailInput.trim()
                                            if (identifier.isBlank()) {
                                                errorMessage = "Please enter your registered Mobile Number or Email."
                                                return@Button
                                            }
                                            if (signInPasswordInput.isBlank()) {
                                                errorMessage = "Please enter your password."
                                                return@Button
                                            }

                                            isLoading = true
                                            viewModel.loginWithEmail(identifier, signInPasswordInput) { success ->
                                                isLoading = false
                                                if (success) {
                                                    val displayName = if (identifier.contains("@")) identifier.substringBefore("@") else "Partner Driver"
                                                    val phone = if (identifier.all { it.isDigit() }) identifier else "+919876543210"
                                                    onLoginSuccess(phone, displayName)
                                                } else {
                                                    errorMessage = "Incorrect password or credentials for registered account."
                                                }
                                            }
                                        },
                                        enabled = !isLoading,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BentoPurpleAccent),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = BentoPurpleDark)
                                        } else {
                                            Text("Sign In to Partner Fleet", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BentoPurpleDark)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // =========================================================
                // SIGN UP CALLOUT AT THE BOTTOM ("PUT IT DOWN")
                // =========================================================
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            isSignUpSectionActive = true
                            errorMessage = null
                        }
                        .border(1.dp, BentoGreen.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(BentoGreen.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Badge, contentDescription = null, tint = BentoGreen, modifier = Modifier.size(22.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "New to FoodHub Fleet?",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BentoTextWhite
                                )
                                Text(
                                    text = "Strict Driver KYC Verification & Sign Up",
                                    fontSize = 12.sp,
                                    color = BentoGreen
                                )
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = BentoGreen)
                    }
                }

            } else {

                // =========================================================
                // STRICT DRIVER VERIFICATION & SIGN UP FORM (PUD DOWN AT BOTTOM/DEDICATED)
                // =========================================================
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BentoGreen, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Header & Back to Sign In
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = BentoGreen)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Strict Fleet Sign Up", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BentoGreen)
                            }

                            Text(
                                text = "Cancel / Sign In",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoPurpleAccent,
                                modifier = Modifier.clickable {
                                    isSignUpSectionActive = false
                                    errorMessage = null
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Stepper Progress Indicator (Steps 1 to 4)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("1. Phone & ID", "2. KYC Docs", "3. Bank Payout", "4. Security").forEachIndexed { index, title ->
                                val stepNum = index + 1
                                val isActive = signUpStep == stepNum
                                val isDone = signUpStep > stepNum

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            if (stepNum < signUpStep) signUpStep = stepNum
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isDone -> BentoGreen
                                                    isActive -> BentoPurpleAccent
                                                    else -> BentoBorder
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isDone) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BentoBgDark, modifier = Modifier.size(16.dp))
                                        } else {
                                            Text("$stepNum", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BentoBgDark)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = title,
                                        fontSize = 10.sp,
                                        fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isActive || isDone) BentoTextWhite else BentoTextMuted
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        when (signUpStep) {
                            1 -> {
                                // --- STEP 1: MOBILE OTP & PERSONAL IDENTITY ---
                                Text("Step 1: Personal Identity & Mobile OTP", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)
                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = signUpNameInput,
                                    onValueChange = { signUpNameInput = it },
                                    label = { Text("Driver Full Name (Official) *") },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = BentoGreen) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BentoGreen,
                                        unfocusedBorderColor = BentoBorder,
                                        focusedLabelColor = BentoGreen,
                                        unfocusedLabelColor = BentoTextMuted
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = signUpEmailInput,
                                    onValueChange = { signUpEmailInput = it },
                                    label = { Text("Official Email Address *") },
                                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = BentoGreen) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BentoGreen,
                                        unfocusedBorderColor = BentoBorder,
                                        focusedLabelColor = BentoGreen,
                                        unfocusedLabelColor = BentoTextMuted
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = signUpPhoneInput,
                                        onValueChange = { input ->
                                            val filtered = input.filter { it.isDigit() }
                                            if (filtered.length <= 10) {
                                                signUpPhoneInput = filtered
                                                isSignUpPhoneVerified = false
                                                isSignUpPhoneOtpSent = false
                                            }
                                        },
                                        label = { Text("10-Digit Mobile Number *") },
                                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = BentoGreen) },
                                        prefix = { Text("+91 ", color = BentoGreen, fontWeight = FontWeight.Bold) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = BentoGreen,
                                            unfocusedBorderColor = BentoBorder,
                                            focusedLabelColor = BentoGreen,
                                            unfocusedLabelColor = BentoTextMuted
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (isSignUpPhoneVerified) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = BentoGreen.copy(alpha = 0.15f)),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, BentoGreen),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BentoGreen)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Mobile Number (+91 $signUpPhoneInput) Verified ✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BentoGreen)
                                        }
                                    }
                                } else {
                                    Column {
                                        if (isSignUpPhoneOtpSent) {
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = BentoPurpleDark.copy(alpha = 0.8f)),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, BentoPurpleAccent),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                        Icon(Icons.Default.Shield, contentDescription = null, tint = BentoGreen, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("SMS DISPATCHED TO +91 $signUpPhoneInput", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BentoGreen)
                                                    }
                                                    Text(if (signUpTimerSeconds > 0) "${signUpTimerSeconds}s" else "Resend", fontSize = 11.sp, color = BentoTextMuted)
                                                }
                                            }

                                            OutlinedTextField(
                                                value = signUpPhoneOtpInput,
                                                onValueChange = { input ->
                                                    val filtered = input.filter { it.isDigit() }
                                                    if (filtered.length <= 6) signUpPhoneOtpInput = filtered
                                                },
                                                label = { Text("Enter 6-Digit Mobile Verification OTP") },
                                                leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, tint = BentoGreen) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = BentoGreen,
                                                    unfocusedBorderColor = BentoBorder
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )

                                            Spacer(modifier = Modifier.height(10.dp))
                                        }

                                        Button(
                                            onClick = {
                                                if (signUpPhoneInput.trim().length != 10) {
                                                    errorMessage = "Please enter a valid 10-digit mobile number."
                                                    return@Button
                                                }

                                                if (!isSignUpPhoneOtpSent) {
                                                    val act = localCtx.findActivity()
                                                    if (act != null) {
                                                        viewModel.sendPhoneOtp(signUpPhoneInput.trim(), act) { success, msg, vid ->
                                                            if (success) {
                                                                signUpPhoneGeneratedOtp = vid
                                                                isSignUpPhoneOtpSent = true
                                                                signUpTimerSeconds = 60
                                                                errorMessage = null
                                                                android.widget.Toast.makeText(localCtx, msg, android.widget.Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                errorMessage = msg
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    viewModel.verifyOtp(signUpPhoneGeneratedOtp, signUpPhoneOtpInput.trim()) { success, msg ->
                                                        if (success) {
                                                            isSignUpPhoneVerified = true
                                                            errorMessage = null
                                                        } else {
                                                            errorMessage = msg
                                                        }
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = BentoGreen),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(
                                                text = if (!isSignUpPhoneOtpSent) "Send Mobile Verification OTP" else "Verify Mobile OTP",
                                                fontWeight = FontWeight.Bold,
                                                color = BentoBgDark
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        if (signUpNameInput.trim().length < 3) {
                                            errorMessage = "Full Name must be at least 3 characters."
                                            return@Button
                                        }
                                        if (!Patterns.EMAIL_ADDRESS.matcher(signUpEmailInput.trim()).matches()) {
                                            errorMessage = "Please enter a valid official email address."
                                            return@Button
                                        }
                                        if (!isSignUpPhoneVerified) {
                                            errorMessage = "Please verify your 10-digit mobile number via OTP."
                                            return@Button
                                        }
                                        signUpStep = 2
                                        errorMessage = null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BentoPurpleAccent),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Next: KYC Documents & Vehicle →", fontWeight = FontWeight.Bold, color = BentoPurpleDark)
                                }
                            }

                            2 -> {
                                // --- STEP 2: KYC DOCUMENTS & VEHICLE ---
                                Text("Step 2: Fleet KYC Documents & Vehicle Details", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)
                                Spacer(modifier = Modifier.height(12.dp))

                                // Driving License Number
                                OutlinedTextField(
                                    value = signUpLicenseInput,
                                    onValueChange = { signUpLicenseInput = it.uppercase() },
                                    label = { Text("Driving License (DL) Number * (e.g. DL-1420110012345)") },
                                    leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = BentoGreen) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BentoGreen,
                                        unfocusedBorderColor = BentoBorder,
                                        focusedLabelColor = BentoGreen,
                                        unfocusedLabelColor = BentoTextMuted
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Vehicle Dropdown
                                ExposedDropdownMenuBox(
                                    expanded = vehicleDropdownExpanded,
                                    onExpandedChange = { vehicleDropdownExpanded = !vehicleDropdownExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = signUpVehicleType,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Delivery Vehicle Category *") },
                                        leadingIcon = { Icon(Icons.Default.DirectionsBike, contentDescription = null, tint = BentoGreen) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = vehicleDropdownExpanded) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = BentoGreen,
                                            unfocusedBorderColor = BentoBorder,
                                            focusedLabelColor = BentoGreen,
                                            unfocusedLabelColor = BentoTextMuted
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = vehicleDropdownExpanded,
                                        onDismissRequest = { vehicleDropdownExpanded = false }
                                    ) {
                                        vehicleOptions.forEach { vehicle ->
                                            DropdownMenuItem(
                                                text = { Text(vehicle) },
                                                onClick = {
                                                    signUpVehicleType = vehicle
                                                    vehicleDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Vehicle Registration Number
                                OutlinedTextField(
                                    value = signUpVehicleNumberInput,
                                    onValueChange = { signUpVehicleNumberInput = it.uppercase() },
                                    label = { Text("Vehicle Registration (RC) Number * (e.g. KA-01-AB-1234)") },
                                    leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null, tint = BentoGreen) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BentoGreen,
                                        unfocusedBorderColor = BentoBorder,
                                        focusedLabelColor = BentoGreen,
                                        unfocusedLabelColor = BentoTextMuted
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Aadhaar Number
                                OutlinedTextField(
                                    value = signUpAadhaarInput,
                                    onValueChange = { input ->
                                        val filtered = input.filter { it.isDigit() }
                                        if (filtered.length <= 12) signUpAadhaarInput = filtered
                                    },
                                    label = { Text("12-Digit Govt Aadhaar Number *") },
                                    leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, tint = BentoGreen) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BentoGreen,
                                        unfocusedBorderColor = BentoBorder,
                                        focusedLabelColor = BentoGreen,
                                        unfocusedLabelColor = BentoTextMuted
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    OutlinedButton(
                                        onClick = { signUpStep = 1 },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("← Back", color = BentoTextWhite)
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Button(
                                        onClick = {
                                            if (signUpLicenseInput.trim().length < 10) {
                                                errorMessage = "Driving License (DL) must be at least 10 characters."
                                                return@Button
                                            }
                                            if (signUpVehicleNumberInput.trim().length < 6) {
                                                errorMessage = "Vehicle Registration Number (RC) must be at least 6 characters."
                                                return@Button
                                            }
                                            if (signUpAadhaarInput.trim().length != 12) {
                                                errorMessage = "Aadhaar Number must be exactly 12 digits."
                                                return@Button
                                            }
                                            signUpStep = 3
                                            errorMessage = null
                                        },
                                        modifier = Modifier
                                            .weight(1.5f)
                                            .height(50.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BentoPurpleAccent),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Next: Bank Payouts →", fontWeight = FontWeight.Bold, color = BentoPurpleDark)
                                    }
                                }
                            }

                            3 -> {
                                // --- STEP 3: BANK ACCOUNT & PAYOUTS ---
                                Text("Step 3: Payout Bank Account Details", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)
                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = signUpBankAccountInput,
                                    onValueChange = { input ->
                                        val filtered = input.filter { it.isDigit() }
                                        if (filtered.length <= 18) signUpBankAccountInput = filtered
                                    },
                                    label = { Text("Bank Account Number * (9 to 18 digits)") },
                                    leadingIcon = { Icon(Icons.Default.AccountBalance, contentDescription = null, tint = BentoGreen) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BentoGreen,
                                        unfocusedBorderColor = BentoBorder,
                                        focusedLabelColor = BentoGreen,
                                        unfocusedLabelColor = BentoTextMuted
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = signUpIfscInput,
                                    onValueChange = { signUpIfscInput = it.uppercase() },
                                    label = { Text("11-Character Bank IFSC Code * (e.g. SBIN0001234)") },
                                    leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null, tint = BentoGreen) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BentoGreen,
                                        unfocusedBorderColor = BentoBorder,
                                        focusedLabelColor = BentoGreen,
                                        unfocusedLabelColor = BentoTextMuted
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = signUpUpiInput,
                                    onValueChange = { signUpUpiInput = it },
                                    label = { Text("Instant Payout UPI ID (Optional)") },
                                    leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BentoGreen) },
                                    placeholder = { Text("e.g. mobile@upi") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BentoGreen,
                                        unfocusedBorderColor = BentoBorder,
                                        focusedLabelColor = BentoGreen,
                                        unfocusedLabelColor = BentoTextMuted
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    OutlinedButton(
                                        onClick = { signUpStep = 2 },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("← Back", color = BentoTextWhite)
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Button(
                                        onClick = {
                                            if (signUpBankAccountInput.trim().length < 9) {
                                                errorMessage = "Bank account number must be at least 9 digits."
                                                return@Button
                                            }
                                            if (signUpIfscInput.trim().length != 11) {
                                                errorMessage = "IFSC Code must be exactly 11 characters (e.g. SBIN0001234)."
                                                return@Button
                                            }
                                            signUpStep = 4
                                            errorMessage = null
                                        },
                                        modifier = Modifier
                                            .weight(1.5f)
                                            .height(50.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BentoPurpleAccent),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Next: Security Credentials →", fontWeight = FontWeight.Bold, color = BentoPurpleDark)
                                    }
                                }
                            }

                            4 -> {
                                // --- STEP 4: PASSWORD SECURITY & AUDIT AGREEMENT ---
                                Text("Step 4: Password Security & Fleet Audit Agreement", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)
                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = signUpPasswordInput,
                                    onValueChange = { signUpPasswordInput = it },
                                    label = { Text("Create Strong Password * (Min 8 chars)") },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = BentoGreen) },
                                    trailingIcon = {
                                        IconButton(onClick = { isSignUpPasswordVisible = !isSignUpPasswordVisible }) {
                                            Icon(
                                                imageVector = if (isSignUpPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = null,
                                                tint = BentoTextMuted
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    visualTransformation = if (isSignUpPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BentoGreen,
                                        unfocusedBorderColor = BentoBorder,
                                        focusedLabelColor = BentoGreen,
                                        unfocusedLabelColor = BentoTextMuted
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                // Password Strength Meter
                                val isPassLong = signUpPasswordInput.length >= 8
                                val hasUpper = signUpPasswordInput.any { it.isUpperCase() }
                                val hasLower = signUpPasswordInput.any { it.isLowerCase() }
                                val hasDigit = signUpPasswordInput.any { it.isDigit() }
                                val isPassStrong = isPassLong && hasUpper && hasLower && hasDigit

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Password Security Level: ", fontSize = 11.sp, color = BentoTextMuted)
                                    Text(
                                        text = if (isPassStrong) "STRONG ✓" else if (signUpPasswordInput.isNotEmpty()) "WEAK (Needs min 8 chars, Upper, Lower & Number)" else "NOT SET",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPassStrong) BentoGreen else Color(0xFFFF6B6B)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = signUpConfirmPasswordInput,
                                    onValueChange = { signUpConfirmPasswordInput = it },
                                    label = { Text("Confirm Password *") },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = BentoGreen) },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BentoGreen,
                                        unfocusedBorderColor = BentoBorder,
                                        focusedLabelColor = BentoGreen,
                                        unfocusedLabelColor = BentoTextMuted
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isAuditConsentChecked = !isAuditConsentChecked },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isAuditConsentChecked,
                                        onCheckedChange = { isAuditConsentChecked = it },
                                        colors = CheckboxDefaults.colors(checkedColor = BentoGreen)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "I certify that all document numbers (DL, RC, Aadhaar, Bank IFSC) are authentic and consent to FoodHub background identity audit.",
                                        fontSize = 11.sp,
                                        color = BentoTextWhite,
                                        lineHeight = 15.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    OutlinedButton(
                                        onClick = { signUpStep = 3 },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("← Back", color = BentoTextWhite)
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Button(
                                        onClick = {
                                            if (!isPassStrong) {
                                                errorMessage = "Password must be at least 8 characters long and contain uppercase, lowercase, and a digit."
                                                return@Button
                                            }
                                            if (signUpPasswordInput != signUpConfirmPasswordInput) {
                                                errorMessage = "Passwords do not match."
                                                return@Button
                                            }
                                            if (!isAuditConsentChecked) {
                                                errorMessage = "Please accept the Fleet Audit Agreement checkbox."
                                                return@Button
                                            }

                                            isLoading = true
                                            viewModel.signUpWithEmail(
                                                email = signUpEmailInput.trim(),
                                                pass = signUpPasswordInput,
                                                name = signUpNameInput.trim(),
                                                phone = signUpPhoneInput,
                                                vehicleType = signUpVehicleType,
                                                vehicleNumber = signUpVehicleNumberInput.trim(),
                                                licenseNo = signUpLicenseInput.trim(),
                                                aadhaarNo = signUpAadhaarInput.trim(),
                                                bankAccount = signUpBankAccountInput.trim(),
                                                ifscCode = signUpIfscInput.trim(),
                                                upiId = signUpUpiInput.trim()
                                            ) { success ->
                                                isLoading = false
                                                if (success) {
                                                    onLoginSuccess(signUpPhoneInput, signUpNameInput.trim())
                                                }
                                            }
                                        },
                                        enabled = !isLoading,
                                        modifier = Modifier
                                            .weight(2f)
                                            .height(52.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BentoGreen),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = BentoBgDark)
                                        } else {
                                            Text(
                                                text = "Submit Application & Register ✓",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BentoBgDark
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun android.content.Context.findActivity(): android.app.Activity? {
    var context = this
    while (context is android.content.ContextWrapper) {
        if (context is android.app.Activity) return context
        context = context.baseContext
    }
    return null
}
