package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Review
import com.example.data.repository.FirestoreRepository
import com.example.ui.theme.FoodHubGold
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.FoodHubSecondary

@Composable
fun AnalyticsTabScreen(
    repository: FirestoreRepository
) {
    val orders by repository.orders.collectAsState()
    val reviews by repository.reviews.collectAsState()

    var reviewToReply by remember { mutableStateOf<Review?>(null) }
    var replyText by remember { mutableStateOf("") }

    val totalSales = orders.sumOf { it.totalAmount }
    val totalOrdersCount = orders.size
    val averageOrderValue = if (totalOrdersCount > 0) totalSales / totalOrdersCount else 0.0

    val grossSales = totalSales
    val commissionFee = grossSales * 0.15
    val gstCollected = grossSales * 0.05
    val netPartnerEarnings = grossSales - commissionFee

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = "Sales & Analytics Dashboard",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Live revenue breakdown, peak order hours & customer ratings",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4 Key Metric Cards Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = "Today Sales",
                    value = "₹${totalSales.toInt()}",
                    icon = Icons.Default.AccountBalanceWallet,
                    color = FoodHubPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Total Orders",
                    value = "$totalOrdersCount",
                    icon = Icons.Default.ShoppingBag,
                    color = FoodHubSecondary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = "Avg Order Value",
                    value = "₹${averageOrderValue.toInt()}",
                    icon = Icons.Default.TrendingUp,
                    color = FoodHubGold,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Customer Rating",
                    value = "4.8 ★",
                    icon = Icons.Default.Star,
                    color = FoodHubGold,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Revenue Settlement Breakdown Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PieChart, contentDescription = null, tint = FoodHubPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Revenue & Net Settlement", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    BreakdownRow(label = "Gross Orders Value", value = "₹${grossSales.toInt()}", isBold = false)
                    BreakdownRow(label = "FoodHub Platform Fee (15%)", value = "- ₹${commissionFee.toInt()}", isBold = false)
                    BreakdownRow(label = "GST Taxes (5%)", value = "+ ₹${gstCollected.toInt()}", isBold = false)

                    Divider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.surfaceVariant)

                    BreakdownRow(
                        label = "Net Partner Payout",
                        value = "₹${netPartnerEarnings.toInt()}",
                        isBold = true,
                        valueColor = FoodHubSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Peak Order Hours Chart Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.BarChart, contentDescription = null, tint = FoodHubPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Peak Order Hours Today", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    PeakHoursBarChart(orders = orders)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Customer Reviews & Feedback Section
            Text(
                text = "Customer Ratings & Reviews",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            reviews.forEach { review ->
                ReviewCard(
                    review = review,
                    onReply = { reviewToReply = review }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Reply Dialog
    if (reviewToReply != null) {
        val target = reviewToReply!!
        AlertDialog(
            onDismissRequest = { reviewToReply = null },
            title = { Text("Reply to ${target.customerName}") },
            text = {
                Column {
                    Text("Original Comment: '${target.comment}'", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Write your response to customer...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (replyText.isNotBlank()) {
                            repository.replyToReview(target.id, replyText)
                            reviewToReply = null
                            replyText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary)
                ) {
                    Text("Post Partner Reply")
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewToReply = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    value: String,
    isBold: Boolean,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = if (isBold) FontWeight.ExtraBold else FontWeight.Medium,
            color = valueColor
        )
    }
}

@Composable
private fun PeakHoursBarChart(orders: List<com.example.data.model.Order> = emptyList()) {
    val peakData = remember(orders) {
        if (orders.isEmpty()) {
            listOf(
                "12 PM" to 0.4f,
                "1 PM" to 0.95f,
                "2 PM" to 0.7f,
                "7 PM" to 0.6f,
                "8 PM" to 1.0f,
                "9 PM" to 0.85f,
                "10 PM" to 0.5f
            )
        } else {
            val calendar = java.util.Calendar.getInstance()
            val hourCounts = mutableMapOf<Int, Int>()
            orders.forEach { order ->
                calendar.timeInMillis = order.timestamp
                val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
                hourCounts[hour] = hourCounts.getOrDefault(hour, 0) + 1
            }
            val maxCount = hourCounts.values.maxOrNull()?.toFloat()?.coerceAtLeast(1f) ?: 1f
            // Group by common hours for simplicity, top 7 most active hours, or ordered by time
            hourCounts.entries.sortedBy { it.key }.takeLast(7).map { (hour, count) ->
                val amPm = if (hour >= 12) "PM" else "AM"
                val displayHour = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
                "$displayHour $amPm" to (count.toFloat() / maxCount)
            }.ifEmpty {
                listOf("No Data" to 0.1f)
            }
        }
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            peakData.forEach { (hour, ratio) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(20.dp)
                            .height((100 * ratio).dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    ) {
                        drawRect(
                            color = FoodHubPrimary,
                            size = Size(size.width, size.height)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = hour, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(
    review: Review,
    onReply: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = review.customerName, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(FoodHubGold.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = FoodHubGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${review.rating}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = FoodHubGold)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(text = review.comment, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)

            if (!review.partnerReply.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(8.dp)
                ) {
                    Column {
                        Text(text = "Your Response:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = FoodHubPrimary)
                        Text(text = review.partnerReply!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onReply) {
                        Icon(Icons.Default.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reply to Customer", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

