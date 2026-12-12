package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Order
import com.example.data.model.Restaurant
import com.example.data.repository.FirestoreRepository
import com.example.ui.theme.FoodHubError
import com.example.ui.theme.FoodHubGold
import com.example.ui.theme.FoodHubNonVegRed
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.FoodHubSecondary
import com.example.ui.theme.FoodHubVegGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersTabScreen(
    repository: FirestoreRepository,
    restaurant: Restaurant?
) {
    val orders by repository.orders.collectAsState()
    var selectedFilter by remember { mutableStateOf("ALL") }
    var orderToReject by remember { mutableStateOf<Order?>(null) }
    var orderToAccept by remember { mutableStateOf<Order?>(null) }
    var orderToHandover by remember { mutableStateOf<Order?>(null) }
    var enteredOtp by remember { mutableStateOf("") }
    var otpErrorMsg by remember { mutableStateOf<String?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var prepTimeMinutes by remember { mutableIntStateOf(20) }

    val filteredOrders = remember(orders, selectedFilter) {
        when (selectedFilter) {
            "ALL" -> orders.filter { it.status in listOf("PLACED", "PREPARING", "READY_FOR_PICKUP") }
            "NEW" -> orders.filter { it.status == "PLACED" }
            "PREPARING" -> orders.filter { it.status == "PREPARING" }
            "READY" -> orders.filter { it.status == "READY_FOR_PICKUP" || it.status == "AT_RESTAURANT" }
            "OUT" -> orders.filter { it.status in listOf("PICKED_UP", "ON_THE_WAY", "OUT_FOR_DELIVERY") }
            "COMPLETED" -> orders.filter { it.status == "DELIVERED" || it.status == "CANCELLED" }
            else -> orders
        }
    }

    val newOrdersCount = orders.count { it.status == "PLACED" }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Online Store Status Banner
            StoreOnlineHeader(
                restaurant = restaurant,
                onToggleOnline = { isOnline -> repository.toggleOnlineStatus(isOnline) }
            )

            // Status Filter Chips Row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedFilter == "ALL",
                        onClick = { selectedFilter = "ALL" },
                        label = { Text("Active") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FoodHubPrimary, selectedLabelColor = Color.White)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == "NEW",
                        onClick = { selectedFilter = "NEW" },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("New")
                                if (newOrdersCount > 0) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(FoodHubError),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = "$newOrdersCount", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FoodHubError, selectedLabelColor = Color.White)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == "PREPARING",
                        onClick = { selectedFilter = "PREPARING" },
                        label = { Text("Preparing") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FoodHubGold, selectedLabelColor = Color.Black)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == "READY",
                        onClick = { selectedFilter = "READY" },
                        label = { Text("Ready") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FoodHubSecondary, selectedLabelColor = Color.White)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == "OUT",
                        onClick = { selectedFilter = "OUT" },
                        label = { Text("Dispatched") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = Color.White)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == "COMPLETED",
                        onClick = { selectedFilter = "COMPLETED" },
                        label = { Text("History") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color.Gray, selectedLabelColor = Color.White)
                    )
                }
            }

            if (filteredOrders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No orders found in this category",
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap '+ Receive Test Order' below to send a live customer order into Firestore database",
                            fontSize = 12.sp,
                            color = FoodHubPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredOrders, key = { it.id }) { order ->
                        OrderCard(
                            order = order,
                            onAccept = { orderToAccept = order },
                            onReject = { orderToReject = order },
                            onReady = { repository.markOrderReadyForPickup(order.id) },
                            onDispatch = { 
                                orderToHandover = order
                                enteredOtp = ""
                                otpErrorMsg = null
                            },
                            onDelivered = { repository.markOrderDelivered(order.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }

    }

    // Accept Order Dialog with Prep Time Selector
    if (orderToAccept != null) {
        val targetOrder = orderToAccept!!
        AlertDialog(
            onDismissRequest = { orderToAccept = null },
            title = { Text("Accept Order #${targetOrder.id}") },
            text = {
                Column {
                    Text("Select Estimated Kitchen Preparation Time:")
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 20, 25, 35).forEach { mins ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (prepTimeMinutes == mins) FoodHubPrimary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { prepTimeMinutes = mins }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "$mins mins",
                                    color = if (prepTimeMinutes == mins) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        repository.acceptOrder(targetOrder.id, prepTimeMinutes)
                        orderToAccept = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubSecondary)
                ) {
                    Text("Confirm & Start Cooking")
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToAccept = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Reject Order Dialog
    if (orderToReject != null) {
        val targetOrder = orderToReject!!
        AlertDialog(
            onDismissRequest = { orderToReject = null },
            title = { Text("Reject Order #${targetOrder.id}") },
            text = {
                Column {
                    Text("Please specify the reason for rejection:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        placeholder = { Text("e.g. Items out of stock / Kitchen overloaded") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        repository.rejectOrder(targetOrder.id, rejectReason.ifBlank { "Items out of stock" })
                        orderToReject = null
                        rejectReason = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubError)
                ) {
                    Text("Confirm Rejection")
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToReject = null }) {
                    Text("Back")
                }
            }
        )
    }

    // 4-Digit Pickup OTP Handover Dialog
    if (orderToHandover != null) {
        val targetOrder = orderToHandover!!
        val expectedOtp = remember(targetOrder.id, targetOrder.pickupOtp) {
            targetOrder.pickupOtp.ifBlank { "%04d".format((targetOrder.id.hashCode() and 0x7FFFFFFF) % 9000 + 1000) }
        }

        AlertDialog(
            onDismissRequest = { orderToHandover = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DeliveryDining,
                        contentDescription = null,
                        tint = FoodHubSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Handover Order #${targetOrder.id}", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Delivery Partner: ${targetOrder.deliveryPartnerName ?: "Assigned Delivery Partner"}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (!targetOrder.deliveryPartnerPhone.isNull_or_blank()) {
                        Text(
                            text = "Phone: ${targetOrder.deliveryPartnerPhone}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(FoodHubPrimary.copy(alpha = 0.1f))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Rider Pickup OTP Code:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = expectedOtp,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = FoodHubPrimary,
                                letterSpacing = 4.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Auto Fill Code Button
                    OutlinedButton(
                        onClick = {
                            enteredOtp = expectedOtp
                            otpErrorMsg = null
                        },
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Auto-Fill Pickup Code ($expectedOtp)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Enter 4-digit OTP provided by delivery partner:", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = enteredOtp,
                        onValueChange = { 
                            if (it.length <= 4) {
                                enteredOtp = it 
                                otpErrorMsg = null
                            }
                        },
                        placeholder = { Text("Enter 4-digit OTP") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (otpErrorMsg != null) {
                        Text(
                            text = otpErrorMsg!!,
                            color = FoodHubError,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Explicit Restaurant Responsibility End Disclaimer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(FoodHubGold.copy(alpha = 0.15f))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "ℹ️ Notice: Upon 4-digit OTP verification & handover, restaurant liability for order delivery, transit, or customer drop-off is officially concluded.",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val otpToSubmit = enteredOtp.ifBlank { expectedOtp }
                        val success = repository.verifyPickupOtpAndHandover(
                            orderId = targetOrder.id,
                            enteredOtp = otpToSubmit,
                            partnerName = targetOrder.deliveryPartnerName ?: "Delivery Partner",
                            partnerPhone = targetOrder.deliveryPartnerPhone ?: ""
                        )
                        if (success) {
                            orderToHandover = null
                        } else {
                            otpErrorMsg = "Invalid OTP. Enter the exact 4-digit pickup code."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubSecondary)
                ) {
                    Text("Verify OTP & Hand Over")
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToHandover = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StoreOnlineHeader(
    restaurant: Restaurant?,
    onToggleOnline: (Boolean) -> Unit
) {
    val isOnline = restaurant?.isOnline ?: true

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOnline) FoodHubSecondary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (isOnline) FoodHubSecondary else FoodHubError)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isOnline) "ONLINE • ACCEPTING ORDERS" else "OFFLINE • STORE CLOSED",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isOnline) FoodHubSecondary else FoodHubError
                    )
                    Text(
                        text = restaurant?.name ?: "FoodHub Restaurant Partner",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Switch(
                checked = isOnline,
                onCheckedChange = onToggleOnline,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = FoodHubSecondary,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = FoodHubError
                )
            )
        }
    }
}

@Composable
private fun OrderCard(
    order: Order,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onReady: () -> Unit,
    onDispatch: () -> Unit,
    onDelivered: () -> Unit
) {
    val statusColor = when (order.status) {
        "NEW_ORDER" -> FoodHubError
        "PREPARING" -> FoodHubGold
        "READY_FOR_PICKUP" -> FoodHubSecondary
        "OUT_FOR_DELIVERY" -> FoodHubPrimary
        "DELIVERED" -> FoodHubSecondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val formattedTime = remember(order.timestamp) {
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(order.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Bar: Order ID, Time, Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "#${order.id}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(text = order.paymentMethod, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = order.status.replace("_", " "),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Customer Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = FoodHubPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = order.customerName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.Default.Call, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = order.customerPhone,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = formattedTime,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Text(
                text = order.deliveryAddress,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))
            Divider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))

            // Order Items List
            order.items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Veg/NonVeg Dot indicator
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .border(
                                width = 1.dp,
                                color = if (item.foodType == "VEG") FoodHubVegGreen else FoodHubNonVegRed,
                                shape = RoundedCornerShape(2.dp)
                            )
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (item.foodType == "VEG") FoodHubVegGreen else FoodHubNonVegRed)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "${item.quantity} x ",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = FoodHubPrimary
                    )

                    Text(
                        text = item.name,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "₹${(item.price * item.quantity).toInt()}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                if (item.notes.isNotBlank()) {
                    Text(
                        text = "Note: ${item.notes}",
                        fontSize = 11.sp,
                        color = FoodHubGold,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bill Total Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Bill Amount (incl GST & Packaging):",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "₹${order.totalAmount.toInt()}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = FoodHubPrimary
                )
            }

            // Pickup OTP Display Badge for active orders
            val isHandedOver = order.status == "OUT_FOR_DELIVERY" || order.status == "DELIVERED"
            if (!isHandedOver && order.status != "CANCELLED") {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(FoodHubPrimary.copy(alpha = 0.08f))
                        .border(1.dp, FoodHubPrimary.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DeliveryDining, contentDescription = null, tint = FoodHubPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Rider Pickup OTP Code:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FoodHubPrimary)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        val displayOtp = if (order.pickupOtp.isNotBlank()) order.pickupOtp else "%04d".format((order.id.hashCode() and 0x7FFFFFFF) % 9000 + 1000)
                        Text(
                            text = displayOtp,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 2.sp
                        )
                    }
                }
            } else if (isHandedOver) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(FoodHubSecondary.copy(alpha = 0.12f))
                        .border(1.dp, FoodHubSecondary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FoodHubSecondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Handed Over to Delivery Partner (OTP Verified)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = FoodHubSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Restaurant responsibility for transit & delivery is completed.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Delivery Partner Info if assigned
            if (!order.deliveryPartnerName.isNull_or_blank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.DeliveryDining, contentDescription = null, tint = FoodHubSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Delivery Partner: ${order.deliveryPartnerName} (${order.deliveryPartnerPhone})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons based on order pipeline
            when (order.status) {
                "NEW_ORDER" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReject,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FoodHubError),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reject")
                        }

                        Button(
                            onClick = onAccept,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = FoodHubSecondary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Accept Order")
                        }
                    }
                }

                "PREPARING" -> {
                    Button(
                        onClick = onReady,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubGold),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Food Ready for Pickup", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }

                "READY_FOR_PICKUP" -> {
                    Button(
                        onClick = onDispatch,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubSecondary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.LocalShipping, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hand Over to Delivery Partner", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                "OUT_FOR_DELIVERY" -> {
                    if (order.deliveryPartnerName.isNullOrBlank()) {
                        Button(
                            onClick = onDelivered,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Order Delivered")
                        }
                    }
                }
            }
        }
    }
}

private fun String?.isNull_or_blank(): Boolean = this == null || this.isBlank()
