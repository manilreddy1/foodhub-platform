package com.example.foodhub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@Composable
fun ApprovalsScreen(viewModel: AdminViewModel) {
    val restaurants by viewModel.restaurants.collectAsState()
    val partners by viewModel.deliveryPartners.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showAddPendingDialog by remember { mutableStateOf(false) }

    val pendingRestaurants = restaurants.filter { r ->
        (!r.approvalStatus.equals("APPROVED", ignoreCase = true) && !r.approvalStatus.equals("REJECTED", ignoreCase = true)) &&
        (searchQuery.isBlank() || r.name.contains(searchQuery, ignoreCase = true) || r.cuisine.contains(searchQuery, ignoreCase = true))
    }.distinctBy { if (it.id.isNotBlank()) it.id else it.name.trim().lowercase() }

    val approvedRestaurants = restaurants.filter { r ->
        r.approvalStatus.equals("APPROVED", ignoreCase = true) &&
        (searchQuery.isBlank() || r.name.contains(searchQuery, ignoreCase = true) || r.cuisine.contains(searchQuery, ignoreCase = true))
    }.distinctBy { if (it.id.isNotBlank()) it.id else it.name.trim().lowercase() }

    val pendingPartners = partners.filter { p ->
        (!p.approvalStatus.equals("APPROVED", ignoreCase = true) && !p.approvalStatus.equals("REJECTED", ignoreCase = true)) &&
        (searchQuery.isBlank() || p.name.contains(searchQuery, ignoreCase = true) || p.phone.contains(searchQuery, ignoreCase = true))
    }.distinctBy { if (it.id.isNotBlank()) it.id else it.name.trim().lowercase() }

    val approvedPartners = partners.filter { p ->
        p.approvalStatus.equals("APPROVED", ignoreCase = true) &&
        (searchQuery.isBlank() || p.name.contains(searchQuery, ignoreCase = true) || p.phone.contains(searchQuery, ignoreCase = true))
    }.distinctBy { if (it.id.isNotBlank()) it.id else it.name.trim().lowercase() }

    var selectedTab by remember { mutableStateOf(0) } // 0 = Pending Rest, 1 = Approved Rest, 2 = Pending Drivers, 3 = Approved Drivers

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Approvals & KYC Verification",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = { showAddPendingDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Registration", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search pending applications...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FoodHubOrange) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FoodHubOrange,
                unfocusedBorderColor = Color(0xFF334155),
                focusedContainerColor = AdminSurfaceDark,
                unfocusedContainerColor = AdminSurfaceDark,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = AdminSurfaceDark,
            contentColor = FoodHubOrange,
            edgePadding = 0.dp
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Pending Rest. (${pendingRestaurants.size})", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Verified Rest. (${approvedRestaurants.size})", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Pending Drivers (${pendingPartners.size})", fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal) }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Verified Drivers (${approvedPartners.size})", fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal) }
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
            0 -> {
                if (pendingRestaurants.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(48.dp))
                            Text("All restaurant onboarding requests verified!", color = StatusGreen, fontWeight = FontWeight.SemiBold)
                            Button(
                                onClick = { showAddPendingDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange)
                            ) {
                                Text("Add Pending Test Application")
                            }
                        }
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(pendingRestaurants) { r ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(r.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            Text("ID: ${r.id}", fontSize = 11.sp, color = FoodHubOrange)
                                        }
                                        Surface(
                                            color = StatusAmberBg,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "AWAITING APPROVAL",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StatusAmber,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("${r.cuisine} • ${r.city}", fontSize = 12.sp, color = Color(0xFF94A3B8))
                                    if (r.address.isNotBlank()) {
                                        Text("Address: ${r.address}", fontSize = 11.sp, color = Color(0xFF94A3B8))
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("FSSAI License: ${r.fssaiLicense}", fontSize = 11.sp, color = FoodHubOrange)
                                    Text("Owner Contact: ${r.phone}", fontSize = 11.sp, color = Color(0xFFCBD5E1))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { viewModel.setRestaurantApproval(r.id, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Approve License")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedButton(
                                            onClick = { viewModel.setRestaurantApproval(r.id, false) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Reject")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                if (approvedRestaurants.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No verified restaurants yet.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(approvedRestaurants) { r ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(r.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            Text("ID: ${r.id} • FSSAI: ${r.fssaiLicense}", fontSize = 11.sp, color = Color(0xFF94A3B8))
                                        }
                                        Surface(color = StatusGreenBg, shape = RoundedCornerShape(6.dp)) {
                                            Text("APPROVED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = StatusGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { viewModel.setRestaurantApproval(r.id, false) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed)
                                        ) {
                                            Text("Revoke / Mark Pending")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (pendingPartners.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("All driver KYC documents verified!", color = StatusGreen)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(pendingPartners) { p ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(p.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("${p.vehicleType} • ${p.vehicleNumber} • ${p.phone}", fontSize = 12.sp, color = Color(0xFF94A3B8))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Driving License Status: Pending Review", fontSize = 11.sp, color = StatusAmber)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { viewModel.setDeliveryPartnerApproval(p.id, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                                        ) {
                                            Text("Approve KYC")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedButton(
                                            onClick = { viewModel.setDeliveryPartnerApproval(p.id, false) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed)
                                        ) {
                                            Text("Reject")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                if (approvedPartners.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No verified driver partners.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(approvedPartners) { p ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(p.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            Text("${p.vehicleType} • ${p.vehicleNumber} • ${p.phone}", fontSize = 12.sp, color = Color(0xFF94A3B8))
                                        }
                                        Surface(color = StatusGreenBg, shape = RoundedCornerShape(6.dp)) {
                                            Text("VERIFIED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = StatusGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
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

    if (showAddPendingDialog) {
        var name by remember { mutableStateOf("") }
        var cuisine by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("Bangalore") }
        var phone by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddPendingDialog = false },
            title = { Text("New Partner Onboarding Registration", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Creates a new restaurant document in Firestore with 'PENDING' status:", fontSize = 12.sp, color = Color(0xFF94A3B8))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Restaurant Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = cuisine,
                        onValueChange = { cuisine = it },
                        label = { Text("Cuisine / Food Category") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Street Address") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Owner Phone Number") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addRestaurant(
                                name = name,
                                cuisine = if (cuisine.isBlank()) "Fast Food, Indian" else cuisine,
                                address = if (address.isBlank()) "Koramangala, Bangalore" else address,
                                city = city,
                                phone = if (phone.isBlank()) "+91 98765 43210" else phone,
                                commissionRate = 18.0,
                                approvalStatus = "PENDING"
                            )
                            showAddPendingDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange)
                ) {
                    Text("Submit Application")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPendingDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = AdminSurfaceDark
        )
    }
}
}
