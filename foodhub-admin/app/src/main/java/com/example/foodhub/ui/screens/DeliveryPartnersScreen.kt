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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.data.model.DeliveryPartner
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryPartnersScreen(viewModel: AdminViewModel) {
    val partners by viewModel.deliveryPartners.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredList = partners.filter { p ->
        searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.phone.contains(searchQuery, ignoreCase = true) ||
                p.vehicleNumber.contains(searchQuery, ignoreCase = true)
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
                        text = "Delivery Partner Fleet Management",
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
                        Text("Add Partner", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by partner name, phone or vehicle no...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FoodHubOrange) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drivers_search_input"),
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
                        Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = FoodHubOrange, modifier = Modifier.size(48.dp))
                        Text("No Delivery Partners Found", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("No active delivery fleet records exist in live database.", fontSize = 12.sp, color = Color(0xFF94A3B8))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Register Partner")
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredList) { partner ->
                DeliveryPartnerCard(
                    partner = partner,
                    onApprove = { viewModel.setDeliveryPartnerApproval(partner.id, true) },
                    onReject = { viewModel.setDeliveryPartnerApproval(partner.id, false) },
                    onDelete = { viewModel.deleteDeliveryPartner(partner.id) }
                )
            }
        }
    }

    if (showAddDialog) {
        AddDeliveryPartnerDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, phone, vehicleType, vehicleNum, city ->
                viewModel.addDeliveryPartner(name, phone, vehicleType, vehicleNum, city)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun AddDeliveryPartnerDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, phone: String, vehicleType: String, vehicleNum: String, city: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf("BIKE") }
    var vehicleNum by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Bangalore") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Delivery Partner", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Number") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = vehicleType,
                    onValueChange = { vehicleType = it },
                    label = { Text("Vehicle Type (e.g. BIKE, SCOOTER, EV)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = vehicleNum,
                    onValueChange = { vehicleNum = it },
                    label = { Text("Vehicle Number (e.g. KA-01-EQ-9921)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City Zone") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        onAdd(name, phone, vehicleType, vehicleNum, city)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange)
            ) {
                Text("Register Partner")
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
fun DeliveryPartnerCard(
    partner: DeliveryPartner,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit = {}
) {
    val (statusColor, statusBg) = when (partner.status) {
        "ONLINE" -> StatusGreen to StatusGreenBg
        "ON_DELIVERY" -> StatusBlue to StatusBlueBg
        else -> Color.Gray to Color(0xFF334155)
    }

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
                    Text(
                        text = partner.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "${partner.vehicleType} • ${partner.vehicleNumber} • ${partner.phone}",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = statusBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = partner.status,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Partner", tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricChip("Rating", "★ ${partner.rating}", StatusAmber)
                MetricChip("Today Earnings", "₹${partner.todayEarnings}", StatusGreen)
                MetricChip("Wallet Bal", "₹${partner.walletBalance}", FoodHubOrange)
                MetricChip("Deliveries", "${partner.totalDeliveries}", StatusBlue)
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (partner.approvalStatus == "PENDING") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pending KYC Approval:", fontSize = 12.sp, color = StatusAmber, modifier = Modifier.weight(1f))
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("Approve", fontSize = 11.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onReject,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("Reject", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
