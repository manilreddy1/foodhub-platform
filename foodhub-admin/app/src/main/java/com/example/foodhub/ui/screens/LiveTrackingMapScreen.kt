package com.example.foodhub.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.data.model.Order
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@Composable
fun LiveTrackingMapScreen(viewModel: AdminViewModel) {
    val selectedOrder by viewModel.selectedTrackingOrder.collectAsState()
    val isSimulating by viewModel.isLiveGpsSimulating.collectAsState()

    val order = selectedOrder

    if (order == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Select an active order to view live GPS tracking", color = Color.White)
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header Bar
        Card(
            colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = FoodHubOrange.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "LIVE GPS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = FoodHubOrange,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Order #${order.id}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${order.restaurantName} → ${order.customerName}",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { viewModel.toggleGpsSimulation(order.id) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSimulating) StatusRed else StatusGreen
                    ),
                    modifier = Modifier.testTag("simulate_gps_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (isSimulating) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isSimulating) "Pause" else "Start GPS", fontSize = 12.sp)
                }
            }
        }

        // Realtime Map Canvas View
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF181C26)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Animated Pulse for driver
                val infiniteTransition = rememberInfiniteTransition()
                val pulseRadius by infiniteTransition.animateFloat(
                    initialValue = 15f,
                    targetValue = 35f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )

                // Render Map Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Grid lines to look like map roads
                    val gridStep = 60f
                    var x = 0f
                    while (x < w) {
                        drawLine(Color(0xFF232838), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                        x += gridStep
                    }
                    var y = 0f
                    while (y < h) {
                        drawLine(Color(0xFF232838), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                        y += gridStep
                    }

                    // Restaurant Position (Top-Left quadrant)
                    val rPos = Offset(w * 0.25f, h * 0.35f)
                    // Customer Position (Bottom-Right quadrant)
                    val cPos = Offset(w * 0.80f, h * 0.75f)

                    // Driver Position interpolate between R and C based on coordinates or progress
                    val driverProgress = if (order.status == "DELIVERED") 1.0f else 0.55f
                    val dPos = Offset(
                        rPos.x + driverProgress * (cPos.x - rPos.x),
                        rPos.y + driverProgress * (cPos.y - rPos.y)
                    )

                    // Draw Route Path
                    val path = Path().apply {
                        moveTo(rPos.x, rPos.y)
                        quadraticTo(
                            (rPos.x + cPos.x) / 2 + 50f,
                            (rPos.y + cPos.y) / 2 - 50f,
                            cPos.x,
                            cPos.y
                        )
                    }

                    // Completed Route (Solid Green)
                    drawPath(
                        path = path,
                        color = StatusGreen,
                        style = Stroke(
                            width = 6f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f), 0f)
                        )
                    )

                    // Restaurant Marker (Orange Shield)
                    drawCircle(FoodHubOrange, radius = 22f, center = rPos)
                    drawCircle(Color.White, radius = 8f, center = rPos)

                    // Customer Marker (Green Pin)
                    drawCircle(StatusGreen, radius = 22f, center = cPos)
                    drawCircle(Color.White, radius = 8f, center = cPos)

                    // Driver Animated Marker (Pulse Ring + Vehicle Pin)
                    drawCircle(
                        color = StatusBlue.copy(alpha = 0.35f),
                        radius = pulseRadius,
                        center = dPos
                    )
                    drawCircle(StatusBlue, radius = 20f, center = dPos)
                    drawCircle(Color.White, radius = 8f, center = dPos)
                }

                // Map Legend Overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .background(Color(0xEE1E222D), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MapLegendItem(color = FoodHubOrange, label = "Restaurant (${order.restaurantName})")
                    MapLegendItem(color = StatusBlue, label = "Delivery Partner (${order.deliveryPartnerName})")
                    MapLegendItem(color = StatusGreen, label = "Customer Dropoff (${order.customerName})")
                }

                // Telemetry Overlay Box
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelemetryMetric("ETA", "8 mins", Icons.Default.Timer)
                        TelemetryMetric("Speed", "28 km/h", Icons.Default.Speed)
                        TelemetryMetric("Distance", "1.4 km", Icons.Default.Straighten)
                        TelemetryMetric("Battery", "84%", Icons.Default.BatteryChargingFull)
                    }
                }
            }
        }

        // Delivery Partner & Customer Action Details
        Card(
            colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Delivery Assignment Details",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(StatusBlue.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = StatusBlue)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = order.deliveryPartnerName.ifBlank { "Unassigned Partner" },
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 14.sp
                            )
                            Text(
                                text = order.deliveryPartnerPhone.ifBlank { "+91 98450 12345" },
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = { },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color(0xFF282C37))
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "Call Driver", tint = StatusGreen)
                        }
                        FilledTonalIconButton(
                            onClick = { },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color(0xFF282C37))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Message, contentDescription = "Message Driver", tint = StatusBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MapLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun TelemetryMetric(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(imageVector = icon, contentDescription = null, tint = FoodHubOrange, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(text = label, fontSize = 10.sp, color = Color(0xFF94A3B8))
    }
}
