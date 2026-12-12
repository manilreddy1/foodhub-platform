package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.VegGreen
import com.example.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: () -> Unit
) {
    val context = LocalContext.current

    val authMode by viewModel.authMode.collectAsState()
    val emailSubMode by viewModel.emailSubMode.collectAsState()
    val uniqueIdInput by viewModel.uniqueIdInput.collectAsState()
    val phoneInput by viewModel.phoneInput.collectAsState()
    val otpInput by viewModel.otpInput.collectAsState()
    val generatedOtp by viewModel.generatedOtp.collectAsState()
    val isOtpSent by viewModel.isOtpSent.collectAsState()
    val emailInput by viewModel.emailInput.collectAsState()
    val passwordInput by viewModel.passwordInput.collectAsState()
    val confirmPasswordInput by viewModel.confirmPasswordInput.collectAsState()
    val isPasswordVisible by viewModel.isPasswordVisible.collectAsState()
    val nameInput by viewModel.nameInput.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val showForgotPasswordDialog by viewModel.showForgotPasswordDialog.collectAsState()
    val resetEmailInput by viewModel.resetEmailInput.collectAsState()



    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // App Logo Icon Header
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(FoodHubPrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.foodhub_app_icon_1784903237461),
                        contentDescription = "FoodHub Logo",
                        modifier = Modifier.size(70.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "FoodHub Security",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = FoodHubPrimary
                )

                Text(
                    text = "Production-Grade Authentication System",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Primary Mode Toggle Tabs (EMAIL / PHONE / GOOGLE)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = authMode == "EMAIL",
                        onClick = { viewModel.setAuthMode("EMAIL") },
                        shape = SegmentedButtonDefaults.itemShape(0, 3)
                    ) { Text("Email", fontSize = 12.sp) }

                    SegmentedButton(
                        selected = authMode == "PHONE",
                        onClick = { viewModel.setAuthMode("PHONE") },
                        shape = SegmentedButtonDefaults.itemShape(1, 3)
                    ) { Text("Phone", fontSize = 12.sp) }

                    SegmentedButton(
                        selected = authMode == "GOOGLE",
                        onClick = { viewModel.setAuthMode("GOOGLE") },
                        shape = SegmentedButtonDefaults.itemShape(2, 3)
                    ) { Text("Google", fontSize = 12.sp) }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Success Feedback Banner
                if (successMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = VegGreen.copy(alpha = 0.15f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VegGreen, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = successMessage ?: "",
                                color = VegGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Error Feedback Banner
                if (errorMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                when (authMode) {
                    "EMAIL" -> {
                        // Email Sub-mode Tabs: Sign In vs Create Account
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Button(
                                onClick = { viewModel.setEmailSubMode("SIGN_IN") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (emailSubMode == "SIGN_IN") FoodHubPrimary else Color.Transparent,
                                    contentColor = if (emailSubMode == "SIGN_IN") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                elevation = if (emailSubMode == "SIGN_IN") ButtonDefaults.buttonElevation(defaultElevation = 2.dp) else ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Sign In", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Button(
                                onClick = { viewModel.setEmailSubMode("SIGN_UP") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (emailSubMode == "SIGN_UP") FoodHubPrimary else Color.Transparent,
                                    contentColor = if (emailSubMode == "SIGN_UP") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                elevation = if (emailSubMode == "SIGN_UP") ButtonDefaults.buttonElevation(defaultElevation = 2.dp) else ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Create Account", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (emailSubMode == "SIGN_UP") {
                            // Full Name Input
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { viewModel.setNameInput(it) },
                                label = { Text("Full Name") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // Email Address Input
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { viewModel.setEmailInput(it) },
                            label = { Text("Email Address") },
                            placeholder = { Text("e.g. user@example.com") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (emailSubMode == "SIGN_UP") {
                            Spacer(modifier = Modifier.height(12.dp))

                            // Mobile Phone Number Input (Optional/Recommended)
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { viewModel.setPhoneInput(it) },
                                label = { Text("Mobile Phone Number") },
                                prefix = { Text("+91 ") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Password Input
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { viewModel.setPasswordInput(it) },
                            label = { Text("Password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { viewModel.togglePasswordVisibility() }) {
                                    Icon(
                                        imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password visibility"
                                    )
                                }
                            },
                            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (emailSubMode == "SIGN_UP") {
                            Text(
                                text = "🔒 Requires at least 8 characters with letters & numbers",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, top = 4.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Confirm Password Input
                            OutlinedTextField(
                                value = confirmPasswordInput,
                                onValueChange = { viewModel.setConfirmPasswordInput(it) },
                                label = { Text("Confirm Password") },
                                leadingIcon = { Icon(Icons.Default.LockReset, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { viewModel.togglePasswordVisibility() }) {
                                        Icon(
                                            imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle password visibility"
                                        )
                                    }
                                },
                                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        } else {
                            // Forgot Password Link
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                TextButton(onClick = { viewModel.setShowForgotPasswordDialog(true) }) {
                                    Text("Forgot Password?", fontSize = 12.sp, color = FoodHubPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Submit Button
                        Button(
                            onClick = {
                                if (emailSubMode == "SIGN_IN") {
                                    viewModel.loginWithEmail(onLoginSuccess)
                                } else {
                                    viewModel.registerWithEmail(onLoginSuccess)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                            enabled = !isLoading
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                            } else {
                                Text(
                                    text = if (emailSubMode == "SIGN_IN") "Sign In Securely" else "Register Real Account",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    "PHONE" -> {
                        var resendTimer by remember { mutableIntStateOf(30) }
                        LaunchedEffect(isOtpSent) {
                            if (isOtpSent) {
                                resendTimer = 30
                                while (resendTimer > 0) {
                                    kotlinx.coroutines.delay(1000)
                                    resendTimer--
                                }
                            }
                        }

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { viewModel.setNameInput(it) },
                            label = { Text("Your Full Name") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { viewModel.setPhoneInput(it) },
                            label = { Text("Mobile Phone Number") },
                            prefix = { Text("+91 ") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (isOtpSent) {
                            Spacer(modifier = Modifier.height(12.dp))

                            // Live OTP Banner with Auto-fill option
                            Card(
                                colors = CardDefaults.cardColors(containerColor = FoodHubPrimary.copy(alpha = 0.12f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Sms, contentDescription = null, tint = FoodHubPrimary, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("SMS OTP Verification Code", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = FoodHubPrimary)
                                        }
                                        TextButton(
                                            onClick = { viewModel.autofillOtp() },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("⚡ Auto-Fill Code", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = FoodHubPrimary)
                                        }
                                    }
                                    Text(
                                        text = "Your Code: $generatedOtp",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Text(
                                        text = "Also sent as system notification. Enter the code or tap Auto-Fill.",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { viewModel.setOtpInput(it) },
                                label = { Text("Enter 6-Digit OTP Code") },
                                placeholder = { Text("e.g. $generatedOtp") },
                                leadingIcon = { Icon(Icons.Default.Security, contentDescription = null) },
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (resendTimer > 0) "Resend code in ${resendTimer}s" else "Didn't receive code?",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (resendTimer == 0) {
                                    TextButton(onClick = { viewModel.sendOtp(context) }) {
                                        Text("Resend OTP", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = FoodHubPrimary)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                if (!isOtpSent) {
                                    viewModel.sendOtp(context)
                                } else {
                                    viewModel.verifyOtp(onLoginSuccess)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                            enabled = !isLoading
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                            } else {
                                Text(
                                    text = if (!isOtpSent) "Request SMS OTP Code" else "Verify 6-Digit Code",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    "GOOGLE" -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(FoodHubPrimary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = FoodHubPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Google Account Verification",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Sign in securely with your Google Account",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = { viewModel.loginWithGoogle(context, onLoginSuccess) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                                    enabled = !isLoading
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.AccountCircle,
                                            contentDescription = "Google",
                                            tint = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Continue with Google",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                TextButton(onClick = onLoginSuccess) {
                    Text(
                        text = "Skip for Now (Browse as Guest)",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }


        // Forgot Password Modal Dialog
        if (showForgotPasswordDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.setShowForgotPasswordDialog(false) },
                title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(
                            text = "Enter your registered email address below. We will send a real password reset link to your inbox.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = resetEmailInput,
                            onValueChange = { viewModel.setResetEmailInput(it) },
                            label = { Text("Registered Email") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.sendPasswordReset() },
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                        } else {
                            Text("Send Reset Link")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.setShowForgotPasswordDialog(false) }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
