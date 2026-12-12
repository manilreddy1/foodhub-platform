package com.example.foodhub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import com.example.foodhub.data.model.Order
import com.example.foodhub.ui.viewmodel.AdminTab
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrdersScreen(
    viewModel: AdminViewModel,
    onNavigateTab: (AdminTab) -> Unit
) {
    val orders by viewModel.orders.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val statusFilters = listOf("ALL", "PLACED", "ACCEPTED", "PREPARING", "READY", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED")

    val filteredOrders = orders.filter { order ->
        val matchesSearch = searchQuery.isBlank() ||
                order.id.contains(searchQuery, ignoreCase = true) ||
                order.customerName.contains(searchQuery, ignoreCase = true) ||
                order.restaurantName.contains(searchQuery, ignoreCase = true)

        val matchesStatus = selectedStatus == "ALL" || order.status == selectedStatus
        matchesSearch && matchesStatus
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header & Search Box
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Orders Pipeline",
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
                        Text("Create Order", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by Order ID, Customer, or Restaurant...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FoodHubOrange) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", tint = Color.Gray)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("orders_search_input"),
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

                // Status Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(statusFilters) { status ->
                        FilterChip(
                            selected = selectedStatus == status,
                            onClick = { selectedStatus = status },
                            label = { Text(status.replace("_", " "), fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FoodHubOrange,
                                selectedLabelColor = Color.White,
                                containerColor = AdminSurfaceDark,
                                labelColor = Color(0xFF94A3B8)
                            )
                        )
                    }
                }
            }
        }

        // Orders List
        if (filteredOrders.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .padding(32.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No orders found matching filter criteria",
                            color = Color(0xFF94A3B8),
                            fontSize = 14.sp
                        )
                    }
                }
            }
        } else {
            items(filteredOrders) { order ->
                OrderDetailCard(
                    order = order,
                    onUpdateStatus = { nextStatus ->
                        viewModel.updateOrderStatus(order.id, nextStatus)
                    },
                    onTrackMap = {
                        viewModel.selectOrderForTracking(order)
                        onNavigateTab(AdminTab.LIVE_TRACKING)
                    },
                    onProcessRefund = {
                        viewModel.processRefund(order.id, order.totalAmount)
                    }
                )
            }
        }
    }

    if (showAddDialog) {
        AddOrderDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { custName, restName, items, amount, addr ->
                viewModel.addOrder(custName, restName, items, amount, addr)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun AddOrderDialog(
    onDismiss: () -> Unit,
    onAdd: (customerName: String, restaurantName: String, itemsSummary: String, amount: Double, deliveryAddress: String) -> Unit
) {
    var custName by remember { mutableStateOf("") }
    var restName by remember { mutableStateOf("") }
    var itemsSummary by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("450.0") }
    var addr by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Manual Order", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = custName,
                    onValueChange = { custName = it },
                    label = { Text("Customer Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = restName,
                    onValueChange = { restName = it },
                    label = { Text("Restaurant Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = itemsSummary,
                    onValueChange = { itemsSummary = it },
                    label = { Text("Items Summary (e.g. 2x Paneer Tikka)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Total Amount (₹)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = addr,
                    onValueChange = { addr = it },
                    label = { Text("Delivery Address") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (custName.isNotBlank() && restName.isNotBlank()) {
                        onAdd(custName, restName, itemsSummary, amount.toDoubleOrNull() ?: 450.0, addr)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange)
            ) {
                Text("Place Order")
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
fun OrderDetailCard(
    order: Order,
    onUpdateStatus: (String) -> Unit,
    onTrackMap: () -> Unit,
    onProcessRefund: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val (statusColor, statusBg) = when (order.status) {
        "OUT_FOR_DELIVERY" -> StatusBlue to StatusBlueBg
        "DELIVERED" -> StatusGreen to StatusGreenBg
        "CANCELLED" -> StatusRed to StatusRedBg
        "PREPARING" -> StatusAmber to StatusAmberBg
        else -> FoodHubOrange to FoodHubOrangeLight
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "#${order.id}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = statusBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = order.status.replace("_", " "),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Placed: ${order.createdAt}",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "₹${order.totalAmount}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Restaurant & Customer details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "RESTAURANT", fontSize = 10.sp, color = FoodHubOrange, fontWeight = FontWeight.Bold)
                    Text(text = order.restaurantName, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Medium)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "CUSTOMER", fontSize = 10.sp, color = StatusBlue, fontWeight = FontWeight.Bold)
                    Text(text = order.customerName, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Medium)
                    Text(text = order.customerPhone, fontSize = 11.sp, color = Color(0xFF94A3B8))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Items Summary
            Text(
                text = "Items (${order.items.size}): " + order.items.joinToString(", ") { "${it.quantity}x ${it.name}" },
                fontSize = 12.sp,
                color = Color(0xFFCBD5E1),
                maxLines = if (expanded) Int.MAX_VALUE else 2
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons Bar
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (order.status == "OUT_FOR_DELIVERY") {
                        Button(
                            onClick = onTrackMap,
                            colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Track Map", fontSize = 12.sp)
                        }
                    }

                    if (order.status != "DELIVERED" && order.status != "CANCELLED") {
                        OutlinedButton(
                            onClick = onProcessRefund,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed),
                            border = androidx.compose.foundation.BorderStroke(1.dp, StatusRed),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Cancel & Refund", fontSize = 11.sp)
                        }
                    }
                }

                // Advance status dropdown trigger
                val nextStatuses = listOf("ACCEPTED", "PREPARING", "READY", "OUT_FOR_DELIVERY", "DELIVERED")
                var showStatusMenu by remember { mutableStateOf(false) }

                Box {
                    AssistChip(
                        onClick = { showStatusMenu = true },
                        label = { Text("Status Actions", fontSize = 11.sp) },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) }
                    )

                    DropdownMenu(
                        expanded = showStatusMenu,
                        onDismissRequest = { showStatusMenu = false },
                        modifier = Modifier.background(Color(0xFF282C37))
                    ) {
                        nextStatuses.forEach { statusOption ->
                            DropdownMenuItem(
                                text = { Text("Mark as ${statusOption.replace("_", " ")}", color = Color.White) },
                                onClick = {
                                    onUpdateStatus(statusOption)
                                    showStatusMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
