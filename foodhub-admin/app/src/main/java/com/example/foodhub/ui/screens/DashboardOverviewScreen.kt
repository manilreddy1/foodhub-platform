package com.example.foodhub.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.data.model.Order
import com.example.foodhub.ui.viewmodel.AdminTab
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@Composable
fun DashboardOverviewScreen(
    viewModel: AdminViewModel,
    onNavigateTab: (AdminTab) -> Unit
) {
    val orders by viewModel.orders.collectAsState()
    val restaurants by viewModel.restaurants.collectAsState()
    val deliveryPartners by viewModel.deliveryPartners.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val pendingApprovals by viewModel.pendingApprovalsCount.collectAsState()
    val totalRevenue by viewModel.totalRevenue.collectAsState()
    val activeOrdersCount by viewModel.activeOrdersCount.collectAsState()
    val systemHealth by viewModel.systemHealth.collectAsState()

    val onlineDrivers = deliveryPartners.count { it.status == "ONLINE" || it.status == "ON_DELIVERY" }
    val openRestaurants = restaurants.count { it.status == "OPEN" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Realtime Sync Status Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(StatusGreen)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Firestore Database Active",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Synchronized across Customer, Restaurant & Delivery Partner Apps",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    Surface(
                        color = Color(0xFF282C37),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "${systemHealth.cloudFunctionsLatencyMs}ms latency",
                            fontSize = 10.sp,
                            color = StatusGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Metrics KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiMetricCard(
                        title = "Total Gross Revenue",
                        value = "₹${String.format("%,.2f", totalRevenue)}",
                        subtitle = "From ${orders.size} Total Orders",
                        icon = Icons.Default.Payments,
                        iconTint = StatusGreen,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Active Live Orders",
                        value = "$activeOrdersCount",
                        subtitle = "${orders.count { it.status == "OUT_FOR_DELIVERY" }} Out for Delivery",
                        icon = Icons.Default.LocalShipping,
                        iconTint = FoodHubOrange,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiMetricCard(
                        title = "Open Restaurants",
                        value = "$openRestaurants / ${restaurants.size}",
                        subtitle = "${restaurants.count { it.approvalStatus == "PENDING" }} Pending Approval",
                        icon = Icons.Default.Restaurant,
                        iconTint = StatusAmber,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(AdminTab.RESTAURANTS) }
                    )
                    KpiMetricCard(
                        title = "Online Delivery Fleet",
                        value = "$onlineDrivers / ${deliveryPartners.size}",
                        subtitle = "${deliveryPartners.count { it.status == "ON_DELIVERY" }} On Trip",
                        icon = Icons.Default.TwoWheeler,
                        iconTint = StatusBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(AdminTab.DELIVERY_PARTNERS) }
                    )
                }
            }
        }

        // Urgent Action Banner (if pending approvals)
        if (pendingApprovals > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StatusAmberBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable { onNavigateTab(AdminTab.APPROVALS) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = StatusAmber,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$pendingApprovals Pending Onboarding Approvals",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309),
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Restaurant licenses & Delivery Partner KYC documents need review.",
                                color = Color(0xFF78350F),
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = { onNavigateTab(AdminTab.APPROVALS) },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusAmber)
                        ) {
                            Text("Review Now", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Sales & Hourly Order Peaks Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hourly Order Analytics & Peak Load",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Realtime orders breakdown by time window",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        TextButton(onClick = { onNavigateTab(AdminTab.ORDERS) }) {
                            Text("View All Orders", color = FoodHubOrange)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val hourlyData = remember(orders) {
                        if (orders.isEmpty()) {
                            List(8) { 0 }
                        } else {
                            val buckets = IntArray(8) { 0 }
                            orders.forEach { order ->
                                val cal = java.util.Calendar.getInstance().apply {
                                    timeInMillis = if (order.timestamp > 0) order.timestamp else System.currentTimeMillis()
                                }
                                val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
                                // Group into 2-hour buckets starting from 8am (0 -> 8-9, 1 -> 10-11, etc. up to 8 buckets)
                                val index = ((hour - 8) / 2).coerceIn(0, 7)
                                buckets[index]++
                            }
                            buckets.toList()
                        }
                    }

                    // Custom Compose Canvas Chart
                    HourlyOrderChart(hourlyData = hourlyData)
                }
            }
        }

        // Live Active Orders Stream
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Order Feed",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Instant Firestore Listener",
                    fontSize = 11.sp,
                    color = StatusGreen
                )
            }
        }

        if (orders.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No active orders right now",
                        modifier = Modifier.padding(24.dp),
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        } else {
            items(orders.take(5)) { order ->
                DashboardOrderRow(
                    order = order,
                    onStatusChange = { newStatus ->
                        viewModel.updateOrderStatus(order.id, newStatus)
                    },
                    onTrackMap = {
                        viewModel.selectOrderForTracking(order)
                        onNavigateTab(AdminTab.LIVE_TRACKING)
                    }
                )
            }
        }
    }
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable { onClick() } else Modifier
        ),
        colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconTint.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color(0xFF64748B),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun HourlyOrderChart(hourlyData: List<Int>) {
    val labels = listOf("8am", "10am", "12pm", "2pm", "4pm", "6pm", "8pm", "10pm")
    val rawMax = hourlyData.maxOrNull() ?: 0
    val maxVal = if (rawMax == 0) 1f else rawMax.toFloat()

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val barWidth = (size.width - (hourlyData.size * 12)) / hourlyData.size
            var xOffset = 6f

            hourlyData.forEachIndexed { index, valInt ->
                val barHeight = if (rawMax == 0) 6f else ((valInt / maxVal) * (size.height - 20f)).coerceAtLeast(6f)
                val topY = size.height - barHeight

                val isPeak = valInt > 0 && valInt == rawMax
                val color = if (rawMax == 0) Color(0xFF334155) else if (isPeak) FoodHubOrange else StatusBlue

                drawRoundRect(
                    color = color,
                    topLeft = Offset(xOffset, topY),
                    size = Size(barWidth, barHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                )

                xOffset += barWidth + 12f
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = Color(0xFF64748B)
                )
            }
        }
    }
}

