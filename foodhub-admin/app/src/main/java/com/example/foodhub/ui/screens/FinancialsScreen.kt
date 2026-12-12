package com.example.foodhub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialsScreen(viewModel: AdminViewModel) {
    val orders by viewModel.orders.collectAsState()
    val restaurants by viewModel.restaurants.collectAsState()
    val deliveryPartners by viewModel.deliveryPartners.collectAsState()
    val totalRevenue by viewModel.totalRevenue.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()

    val platformCommissionRevenue = totalRevenue * (appSettings.defaultCommissionRate / 100.0)
    val totalPlatformFees = orders.size * appSettings.platformFee
    val totalRefunds = orders.filter { it.paymentStatus == "REFUNDED" }.sumOf { it.totalAmount }

    var showRefundDialog by remember { mutableStateOf(false) }
    var refundOrderId by remember { mutableStateOf("ORD-8001") }
    var refundAmount by remember { mutableStateOf("250.00") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Financials, Settlements & Refunds",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { showRefundDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Process Refund", fontSize = 12.sp, maxLines = 1)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiMetricCard(
                        title = "Gross Marketplace Sales",
                        value = "₹${String.format("%,.2f", totalRevenue)}",
                        subtitle = "Total GMV across platform",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        iconTint = StatusGreen,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Platform Commission Revenue",
                        value = "₹${String.format("%,.2f", platformCommissionRevenue)}",
                        subtitle = "${appSettings.defaultCommissionRate}% Avg Commission",
                        icon = Icons.Default.AccountBalance,
                        iconTint = FoodHubOrange,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiMetricCard(
                        title = "Platform Convenience Fees",
                        value = "₹${String.format("%,.2f", totalPlatformFees)}",
                        subtitle = "₹${appSettings.platformFee} per customer order",
                        icon = Icons.Default.Receipt,
                        iconTint = StatusBlue,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Disbursed Refunds",
                        value = "₹${String.format("%,.2f", totalRefunds)}",
                        subtitle = "Total claims settled",
                        icon = Icons.Default.RemoveCircleOutline,
                        iconTint = StatusRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Daily Settlement Reports & Payout Queue",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val settlements = remember(restaurants, deliveryPartners) {
                        val list = mutableListOf<Pair<String, String>>()
                        restaurants.forEach { r ->
                            if (r.revenue > 0) {
                                list.add(r.name to "₹${String.format("%,.2f", r.revenue)} (Cleared)")
                            }
                        }
                        deliveryPartners.forEach { dp ->
                            if (dp.todayEarnings > 0) {
                                list.add("${dp.name} (Delivery Driver)" to "₹${String.format("%,.2f", dp.todayEarnings)} (Payout Direct UPI)")
                            }
                        }
                        list
                    }

                    if (settlements.isEmpty()) {
                        Text(
                            text = "No pending settlements or payout records",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        settlements.forEach { (entity, status) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(entity, color = Color.White, fontSize = 13.sp)
                                Text(status, color = FoodHubOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRefundDialog) {
        AlertDialog(
            onDismissRequest = { showRefundDialog = false },
            title = { Text("Issue Customer Refund", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = refundOrderId,
                        onValueChange = { refundOrderId = it },
                        label = { Text("Order ID (e.g. ORD-8001)") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = refundAmount,
                        onValueChange = { refundAmount = it },
                        label = { Text("Refund Amount (₹)") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = refundAmount.toDoubleOrNull() ?: 0.0
                        viewModel.processRefund(refundOrderId, amt)
                        showRefundDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) {
                    Text("Approve Refund")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRefundDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = Color(0xFF282C37)
        )
    }
}
