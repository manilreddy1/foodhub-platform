package com.example.foodhub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatformSettingsScreen(viewModel: AdminViewModel) {
    val appSettings by viewModel.appSettings.collectAsState()

    var platformFeeText by remember(appSettings) { mutableStateOf(appSettings.platformFee.toString()) }
    var baseDeliveryText by remember(appSettings) { mutableStateOf(appSettings.baseDeliveryCharge.toString()) }
    var defaultCommissionText by remember(appSettings) { mutableStateOf(appSettings.defaultCommissionRate.toString()) }
    var taxText by remember(appSettings) { mutableStateOf(appSettings.taxPercentage.toString()) }
    var isSaved by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Platform Global Fee & Financial Rules",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = platformFeeText,
                        onValueChange = { platformFeeText = it; isSaved = false },
                        label = { Text("Platform Convenience Fee per order (₹)") },
                        modifier = Modifier.fillMaxWidth().testTag("platform_fee_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    OutlinedTextField(
                        value = baseDeliveryText,
                        onValueChange = { baseDeliveryText = it; isSaved = false },
                        label = { Text("Base Delivery Fee (₹)") },
                        modifier = Modifier.fillMaxWidth().testTag("base_delivery_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    OutlinedTextField(
                        value = defaultCommissionText,
                        onValueChange = { defaultCommissionText = it; isSaved = false },
                        label = { Text("Default Restaurant Commission (%)") },
                        modifier = Modifier.fillMaxWidth().testTag("default_commission_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    OutlinedTextField(
                        value = taxText,
                        onValueChange = { taxText = it; isSaved = false },
                        label = { Text("Applicable Tax Rate (%)") },
                        modifier = Modifier.fillMaxWidth().testTag("tax_rate_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    Button(
                        onClick = {
                            viewModel.saveAppSettings(
                                platformFee = platformFeeText.toDoubleOrNull() ?: 7.0,
                                baseDelivery = baseDeliveryText.toDoubleOrNull() ?: 35.0,
                                commission = defaultCommissionText.toDoubleOrNull() ?: 18.0,
                                tax = taxText.toDoubleOrNull() ?: 5.0
                            )
                            isSaved = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_settings_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save System Settings", fontWeight = FontWeight.Bold)
                    }

                    if (isSaved) {
                        Text("✓ Settings saved to Firestore! Instant effect on checkout.", color = StatusGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Authentication & Security Center
        item {
            val mandatory2FAEnabled by viewModel.mandatory2FAEnabled.collectAsState()
            val securityPin by viewModel.securityPin.collectAsState()
            val mfaSecurityPin by viewModel.mfaSecurityPin.collectAsState()
            val activeSessions by viewModel.activeSessions.collectAsState()

            var editingPinText by remember(securityPin) { mutableStateOf(securityPin) }
            var isPinUpdated by remember { mutableStateOf(false) }

            var editingMfaPinText by remember(mfaSecurityPin) { mutableStateOf(mfaSecurityPin) }
            var isMfaPinUpdated by remember { mutableStateOf(false) }

            Card(
                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = FoodHubOrange, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Authentication & Security Center",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Surface(
                            color = StatusGreen.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "TLS 1.3 Active",
                                fontSize = 10.sp,
                                color = StatusGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Configure global authentication policies, multi-factor authentication requirements, and security lock PINs across all FoodHub portal applications.",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )

                    HorizontalDivider(color = Color(0xFF334155))

                    // 2FA Mandatory Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enforce Mandatory 2FA for All Portals",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Requires 6-digit OTP verification upon login for Admin, Restaurant, Driver, and Customer apps",
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        Switch(
                            checked = mandatory2FAEnabled,
                            onCheckedChange = { viewModel.setMandatory2FA(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = FoodHubOrange, checkedTrackColor = FoodHubOrange.copy(alpha = 0.3f))
                        )
                    }

                    HorizontalDivider(color = Color(0xFF334155))

                    // Security Lock PIN Configuration
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Workspace Security Lock PIN (4 Digits)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = editingPinText,
                                onValueChange = { if (it.length <= 6) editingPinText = it },
                                label = { Text("Security PIN") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("security_pin_setting_input"),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                            )

                            Button(
                                onClick = {
                                    viewModel.setSecurityPin(editingPinText)
                                    isPinUpdated = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text("Update PIN", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (isPinUpdated) {
                            Text("✓ Workspace Security PIN successfully updated!", color = StatusGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(color = Color(0xFF334155))

                    // 2FA MFA Security PIN Configuration
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "2FA MFA Security Code / PIN (Server & Portal)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Set the fixed multi-factor authentication code used during login challenges across portal sessions (optional; configurable via root .env).",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = editingMfaPinText,
                                onValueChange = { if (it.length <= 8) editingMfaPinText = it },
                                label = { Text("MFA Security PIN") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("mfa_pin_setting_input"),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                            )

                            Button(
                                onClick = {
                                    viewModel.setMfaSecurityPin(editingMfaPinText)
                                    isMfaPinUpdated = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text("Update", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (isMfaPinUpdated) {
                            Text("✓ 2FA MFA Security PIN updated successfully to $mfaSecurityPin!", color = StatusGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(color = Color(0xFF334155))

                    // Active Sessions Table
                    Text(
                        text = "Active Application Sessions (${activeSessions.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeSessions.forEach { session ->
                            Surface(
                                color = Color(0xFF1E222D),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(FoodHubOrange.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = FoodHubOrange, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "${session.userIdentifier} (${session.portal.replace("_PORTAL", "")})",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "${session.deviceName} • ${session.ipAddress} • ${session.loginTime}",
                                                fontSize = 10.sp,
                                                color = Color(0xFF94A3B8)
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.terminateSession(session.sessionId) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Revoke", fontSize = 10.sp, color = StatusRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Data & Environment Management",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Manage live Firestore collections and production state. Wiping data sets all collections to zero for pure production usage.",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )

                        Button(
                            onClick = { viewModel.clearAllData() },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                            modifier = Modifier.fillMaxWidth().testTag("clear_data_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Wipe / Clear All Data", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                }
            }
        }
    }
}
