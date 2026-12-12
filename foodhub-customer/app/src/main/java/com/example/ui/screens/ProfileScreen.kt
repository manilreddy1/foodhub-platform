package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.Address
import com.example.ui.components.FoodHubTopBar
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.VegGreen
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    profileViewModel: ProfileViewModel,
    onNavigateToOrders: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onBackClick: () -> Unit
) {
    val userProfile by authViewModel.userProfile.collectAsState()
    val walletBalance by profileViewModel.walletBalance.collectAsState()
    val transactions by profileViewModel.transactions.collectAsState()
    val isDarkMode by profileViewModel.isDarkMode.collectAsState()
    val allOfferBanners by profileViewModel.allOfferBanners.collectAsState()

    var showOfferControlModal by remember { mutableStateOf(false) }
    var showTopupDialog by remember { mutableStateOf(false) }
    var topupAmountText by remember { mutableStateOf("200") }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editName by remember(userProfile) { mutableStateOf(userProfile?.name ?: "") }
    var editPhone by remember(userProfile) { mutableStateOf(userProfile?.phone ?: "") }
    var editEmail by remember(userProfile) { mutableStateOf(userProfile?.email ?: "") }
    var editAddressLabel by remember(userProfile) { mutableStateOf(userProfile?.defaultAddress?.label ?: "Home") }
    var editAddressFull by remember(userProfile) { mutableStateOf(userProfile?.defaultAddress?.fullAddress ?: "") }

    Scaffold(
        topBar = {
            FoodHubTopBar(
                title = "My Profile & Account",
                onBackClick = onBackClick
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 650.dp)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
            // User Header Card
            item {
                if (userProfile == null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = FoodHubPrimary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Browsing as Guest",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Sign in or register an account to view your saved addresses, track live orders, and manage your FoodHub wallet.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onNavigateToAuth,
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Sign In / Register Account", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(FoodHubPrimary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (userProfile?.photoUrl?.isNotBlank() == true) {
                                    AsyncImage(
                                        model = userProfile?.photoUrl,
                                        contentDescription = "Avatar",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = FoodHubPrimary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userProfile?.name ?: "FoodHub Member",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                if (!userProfile?.phone.isNullOrBlank()) {
                                    Text(
                                        text = userProfile?.phone ?: "",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!userProfile?.email.isNullOrBlank()) {
                                    Text(
                                        text = userProfile?.email ?: "",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    editName = userProfile?.name ?: ""
                                    editPhone = userProfile?.phone ?: ""
                                    editEmail = userProfile?.email ?: ""
                                    editAddressLabel = userProfile?.defaultAddress?.label ?: "Home"
                                    editAddressFull = userProfile?.defaultAddress?.fullAddress ?: ""
                                    showEditProfileDialog = true
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = FoodHubPrimary)
                            }
                        }
                    }
                }
            }

            // Quick Menu Settings Optionsns
            item {
                Text(
                    text = "ACCOUNT & SETTINGS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }

            item {
                ProfileOptionRow(
                    icon = Icons.Default.ReceiptLong,
                    title = "My Orders & Receipts",
                    subtitle = "View order history and download invoices",
                    onClick = onNavigateToOrders
                )
            }

            item {
                ProfileOptionRow(
                    icon = Icons.Default.LocationOn,
                    title = "Address Book & Profile",
                    subtitle = userProfile?.defaultAddress?.fullAddress?.ifBlank { "Edit address & contact details" } ?: "Edit saved delivery address",
                    onClick = {
                        editName = userProfile?.name ?: ""
                        editPhone = userProfile?.phone ?: ""
                        editEmail = userProfile?.email ?: ""
                        editAddressLabel = userProfile?.defaultAddress?.label ?: "Home"
                        editAddressFull = userProfile?.defaultAddress?.fullAddress ?: ""
                        showEditProfileDialog = true
                    }
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DarkMode, contentDescription = null, tint = FoodHubPrimary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = "Dark Mode Theme", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { profileViewModel.toggleDarkMode() }
                        )
                    }
                }
            }

            item {
                ProfileOptionRow(
                    icon = Icons.Default.SupportAgent,
                    title = "24/7 FoodHub Support",
                    subtitle = "Get help with refunds, orders & queries",
                    onClick = {}
                )
            }

            if (userProfile != null) {
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    OutlinedButton(
                        onClick = {
                            authViewModel.logout()
                            onNavigateToAuth()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = "Logout")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out of FoodHub")
                    }
                }
            }
        }
    }
    
    if (showEditProfileDialog) {
        AlertDialog(
                onDismissRequest = { showEditProfileDialog = false },
                title = { Text("Edit Profile & Address") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Full Name") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = editPhone,
                            onValueChange = { editPhone = it },
                            label = { Text("Mobile Phone") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = editEmail,
                            onValueChange = { editEmail = it },
                            label = { Text("Email Address") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = editAddressLabel,
                            onValueChange = { editAddressLabel = it },
                            label = { Text("Address Label (e.g. Home, Office)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = editAddressFull,
                            onValueChange = { editAddressFull = it },
                            label = { Text("Full Delivery Address") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val updatedAddress = Address(
                                label = editAddressLabel.ifBlank { "Home" },
                                fullAddress = editAddressFull
                            )
                            profileViewModel.updateProfile(
                                name = editName,
                                phone = editPhone,
                                email = editEmail,
                                address = updatedAddress
                            )
                            showEditProfileDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary)
                    ) {
                        Text("Save Changes")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditProfileDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun ProfileOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = FoodHubPrimary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(text = subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