@Composable
fun DashboardOrderRow(
    order: Order,
    onStatusChange: (String) -> Unit,
    onTrackMap: () -> Unit
) {
    val (statusColor, statusBg) = when (order.status) {
        "OUT_FOR_DELIVERY" -> StatusBlue to StatusBlueBg
        "DELIVERED" -> StatusGreen to StatusGreenBg
        "CANCELLED" -> StatusRed to StatusRedBg
        "PREPARING" -> StatusAmber to StatusAmberBg
        else -> FoodHubOrange to FoodHubOrangeLight
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "#${order.id}",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp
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
                    text = "₹${order.totalAmount}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${order.restaurantName} → ${order.customerName}",
                fontSize = 13.sp,
                color = Color(0xFFCBD5E1),
                fontWeight = FontWeight.Medium
            )

            Text(
                text = "Partner: ${order.deliveryPartnerName.ifBlank { "Unassigned" }}",
                fontSize = 11.sp,
                color = Color(0xFF94A3B8)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (order.status == "OUT_FOR_DELIVERY") {
                    Button(
                        onClick = onTrackMap,
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Live Track", fontSize = 11.sp)
                    }
                }

                AssistChip(
                    onClick = {
                        val next = when (order.status) {
                            "PLACED" -> "ACCEPTED"
                            "ACCEPTED" -> "PREPARING"
                            "PREPARING" -> "READY"
                            "READY" -> "OUT_FOR_DELIVERY"
                            "OUT_FOR_DELIVERY" -> "DELIVERED"
                            else -> "DELIVERED"
                        }
                        onStatusChange(next)
                    },
                    label = { Text("Advance Status", fontSize = 11.sp) },
                    trailingIcon = { Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp)) }
                )
            }
        }
    }
}
