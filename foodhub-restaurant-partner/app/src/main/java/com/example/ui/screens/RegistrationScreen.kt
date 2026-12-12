package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.example.ui.components.OSMDroidMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.FirestoreRepository
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.FoodHubSecondary

@Composable
fun RegistrationScreen(
    repository: FirestoreRepository,
    onRegistrationSubmitted: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    // Auth mode: 0 = Login with Unique ID, 1 = Register New Restaurant
    var authMode by remember { mutableStateOf(0) }

    // Login state
    var loginIdentifier by remember { mutableStateOf("") }
    var loginMethod by remember { mutableStateOf(0) } // 0 = Password, 1 = OTP
    var loginPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var loginOtpSent by remember { mutableStateOf(false) }
    var loginOtpCode by remember { mutableStateOf("") }
    var enteredLoginOtp by remember { mutableStateOf("") }
    var isSendingOtp by remember { mutableStateOf(false) }
    var isLoggingIn by remember { mutableStateOf(false) }

    // Forgot Password Flow State
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var forgotEmailOrId by remember { mutableStateOf("") }
    var forgotResetLinkSent by remember { mutableStateOf(false) }
    var forgotResetCode by remember { mutableStateOf("") }
    var forgotEnteredOtp by remember { mutableStateOf("") }
    var forgotNewPassword by remember { mutableStateOf("") }
    var forgotConfirmPassword by remember { mutableStateOf("") }
    var forgotPasswordVisible by remember { mutableStateOf(false) }
    var isResettingPassword by remember { mutableStateOf(false) }

    // Registration state
    var ownerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var regOtpSent by remember { mutableStateOf(false) }
    var regOtpCode by remember { mutableStateOf("") }
    var enteredRegOtp by remember { mutableStateOf("") }
    var isRegPhoneVerified by remember { mutableStateOf(false) }
    var isSendingRegOtp by remember { mutableStateOf(false) }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regPasswordVisible by remember { mutableStateOf(false) }

    var restaurantName by remember { mutableStateOf("") }
    var gstNumber by remember { mutableStateOf("") }
    var panNumber by remember { mutableStateOf("") }
    var bankAccount by remember { mutableStateOf("") }
    var ifscCode by remember { mutableStateOf("") }
    var upiId by remember { mutableStateOf("") }
    var fssaiLicense by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf(12.9716) }
    var longitude by remember { mutableStateOf(77.5946) }
    var timing by remember { mutableStateOf("11:00 AM - 11:00 PM") }
    var selectedCategories by remember { mutableStateOf("") }
    var packagingFee by remember { mutableStateOf("15.0") }
    var gstPercentage by remember { mutableStateOf("5.0") }
    var fssaiUploaded by remember { mutableStateOf(false) }
    var fssaiDocumentUri by remember { mutableStateOf("") }
    var restaurantBannerUri by remember { mutableStateOf("") }
    var isSubmittingRegistration by remember { mutableStateOf(false) }

    // Launchers for FSSAI Certificate & Restaurant Cover Photo
    val fssaiDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            fssaiDocumentUri = uri.toString()
            fssaiUploaded = true
        }
    }

    val restaurantPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            restaurantBannerUri = uri.toString()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Header Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner_1784912198506),
                    contentDescription = "FoodHub Hero Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column {
                        Text(
                            text = "FoodHub Partner Authentication",
                            color = FoodHubPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (authMode == 0) "Log In to Restaurant Portal" else "Register Your Restaurant",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Auth Mode Selector Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (authMode == 0) FoodHubPrimary else Color.Transparent)
                        .clickable { authMode = 0 }
                        .padding(vertical = 12.dp)
                        .testTag("auth_mode_login_tab"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🔑 Log In with ID",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (authMode == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (authMode == 1) FoodHubPrimary else Color.Transparent)
                        .clickable { authMode = 1 }
                        .padding(vertical = 12.dp)
                        .testTag("auth_mode_register_tab"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "📝 Register New",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (authMode == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (authMode == 0) {
                // =====================================
                // LOGIN WITH RESTAURANT ID / PHONE / PASSWORD FORM
                // =====================================
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = FoodHubPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Restaurant Authentication Portal",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Log in using your password or email verification code",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Sub-selector: Password vs OTP
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (loginMethod == 0) FoodHubPrimary else Color.Transparent)
                                    .clickable { loginMethod = 0 }
                                    .padding(vertical = 8.dp)
                                    .testTag("login_method_password"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Key,
                                        contentDescription = null,
                                        tint = if (loginMethod == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Password",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (loginMethod == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (loginMethod == 1) FoodHubPrimary else Color.Transparent)
                                    .clickable { loginMethod = 1 }
                                    .padding(vertical = 8.dp)
                                    .testTag("login_method_otp"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Email,
                                        contentDescription = null,
                                        tint = if (loginMethod == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Email OTP",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (loginMethod == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Common Input: Mobile / Email / Restaurant ID
                        OutlinedTextField(
                            value = loginIdentifier,
                            onValueChange = {
                                loginIdentifier = it
                                loginOtpSent = false
                                enteredLoginOtp = ""
                            },
                            label = { Text("Registered Email / Mobile / Restaurant ID") },
                            placeholder = { Text("e.g. partner@foodhub.com or 9876543210") },
                            leadingIcon = { Icon(Icons.Default.Restaurant, contentDescription = null, tint = FoodHubPrimary) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_restaurant_id_input"),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        if (loginMethod == 0) {
                            // =====================
                            // LOGIN WITH PASSWORD
                            // =====================
                            OutlinedTextField(
                                value = loginPassword,
                                onValueChange = { loginPassword = it },
                                label = { Text("Account Password") },
                                placeholder = { Text("Enter your password") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = FoodHubPrimary) },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = "Toggle password visibility",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input"),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )

                            // Forgot Password Link
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                TextButton(
                                    onClick = {
                                        forgotEmailOrId = loginIdentifier
                                        showForgotPasswordDialog = true
                                    },
                                    modifier = Modifier.testTag("forgot_password_button")
                                ) {
                                    Text(
                                        text = "Forgot Password?",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FoodHubPrimary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    if (loginIdentifier.isBlank()) {
                                        android.widget.Toast.makeText(context, "Please enter your Registered Email, Mobile, or Restaurant ID", android.widget.Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    if (loginPassword.isBlank()) {
                                        android.widget.Toast.makeText(context, "Please enter your password", android.widget.Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    isLoggingIn = true
                                    repository.loginWithPassword(loginIdentifier, loginPassword) { success, message ->
                                        isLoggingIn = false
                                        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
                                        if (success) {
                                            onRegistrationSubmitted()
                                        }
                                    }
                                },
                                enabled = !isLoggingIn && loginIdentifier.isNotBlank() && loginPassword.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("login_submit_password_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (isLoggingIn) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Authenticating...", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Log In to Portal", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        } else {
                            // =====================
                            // LOGIN WITH EMAIL / SMS OTP
                            // =====================
                            if (!loginOtpSent) {
                                Button(
                                    onClick = {
                                        if (loginIdentifier.isBlank()) {
                                            android.widget.Toast.makeText(context, "Please enter your Registered Email or Mobile", android.widget.Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        isSendingOtp = true
                                        val act = context.findActivity()
                                        if (act != null) repository.sendLoginOtp(loginIdentifier, act) { success, msg, code ->
                                            isSendingOtp = false
                                            if (success) {
                                                loginOtpSent = true
                                                loginOtpCode = code
                                                android.widget.Toast.makeText(context, "Verification code sent to $loginIdentifier", android.widget.Toast.LENGTH_SHORT).show()
                                            } else {
                                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    enabled = !isSendingOtp && loginIdentifier.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("send_login_otp_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubSecondary),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (isSendingOtp) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Sending Verification Code...", fontSize = 14.sp, color = Color.White)
                                    } else {
                                        Icon(Icons.Default.Email, contentDescription = null, tint = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Send Verification Code", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = enteredLoginOtp,
                                    onValueChange = { enteredLoginOtp = it.take(6) },
                                    label = { Text("Enter 6-Digit Verification Code") },
                                    placeholder = { Text("------") },
                                    supportingText = {
                                        Text(
                                            text = "Verification code sent to $loginIdentifier",
                                            fontSize = 11.sp,
                                            color = FoodHubPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = FoodHubPrimary) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_otp_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            val act = context.findActivity()
                                            if (act != null) repository.sendLoginOtp(loginIdentifier, act) { _, _, newCode ->
                                                loginOtpCode = newCode
                                                android.widget.Toast.makeText(context, "Resent verification code to $loginIdentifier", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    ) {
                                        Text("Resend Code", fontSize = 12.sp, color = FoodHubPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = {
                                        isLoggingIn = true
                                        repository.verifyOtp(loginOtpCode, enteredLoginOtp.trim()) { verified, errMsg ->
                                            if (verified) {
                                                repository.loginWithRestaurantId(loginIdentifier) { success, message ->
                                                    isLoggingIn = false
                                                    android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
                                                    if (success) {
                                                        onRegistrationSubmitted()
                                                    }
                                                }
                                            } else {
                                                isLoggingIn = false
                                                android.widget.Toast.makeText(context, errMsg, android.widget.Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    enabled = !isLoggingIn && enteredLoginOtp.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("login_submit_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (isLoggingIn) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Authenticating...", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Verify Code & Log In", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // =====================================
                // REGISTER NEW RESTAURANT FORM
                // =====================================
                // Step Indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StepChip(label = "1. Owner Details", active = true)
                    StepChip(label = "2. Verification", active = true)
                    StepChip(label = "3. Menu & Fees", active = true)
                }

                Spacer(modifier = Modifier.height(20.dp))

            // 1. Owner & Restaurant Information
            SectionTitle(title = "Owner & Restaurant Profile", icon = Icons.Default.Restaurant)
            
            OutlinedTextField(
                value = restaurantName,
                onValueChange = { restaurantName = it },
                label = { Text("Restaurant Name") },
                leadingIcon = { Icon(Icons.Default.Restaurant, contentDescription = null, tint = FoodHubPrimary) },
                modifier = Modifier.fillMaxWidth().testTag("restaurant_name_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = { Text("Owner Full Name") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = FoodHubPrimary) },
                modifier = Modifier.fillMaxWidth().testTag("owner_name_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                        isRegPhoneVerified = false
                        regOtpSent = false
                    },
                    label = { Text(if (isRegPhoneVerified) "Phone (Verified ✓)" else "Phone Number") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = if (isRegPhoneVerified) FoodHubSecondary else FoodHubPrimary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("phone_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = FoodHubPrimary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("email_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Create Account Password Fields for Registration
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = regPassword,
                    onValueChange = { regPassword = it },
                    label = { Text("Set Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = FoodHubPrimary) },
                    trailingIcon = {
                        IconButton(onClick = { regPasswordVisible = !regPasswordVisible }) {
                            Icon(
                                imageVector = if (regPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    visualTransformation = if (regPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("reg_password_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = regConfirmPassword,
                    onValueChange = { regConfirmPassword = it },
                    label = { Text("Confirm Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = FoodHubPrimary) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("reg_confirm_password_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Phone OTP Verification Card
            if (!isRegPhoneVerified) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (!regOtpSent) {
                            Button(
                                onClick = {
                                    if (phone.isBlank() || phone.trim().replace(" ", "").length < 10) {
                                        android.widget.Toast.makeText(context, "Please enter a valid 10-digit mobile number", android.widget.Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    isSendingRegOtp = true
                                    val act = context.findActivity()
                                    if (act != null) repository.sendRegistrationPhoneOtp(phone, act) { success, msg, code ->
                                        isSendingRegOtp = false
                                        if (success) {
                                            regOtpSent = true
                                            regOtpCode = code
                                            android.widget.Toast.makeText(context, "Registration OTP sent to +91 $phone", android.widget.Toast.LENGTH_SHORT).show()
                                        } else {
                                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                enabled = !isSendingRegOtp && phone.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubSecondary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                if (isSendingRegOtp) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sending OTP...", fontSize = 13.sp)
                                } else {
                                    Text("Verify Phone via OTP", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Text("Verification code sent to +91 $phone", fontSize = 12.sp, color = FoodHubPrimary, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = enteredRegOtp,
                                    onValueChange = { enteredRegOtp = it.take(6) },
                                    label = { Text("Enter 6-Digit OTP") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    singleLine = true
                                )
                                Button(
                                    onClick = {
                                        repository.verifyOtp(regOtpCode, enteredRegOtp.trim()) { verified, errMsg ->
                                            if (verified) {
                                                isRegPhoneVerified = true
                                                android.widget.Toast.makeText(context, "Mobile Number Verified Successfully!", android.widget.Toast.LENGTH_SHORT).show()
                                            } else {
                                                android.widget.Toast.makeText(context, errMsg, android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubSecondary),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Verify")
                                }
                            }
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = FoodHubSecondary.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FoodHubSecondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mobile Number Verified ✓ ($phone)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FoodHubSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            var isDetectingLocation by remember { mutableStateOf(false) }

            Card(
                modifier = Modifier.fillMaxWidth().height(200.dp),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                OSMDroidMap(
                    modifier = Modifier.fillMaxSize(),
                    initialLat = latitude,
                    initialLng = longitude,
                    onLocationSelected = { lat, lng ->
                        latitude = lat
                        longitude = lng
                        val newAddr = repository.getAddressFromLocation(lat, lng)
                        if (newAddr.isNotBlank()) {
                            address = newAddr
                        }
                    }
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Drag the map to select your exact location", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.material3.TextButton(onClick = {
                    isDetectingLocation = true
                    repository.fetchRealGpsLocation { loc ->
                        address = loc.fullAddress
                        latitude = loc.latitude
                        longitude = loc.longitude
                        isDetectingLocation = false
                    }
                }) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Use GPS")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Complete Address") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = FoodHubPrimary) },
                trailingIcon = {
                    androidx.compose.material3.IconButton(
                        onClick = {
                            isDetectingLocation = true
                            repository.fetchRealGpsLocation { loc ->
                                address = loc.fullAddress
                                latitude = loc.latitude
                                longitude = loc.longitude
                                isDetectingLocation = false
                            }
                        }
                    ) {
                        if (isDetectingLocation) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = FoodHubPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = "Detect GPS Location",
                                tint = FoodHubSecondary
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("address_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Business Verification (GST, PAN, FSSAI)
            SectionTitle(title = "Government Compliance Verification (Strict Engine)", icon = Icons.Default.VerifiedUser)

            val isGstValid = repository.validateGstFormat(gstNumber)
            val isPanValid = repository.validatePanFormat(panNumber)
            val isFssaiValid = repository.validateFssaiFormat(fssaiLicense)

            OutlinedTextField(
                value = gstNumber,
                onValueChange = { gstNumber = it.uppercase().take(15) },
                label = { Text("GSTIN Number (15 Alphanumeric)") },
                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = if (isGstValid) FoodHubSecondary else FoodHubPrimary) },
                trailingIcon = {
                    if (gstNumber.isNotBlank()) {
                        Icon(
                            imageVector = if (isGstValid) Icons.Default.CheckCircle else Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = if (isGstValid) FoodHubSecondary else Color.Red
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("gst_input"),
                shape = RoundedCornerShape(12.dp)
            )
            if (gstNumber.isNotBlank()) {
                Text(
                    text = if (isGstValid) "GSTIN Format Valid ✓ (State + PAN + Entity)" else "Invalid GSTIN Format (Expected e.g. 29ABCDE1234F1Z5)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGstValid) FoodHubSecondary else Color.Red,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = panNumber,
                        onValueChange = { panNumber = it.uppercase().take(10) },
                        label = { Text("PAN Card") },
                        leadingIcon = { Icon(Icons.Default.Assignment, contentDescription = null, tint = if (isPanValid) FoodHubSecondary else FoodHubPrimary) },
                        modifier = Modifier.fillMaxWidth().testTag("pan_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (panNumber.isNotBlank()) {
                        Text(
                            text = if (isPanValid) "PAN Valid ✓" else "Invalid PAN (e.g. ABCDE1234F)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPanValid) FoodHubSecondary else Color.Red,
                            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = fssaiLicense,
                        onValueChange = { fssaiLicense = it.filter { ch -> ch.isDigit() }.take(14) },
                        label = { Text("14-Digit FSSAI") },
                        leadingIcon = { Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = if (isFssaiValid) FoodHubSecondary else FoodHubPrimary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("fssai_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (fssaiLicense.isNotBlank()) {
                        Text(
                            text = if (isFssaiValid) "FSSAI Valid ✓" else "Must be 14 digits (${fssaiLicense.length}/14)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFssaiValid) FoodHubSecondary else Color.Red,
                            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // FSSAI Certificate Upload Box
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { fssaiDocLauncher.launch("image/*") },
                colors = CardDefaults.cardColors(
                    containerColor = if (fssaiUploaded) FoodHubSecondary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (fssaiUploaded) Icons.Default.CheckCircle else Icons.Default.Description,
                        contentDescription = null,
                        tint = if (fssaiUploaded) FoodHubSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (fssaiUploaded) "FSSAI License Certificate Attached ✓" else "Attach FSSAI Certificate Photo",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (fssaiUploaded) "File: ${fssaiDocumentUri.takeLast(30)}" else "Click to select clear photo/document from gallery",
                            fontSize = 12.sp,
                            color = if (fssaiUploaded) FoodHubSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { fssaiDocLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = if (fssaiUploaded) FoodHubSecondary else FoodHubPrimary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (fssaiUploaded) "Change" else "Attach", fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Restaurant Exterior/Cover Photo Upload Box
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { restaurantPhotoLauncher.launch("image/*") },
                colors = CardDefaults.cardColors(
                    containerColor = if (restaurantBannerUri.isNotBlank()) FoodHubPrimary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (restaurantBannerUri.isNotBlank()) Icons.Default.CheckCircle else Icons.Default.AddAPhoto,
                        contentDescription = null,
                        tint = if (restaurantBannerUri.isNotBlank()) FoodHubPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (restaurantBannerUri.isNotBlank()) "Restaurant Cover Photo Selected ✓" else "Upload Restaurant Banner / Logo",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (restaurantBannerUri.isNotBlank()) "Preview ready for store front" else "Click to choose restaurant banner photo from device",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { restaurantPhotoLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (restaurantBannerUri.isNotBlank()) "Change" else "Upload", fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3. Operational Timing & Charges
            SectionTitle(title = "Operating Timings & Charges", icon = Icons.Default.Schedule)

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = timing,
                    onValueChange = { timing = it },
                    label = { Text("Operating Hours") },
                    leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null, tint = FoodHubPrimary) },
                    modifier = Modifier.fillMaxWidth().testTag("timing_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = packagingFee,
                    onValueChange = { packagingFee = it },
                    label = { Text("Packaging (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("packaging_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = selectedCategories,
                onValueChange = { selectedCategories = it },
                label = { Text("Cuisine Categories (comma separated)") },
                modifier = Modifier.fillMaxWidth().testTag("categories_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // 4. Payment & Settlement Details
            SectionTitle(title = "Payment & Settlement", icon = Icons.Default.Description)

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = bankAccount,
                    onValueChange = { bankAccount = it.filter { ch -> ch.isDigit() }.take(18) },
                    label = { Text("Bank Account Number") },
                    leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FoodHubPrimary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("bank_account_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = ifscCode,
                        onValueChange = { ifscCode = it.uppercase().take(11) },
                        label = { Text("IFSC Code") },
                        modifier = Modifier.weight(1f).testTag("ifsc_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it.take(40) },
                        label = { Text("UPI ID") },
                        modifier = Modifier.weight(1f).testTag("upi_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Submit Button
            Button(
                onClick = {
                    if (restaurantName.trim().length < 3) {
                        android.widget.Toast.makeText(context, "Verification Error: Please enter valid Restaurant Name (min 3 chars)", android.widget.Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (ownerName.trim().length < 3) {
                        android.widget.Toast.makeText(context, "Verification Error: Please enter Owner Full Name", android.widget.Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (phone.trim().replace(" ", "").length < 10) {
                        android.widget.Toast.makeText(context, "Verification Error: Please enter valid 10-digit Phone Number", android.widget.Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    
                    if (!repository.validateGstFormat(gstNumber)) {
                        android.widget.Toast.makeText(context, "Verification Error: GSTIN format is invalid! Must be 15 alphanumeric (e.g. 29ABCDE1234F1Z5)", android.widget.Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if (!repository.validatePanFormat(panNumber)) {
                        android.widget.Toast.makeText(context, "Verification Error: PAN Card format is invalid! Must be 10 characters (e.g. ABCDE1234F)", android.widget.Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if (!repository.validateFssaiFormat(fssaiLicense)) {
                        android.widget.Toast.makeText(context, "Verification Error: FSSAI License must be exactly 14 digits!", android.widget.Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if (!fssaiUploaded) {
                        android.widget.Toast.makeText(context, "Verification Error: Mandatory FSSAI Certificate Document Photo is missing! Please attach photo.", android.widget.Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if (restaurantBannerUri.isBlank()) {
                        android.widget.Toast.makeText(context, "Verification Error: Mandatory Restaurant Cover/Front Photo is missing! Please upload photo.", android.widget.Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if (address.trim().length < 8) {
                        android.widget.Toast.makeText(context, "Verification Error: Please enter complete Business Address (min 8 chars)", android.widget.Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (regPassword.length < 4) {
                        android.widget.Toast.makeText(context, "Please set an account password (min 4 characters)", android.widget.Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (regPassword != regConfirmPassword) {
                        android.widget.Toast.makeText(context, "Passwords do not match!", android.widget.Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val catList = selectedCategories.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    isSubmittingRegistration = true
                    repository.registerRestaurant(
                        name = restaurantName,
                        ownerName = ownerName,
                        phone = phone,
                        email = email,
                        gstNumber = gstNumber,
                        panNumber = panNumber,
                        fssaiLicense = fssaiLicense,
                        address = address,
                        timing = timing,
                        categories = if (catList.isNotEmpty()) catList else listOf("Biryani", "North Indian", "Fast Food"),
                        imageUrl = restaurantBannerUri,
                        fssaiDocumentUri = fssaiDocumentUri,
                        packagingCharge = packagingFee.toDoubleOrNull() ?: 15.0,
                        gstPercentage = gstPercentage.toDoubleOrNull() ?: 5.0,
                        password = regPassword,
                        bankAccount = bankAccount,
                        ifscCode = ifscCode,
                        upiId = upiId,
                        latitude = latitude,
                        longitude = longitude,
                        onResult = { success, msg ->
                            isSubmittingRegistration = false
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                            if (success) {
                                onRegistrationSubmitted()
                            }
                        }
                    )
                },
                enabled = !isSubmittingRegistration,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_registration_button"),
                colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isSubmittingRegistration) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Sending Data to Database...",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                } else {
                    Text(
                        text = "Submit Partner Registration",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Forgot Password Reset Flow Dialog
    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.LockReset,
                    contentDescription = null,
                    tint = FoodHubPrimary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Reset Password",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Enter your registered Email address, Mobile number, or Restaurant ID to receive a password reset link.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = forgotEmailOrId,
                        onValueChange = { forgotEmailOrId = it },
                        label = { Text("Registered Email / Mobile / ID") },
                        placeholder = { Text("e.g. partner@foodhub.com") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = FoodHubPrimary) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_email_input"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    if (!forgotResetLinkSent) {
                        Button(
                            onClick = {
                                if (forgotEmailOrId.isBlank()) {
                                    android.widget.Toast.makeText(context, "Please enter your Email or Restaurant ID", android.widget.Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                isResettingPassword = true
                                val act = context.findActivity()
                                if (act != null) repository.sendLoginOtp(forgotEmailOrId, act) { success, msg, code ->
                                    isResettingPassword = false
                                    if (success) {
                                        forgotResetLinkSent = true
                                        forgotResetCode = code
                                        android.widget.Toast.makeText(context, "Password reset link & code sent to your email address!", android.widget.Toast.LENGTH_LONG).show()
                                    } else {
                                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isResettingPassword && forgotEmailOrId.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = FoodHubSecondary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("send_reset_link_button")
                        ) {
                            if (isResettingPassword) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sending Reset Link...", fontSize = 13.sp, color = Color.White)
                            } else {
                                Icon(Icons.Default.MarkEmailRead, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send Reset Link to Email", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = forgotEnteredOtp,
                            onValueChange = { forgotEnteredOtp = it.take(6) },
                            label = { Text("6-Digit Verification Code") },
                            placeholder = { Text("------") },
                            supportingText = {
                                Text(
                                    text = "Reset code sent to $forgotEmailOrId (Code: $forgotResetCode)",
                                    fontSize = 11.sp,
                                    color = FoodHubPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = FoodHubPrimary) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_otp_input"),
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = forgotNewPassword,
                            onValueChange = { forgotNewPassword = it },
                            label = { Text("New Password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = FoodHubPrimary) },
                            trailingIcon = {
                                IconButton(onClick = { forgotPasswordVisible = !forgotPasswordVisible }) {
                                    Icon(
                                        imageVector = if (forgotPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            visualTransformation = if (forgotPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_password_input"),
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = forgotConfirmPassword,
                            onValueChange = { forgotConfirmPassword = it },
                            label = { Text("Confirm New Password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = FoodHubPrimary) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_password_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                if (forgotResetLinkSent) {
                    Button(
                        onClick = {
                            if (forgotEnteredOtp.trim() != forgotResetCode) {
                                android.widget.Toast.makeText(context, "Invalid 6-digit verification code. Please enter the correct code ($forgotResetCode)", android.widget.Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (forgotNewPassword.length < 4) {
                                android.widget.Toast.makeText(context, "New password must be at least 4 characters", android.widget.Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (forgotNewPassword != forgotConfirmPassword) {
                                android.widget.Toast.makeText(context, "Passwords do not match!", android.widget.Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            showForgotPasswordDialog = false
                            forgotEnteredOtp = ""
                            repository.updateRestaurantPassword(forgotEmailOrId, forgotNewPassword) { success, msg ->
                                android.widget.Toast.makeText(context, "Password updated successfully!", android.widget.Toast.LENGTH_SHORT).show()
                                if (success) {
                                    onRegistrationSubmitted()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Reset & Log In", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showForgotPasswordDialog = false
                        forgotResetLinkSent = false
                        forgotEmailOrId = ""
                        forgotEnteredOtp = ""
                        forgotNewPassword = ""
                        forgotConfirmPassword = ""
                    }
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun SectionTitle(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(FoodHubPrimary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = FoodHubPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StepChip(label: String, active: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (active) FoodHubPrimary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = if (active) FoodHubPrimary else Color.Transparent,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) FoodHubPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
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
