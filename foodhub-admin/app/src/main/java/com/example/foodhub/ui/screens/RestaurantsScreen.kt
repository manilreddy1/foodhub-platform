package com.example.foodhub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.data.model.Restaurant
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantsScreen(viewModel: AdminViewModel) {
    val restaurants by viewModel.restaurants.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedRestaurantForCommission by remember { mutableStateOf<Restaurant?>(null) }
    var selectedRestaurantForMenu by remember { mutableStateOf<Restaurant?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredList = restaurants.filter { r ->
        searchQuery.isBlank() ||
                r.name.contains(searchQuery, ignoreCase = true) ||
                r.cuisine.contains(searchQuery, ignoreCase = true) ||
                r.city.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Restaurant Management",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Restaurant", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by Restaurant name, cuisine or city...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FoodHubOrange) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restaurant_search_input"),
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
            }
        }

        if (filteredList.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, tint = FoodHubOrange, modifier = Modifier.size(48.dp))
                        Text("No Restaurants Found", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("No active restaurant records exist in live database.", fontSize = 12.sp, color = Color(0xFF94A3B8))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Add First Restaurant")
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredList) { restaurant ->
                RestaurantCard(
                    restaurant = restaurant,
                    onToggleOpen = {
                        viewModel.toggleRestaurantStatus(restaurant.id, restaurant.status == "OPEN")
                    },
                    onEditCommission = {
                        selectedRestaurantForCommission = restaurant
                    },
                    onManageMenu = {
                        selectedRestaurantForMenu = restaurant
                    },
                    onToggleApprovalStatus = { newStatus ->
                        viewModel.setRestaurantApprovalStatus(restaurant.id, newStatus)
                    },
                    onDelete = {
                        viewModel.deleteRestaurant(restaurant.id)
                    }
                )
            }
        }
    }

    if (showAddDialog) {
        AddRestaurantDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, cuisine, address, city, phone, commission, approvalStatus ->
                viewModel.addRestaurant(name, cuisine, address, city, phone, commission, approvalStatus)
                showAddDialog = false
            }
        )
    }

    // Commission Editor Dialog
    if (selectedRestaurantForCommission != null) {
        val r = selectedRestaurantForCommission!!
        var newRateText by remember { mutableStateOf(r.commissionRate.toString()) }

        AlertDialog(
            onDismissRequest = { selectedRestaurantForCommission = null },
            title = { Text("Edit Commission Rate for ${r.name}", color = Color.White) },
            text = {
                Column {
                    Text("Set platform commission percentage:", fontSize = 13.sp, color = Color(0xFF94A3B8))
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newRateText,
                        onValueChange = { newRateText = it },
                        label = { Text("Commission Rate (%)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FoodHubOrange,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rate = newRateText.toDoubleOrNull() ?: r.commissionRate
                        viewModel.setRestaurantCommission(r.id, rate)
                        selectedRestaurantForCommission = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange)
                ) {
                    Text("Save Rate")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRestaurantForCommission = null }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = Color(0xFF282C37)
        )
    }

    // Menu Management Dialog
    if (selectedRestaurantForMenu != null) {
        val r = selectedRestaurantForMenu!!
        AlertDialog(
            onDismissRequest = { selectedRestaurantForMenu = null },
            title = { Text("Menu Catalogue - ${r.name}", color = Color.White) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    Text("Real-time menu sync across Customer App:", fontSize = 12.sp, color = StatusGreen)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Menu catalog will be loaded from Firestore for this restaurant.", color = Color.Gray, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedRestaurantForMenu = null },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange)
                ) {
                    Text("Done")
                }
            },
            containerColor = Color(0xFF282C37)
        )
    }
}

@Composable
fun AddRestaurantDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, cuisine: String, address: String, city: String, phone: String, commission: Double, approvalStatus: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var cuisine by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Bangalore") }
    var phone by remember { mutableStateOf("") }
    var commission by remember { mutableStateOf("18.0") }
    var approvalStatus by remember { mutableStateOf("PENDING") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Restaurant", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                    label = { Text("Cuisine Category (e.g. Italian, North Indian)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Full Address") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Contact Phone") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = commission,
                    onValueChange = { commission = it },
                    label = { Text("Commission Rate (%)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )

                Text("Approval Status Workflow:", fontSize = 11.sp, color = Color(0xFF94A3B8))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = approvalStatus == "PENDING",
                        onClick = { approvalStatus = "PENDING" },
                        label = { Text("Pending Approval", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FoodHubOrange,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = approvalStatus == "APPROVED",
                        onClick = { approvalStatus = "APPROVED" },
                        label = { Text("Auto-Approve", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusGreen,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(name, cuisine, address, city, phone, commission.toDoubleOrNull() ?: 18.0, approvalStatus)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange)
            ) {
                Text("Save Restaurant")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        },
        containerColor = Color(0xFF282C37)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestaurantCard(
    restaurant: Restaurant,
    onToggleOpen: () -> Unit,
    onEditCommission: () -> Unit,
    onManageMenu: () -> Unit,
    onToggleApprovalStatus: (String) -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val isOpen = restaurant.status == "OPEN"
    val isPending = restaurant.approvalStatus == "PENDING"
    val isApproved = restaurant.approvalStatus == "APPROVED"

    Card(
        colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = restaurant.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Surface(
                            color = if (isPending) StatusAmberBg else if (isApproved) StatusGreenBg else StatusRedBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isPending) "PENDING" else if (isApproved) "APPROVED" else "REJECTED",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPending) StatusAmber else if (isApproved) StatusGreen else StatusRed,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${restaurant.cuisine} • ${restaurant.city}",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (isOpen) StatusGreenBg else StatusRedBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isOpen) "OPEN" else "CLOSED",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isOpen) StatusGreen else StatusRed,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricChip("Rating", "★ ${restaurant.rating}", StatusAmber)
                MetricChip("Commission", "${restaurant.commissionRate}%", FoodHubOrange)
                MetricChip("Revenue", "₹${String.format("%,.0f", restaurant.revenue)}", StatusGreen)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditCommission,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Comm.", fontSize = 11.sp, color = FoodHubOrange, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onManageMenu,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Menu", fontSize = 11.sp, color = Color.White, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            val targetStatus = if (isApproved) "PENDING" else "APPROVED"
                            onToggleApprovalStatus(targetStatus)
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Text(
                            text = if (isApproved) "Revoke" else "Approve",
                            fontSize = 11.sp,
                            color = if (isApproved) StatusAmber else StatusGreen,
                            maxLines = 1
                        )
                    }
                }
                    Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isOpen) "Accepting Live Orders" else "Store Currently Closed",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Switch(
                        checked = isOpen,
                        onCheckedChange = { onToggleOpen() },
                        colors = SwitchDefaults.colors(checkedThumbColor = FoodHubOrange)
                    )
                }
        }
    }
}
}

@Composable
fun MetricChip(label: String, value: String, color: Color) {
    Column {
        Text(label, fontSize = 10.sp, color = Color(0xFF64748B))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
